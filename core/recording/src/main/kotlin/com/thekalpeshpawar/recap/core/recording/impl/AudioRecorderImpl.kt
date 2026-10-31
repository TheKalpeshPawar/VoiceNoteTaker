package com.thekalpeshpawar.recap.core.recording.impl

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import com.thekalpeshpawar.recap.core.recording.AudioRecorder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject


class AudioRecorderImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
): AudioRecorder {

    private var mediaRecorder: MediaRecorder? = null

    @Suppress("DEPRECATION")
    override fun start(file: File) {
        val recorder = if (Build.VERSION.SDK_INT >= 31) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }

        try {
            mediaRecorder = recorder

            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioChannels(1)
            recorder.setAudioSamplingRate(16_000)
            recorder.setAudioEncodingBitRate(32_000)
            recorder.setOutputFile(file)

            recorder.prepare()
            recorder.start()
        } catch (e: Exception) {
            release()
            Log.e(
                "ClassAudioRecorder",
                e.message ?: "Failed to start media recorder",
                e
            )
            throw e
        }
    }

    override fun pause() {
        mediaRecorder?.pause()
    }

    override fun resume() {
        mediaRecorder?.resume()
    }

    override fun stop() {
        mediaRecorder?.stop()
    }

    override fun release() {
        mediaRecorder?.release()
        mediaRecorder = null
    }

    override fun maxAmplitude(): Int {
        return mediaRecorder?.maxAmplitude ?: 0
    }

}