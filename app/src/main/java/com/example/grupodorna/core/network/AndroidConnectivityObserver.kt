package com.example.grupodorna.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import com.example.grupodorna.domain.repository.ConnectivityObserver
import com.example.grupodorna.domain.repository.ConnectivityStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

internal class AndroidConnectivityObserver @Inject constructor(@ApplicationContext context: Context) : ConnectivityObserver {
    private val manager=context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private fun snapshot(): ConnectivityStatus = try {
        val service=manager
        if(service==null) ConnectivityStatus.UNKNOWN else {
            val network=service.activeNetwork
            val capabilities=network?.let(service::getNetworkCapabilities)
            when {
                network==null -> ConnectivityStatus.UNAVAILABLE
                capabilities==null -> ConnectivityStatus.UNKNOWN
                else -> connectivityStatus(
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
            }
        }
    } catch(_: SecurityException) { ConnectivityStatus.UNKNOWN }

    override val status=callbackFlow {
        val service=manager
        val callback=object : ConnectivityManager.NetworkCallback() {
            // Read the current active network: losing an old network must not hide its replacement.
            override fun onAvailable(network: Network) { trySend(snapshot()) }
            override fun onLost(network: Network) { trySend(snapshot()) }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) { trySend(snapshot()) }
        }
        var registered=false
        try {
            if(service!=null) {
                if(Build.VERSION.SDK_INT>=24) service.registerDefaultNetworkCallback(callback)
                else service.registerNetworkCallback(NetworkRequest.Builder()
                    .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(),callback)
                registered=true
            }
            trySend(snapshot())
        } catch(_: SecurityException) { trySend(ConnectivityStatus.UNKNOWN) }
          catch(_: RuntimeException) { trySend(ConnectivityStatus.UNKNOWN) }
        awaitClose {
            if(registered) try { service?.unregisterNetworkCallback(callback) }
                catch(_: RuntimeException) { /* Listener is already unavailable; no retry loop. */ }
        }
    }.distinctUntilChanged()
}

internal fun connectivityStatus(hasInternet: Boolean, validated: Boolean): ConnectivityStatus = when {
    !hasInternet -> ConnectivityStatus.LOCAL_ONLY
    validated -> ConnectivityStatus.VALIDATED
    else -> ConnectivityStatus.UNVALIDATED
}
