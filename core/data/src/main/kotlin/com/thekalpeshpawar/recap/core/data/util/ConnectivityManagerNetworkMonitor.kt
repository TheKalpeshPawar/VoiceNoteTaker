package com.thekalpeshpawar.recap.core.data.util

import android.Manifest
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.annotation.RequiresPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject


class ConnectivityManagerNetworkMonitor @Inject constructor(
    @param:ApplicationContext
    private val context: Context
): NetworkMonitor {

    override val isOnline: Flow<Boolean>
        @RequiresPermission(Manifest.permission.ACCESS_NETWORK_STATE)
        get() = callbackFlow  {

            val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

            channel.trySend(connectivityManager.isCurrentlyConnected())

            val callback = object :ConnectivityManager.NetworkCallback() {

                override fun onAvailable(network: Network) {
                    super.onAvailable(network)
                    channel.trySend(true)
                }

                override fun onLost(network: Network) {
                    super.onLost(network)
                    channel.trySend(false)
                }

                override fun onUnavailable() {
                    super.onUnavailable()
                    channel.trySend(false)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    super.onCapabilitiesChanged(network, networkCapabilities)
                    val connected = networkCapabilities.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_VALIDATED
                    )
                    channel.trySend(connected)
                }
            }

            connectivityManager.registerDefaultNetworkCallback(callback)

            awaitClose {
                connectivityManager.unregisterNetworkCallback(callback)
            }
        }.conflate()
        .distinctUntilChanged()

    @RequiresPermission(Manifest.permission.ACCESS_NETWORK_STATE)
    private fun ConnectivityManager.isCurrentlyConnected(): Boolean = activeNetwork?.let { network ->
            getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } ?: false

}