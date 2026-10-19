package com.thekalpeshpawar.recap.core.data.util

import kotlinx.coroutines.flow.Flow


interface NetworkMonitor {
    val isOnline: Flow<Boolean>
}