package com.hc05.companion.core.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.hc05.companion.core.model.ConnectivityState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Observes local Android network capabilities via ConnectivityManager without
 * issuing any external network requests or requiring INTERNET permission.
 */
class ConnectivityObserver(context: Context) {
    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _state = MutableStateFlow(readCurrentState())
    val state: StateFlow<ConnectivityState> = _state.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _state.value = readCurrentState()
        }

        override fun onLost(network: Network) {
            _state.value = readCurrentState()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _state.value = readCurrentState()
        }
    }

    init {
        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(request, callback)
        } catch (_: SecurityException) {
            _state.value = ConnectivityState.OFFLINE
        } catch (_: RuntimeException) {
            _state.value = ConnectivityState.OFFLINE
        }
    }

    private fun readCurrentState(): ConnectivityState {
        return try {
            val active = connectivityManager.activeNetwork ?: return ConnectivityState.OFFLINE
            val caps = connectivityManager.getNetworkCapabilities(active) ?: return ConnectivityState.OFFLINE
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            when {
                hasInternet && isValidated -> ConnectivityState.ONLINE_LOCAL_FIRST
                hasInternet -> ConnectivityState.LIMITED
                else -> ConnectivityState.OFFLINE
            }
        } catch (_: SecurityException) {
            ConnectivityState.OFFLINE
        }
    }
}
