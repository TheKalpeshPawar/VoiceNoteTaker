package com.thekalpeshpawar.recap.core.network

fun interface ApiKeyProvider {
    fun keyForRequest(): String?
}
