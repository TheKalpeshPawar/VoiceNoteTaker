package com.thekalpeshpawar.recap.core.data.utils

import com.thekalpeshpawar.recap.core.model.AudioState
import java.io.File

class AudioStates {
    fun audioStateOf(audioPath: String?): AudioState {
        if (audioPath.isNullOrBlank()) return AudioState.Missing
        return if (File(audioPath).isFile) AudioState.Available
        else AudioState.Missing
    }
}
