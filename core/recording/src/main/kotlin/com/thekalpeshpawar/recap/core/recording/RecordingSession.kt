package com.thekalpeshpawar.recap.core.recording

import com.thekalpeshpawar.recap.core.common.dispatchers.di.ApplicationScope
import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.WaitingReason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource


@Singleton
class RecordingSession @Inject constructor(
    private val audioRecorder: AudioRecorder,
    private val recordingFiles: RecordingFiles,
    private val voiceNoteRepository: VoiceNoteRepository,
    private val apiKeyRepository: ApiKeyRepository,
    private val processingScheduler: ProcessingScheduler,
    timeSource: TimeSource.WithComparableMarks,
    @param:ApplicationScope private val scope: CoroutineScope,
) {

    companion object {
        val MAX_DURATION = 10.minutes
        val SAMPLE_INTERVAL = 100.milliseconds

        /** Free storage a recording needs before it starts: twice a ten-minute recording of about 2.4 MB. */
        const val MIN_FREE_BYTES = 5L * 1024 * 1024
    }

    private val _state = MutableStateFlow<RecorderState>(RecorderState.Idle)

    val state: StateFlow<RecorderState> = _state.asStateFlow()

    private val stopwatch = RecordingStopwatch(timeSource)
    private val samples = mutableListOf<Int>()
    private var job: Job? = null

    private val mutex = Mutex()

    private val _outcomes = MutableSharedFlow<RecordingOutcome>(extraBufferCapacity = 1)
    val outcomes: SharedFlow<RecordingOutcome> = _outcomes.asSharedFlow()

    suspend fun start(processingModel: String?) {
        mutex.withLock {
            if (
                _state.value is RecorderState.Idle ||
                _state.value is RecorderState.Failed
            ) {
                if (!recordingFiles.hasRoomFor(MIN_FREE_BYTES)) {
                    _state.value = RecorderState.Failed(RecorderFailure.STORAGE_FULL)
                    _outcomes.emit(RecordingOutcome.FAILED_TO_START)
                    return@withLock
                }
                val id = UUID.randomUUID().toString()
                val file = recordingFiles.fileFor(id)

                voiceNoteRepository.createVoiceNote(
                    recordingId = id,
                    processingModel = processingModel,
                    audioPath = file.path
                )

                try {
                    audioRecorder.start(file)
                } catch (_: IOException) {
                    audioRecorder.release()
                    voiceNoteRepository.delete(id)
                    file.delete()

                    _state.value = RecorderState.Failed(RecorderFailure.STORAGE_FULL)
                    _outcomes.emit(RecordingOutcome.FAILED_TO_START)

                    return@withLock
                } catch (_: Exception) {
                    audioRecorder.release()
                    voiceNoteRepository.delete(id)
                    file.delete()

                    _state.value = RecorderState.Failed(RecorderFailure.MICROPHONE_BUSY)
                    _outcomes.emit(RecordingOutcome.FAILED_TO_START)

                    return@withLock
                }

                samples.clear()
                stopwatch.start()

                _state.value = RecorderState.Recording(id, Duration.ZERO, 0)

                job = scope.launch {
                    while (true) {
                        delay(SAMPLE_INTERVAL)
                        val finished = mutex.withLock { tick() }
                        if (finished) break
                    }
                }
            }
        }
    }

    suspend fun pauseResume() {
        mutex.withLock {
            when (val state = _state.value) {
                is RecorderState.Recording -> {
                    audioRecorder.pause()
                    stopwatch.pause()
                    _state.value = RecorderState.Paused(
                        recordingId = state.recordingId,
                        elapsed = stopwatch.elapsed()
                    )
                }

                is RecorderState.Paused -> {
                    audioRecorder.resume()
                    stopwatch.resume()
                    _state.value = RecorderState.Recording(
                        recordingId = state.recordingId,
                        elapsed = state.elapsed,
                        level = 0
                    )
                }

                else -> return
            }
        }
    }

    suspend fun stop() {
        mutex.withLock {
            if (
                _state.value is RecorderState.Recording ||
                _state.value is RecorderState.Paused
            ) {
                job?.cancel()
                finish(atLimit = false)
            }
        }
    }

    private suspend fun tick(): Boolean {
        val current = when (val state = _state.value) {
            is RecorderState.Recording -> state
            is RecorderState.Paused -> return false
            else -> return true
        }

        val amplitude = audioRecorder.maxAmplitude()
        samples.add(amplitude)

        val elapsed = stopwatch.elapsed()
        if (elapsed >= MAX_DURATION) {
            finish(atLimit = true)
            return true
        }

        _state.value = current.copy(
            elapsed = elapsed,
            level = amplitude.amplitudeToLevel()
        )
        return false
    }

    private suspend fun finish(atLimit: Boolean) {
        val currentId = when (val state = _state.value) {
            is RecorderState.Recording -> state.recordingId
            is RecorderState.Paused -> state.recordingId
            else -> return
        }

        val duration = minOf(stopwatch.elapsed(), MAX_DURATION)

        _state.value = RecorderState.Saving(currentId)

        try {
            audioRecorder.stop()
        } catch (_: RuntimeException) {
            voiceNoteRepository.delete(currentId)
            recordingFiles.fileFor(currentId).delete()

            _state.value = RecorderState.Failed(RecorderFailure.TOO_SHORT)
            _outcomes.emit(RecordingOutcome.DISCARDED)

            return
        } finally {
            audioRecorder.release()
        }

        try {
            voiceNoteRepository.finishVoiceNote(
                recordingId = currentId,
                duration = duration,
                waveform = samples.toWaveformLevels()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            try {
                voiceNoteRepository.failVoiceNote(currentId, FailureReasons.RECORDING_NOT_SAVED)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }

            _state.value = RecorderState.Failed(RecorderFailure.STORAGE_FULL)
            _outcomes.emit(RecordingOutcome.DISCARDED)

            return
        }

        startNotesProcessing(id = currentId)

        _state.value = RecorderState.Idle
        if (atLimit) {
            _outcomes.emit(RecordingOutcome.SAVED_AT_LIMIT)
        } else {
            _outcomes.emit(RecordingOutcome.SAVED)
        }
    }

    private suspend fun startNotesProcessing(id: String) {
        try {
            if (apiKeyRepository.currentKey() == null) {
                voiceNoteRepository.setWaiting(id, WaitingReason.NO_API_KEY, null)
            } else {
                processingScheduler.request(id, ProcessingJob.FULL)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
}

enum class RecordingOutcome {
    SAVED,
    SAVED_AT_LIMIT,
    DISCARDED,
    FAILED_TO_START
}