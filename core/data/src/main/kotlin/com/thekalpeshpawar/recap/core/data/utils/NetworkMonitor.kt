package com.thekalpeshpawar.recap.core.data.utils

import kotlinx.coroutines.flow.Flow


interface NetworkMonitor {
    val isOnline: Flow<Boolean>
}