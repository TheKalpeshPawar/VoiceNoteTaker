package com.thekalpeshpawar.recap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Where the app starts after the splash screen. */
enum class StartDestination {
    /** The onboarding flag has not been read yet; the system splash screen stays up. */
    Loading,

    /** First launch: onboarding. */
    Onboarding,

    /** Onboarding is done: the main screen. */
    Main,
}

/** Reads the onboarding flag to decide [start], and the theme choice to draw the first frame in [themeMode]. */
@HiltViewModel
class StartViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
) : ViewModel() {

    /** The decided start; [StartDestination.Loading] until the flag is read. */
    val start: StateFlow<StartDestination> = settingsRepository.onboardingCompleted
        .map { completed -> if (completed) StartDestination.Main else StartDestination.Onboarding }
        .stateIn(viewModelScope, SharingStarted.Eagerly, StartDestination.Loading)

    /** The saved theme choice; null until it has been read. */
    val themeMode: StateFlow<ThemeMode?> = settingsRepository.settings
        .map { it.themeMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
