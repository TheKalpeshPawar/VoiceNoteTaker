package com.thekalpeshpawar.recap.core.recording

import java.io.File

interface AudioRecorder {

    fun start(file: File)

    fun pause()

    fun resume()

    fun stop()

    fun release()

    fun maxAmplitude(): Int
}