package com.thekalpeshpawar.recap.core.model

sealed interface ApiKeyState {

    data object Absent : ApiKeyState

    data class Present(val lastFour: String) : ApiKeyState
}
