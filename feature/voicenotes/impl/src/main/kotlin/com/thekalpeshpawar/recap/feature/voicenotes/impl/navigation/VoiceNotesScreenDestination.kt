package com.thekalpeshpawar.recap.feature.voicenotes.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.thekalpeshpawar.recap.feature.voicenotes.api.navigation.VoiceNotesRoute
import com.thekalpeshpawar.recap.feature.voicenotes.impl.VoiceNotesScreen



fun NavGraphBuilder.voiceNotesScreen() {
    composable<VoiceNotesRoute> {
        VoiceNotesScreen()
    }
}
