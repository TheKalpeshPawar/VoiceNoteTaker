package com.thekalpeshpawar.recap.feature.note.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.thekalpeshpawar.recap.core.common.navigation.RecapDeepLinks
import com.thekalpeshpawar.recap.feature.note.api.navigation.NoteRoute
import com.thekalpeshpawar.recap.feature.note.impl.NoteScreen

/** Registers the note screen and its deep link `recap://app/notes/{recordingId}`; [onOpenSettings] does nothing until settings exist. */
fun NavGraphBuilder.noteScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    composable<NoteRoute>(
        deepLinks = listOf(navDeepLink<NoteRoute>(basePath = "${RecapDeepLinks.BASE_URL}/notes")),
    ) {
        NoteScreen(onBack = onBack, onOpenSettings = onOpenSettings)
    }
}
