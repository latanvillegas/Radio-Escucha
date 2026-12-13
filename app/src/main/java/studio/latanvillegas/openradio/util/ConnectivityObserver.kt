package studio.latanvillegas.openradio.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

interface ConnectivityObserver {
    fun observe(): Flow<Status>
    enum class Status { Available, Unavailable, Losing, Lost, MobileData }
}

data class ConnectionSnapshot(
    val status: ConnectivityObserver.Status = ConnectivityObserver.Status.Unavailable,
    val wifi: Boolean = false,
    val unmetered: Boolean = false
) {
    val online get() = status == ConnectivityObserver.Status.Available || status == ConnectivityObserver.Status.MobileData
}

class NetworkConnectivityObserver(context: Context) : ConnectivityObserver {
    private val manager = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private fun snapshot(capabilities: NetworkCapabilities?): ConnectionSnapshot {
        if (capabilities == null || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return ConnectionSnapshot()
        val mobile = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        return ConnectionSnapshot(
            if (mobile) ConnectivityObserver.Status.MobileData else ConnectivityObserver.Status.Available,
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        )
    }

    override fun observe(): Flow<ConnectivityObserver.Status> = observeDetails().map { it.status }.distinctUntilChanged()

    fun observeDetails(): Flow<ConnectionSnapshot> = callbackFlow {
        var active: Network? = manager.activeNetwork
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { active = network }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                if (active == network) trySend(snapshot(caps))
            }
            override fun onLosing(network: Network, maxMsToLive: Int) {
                if (active == network) trySend(ConnectionSnapshot(ConnectivityObserver.Status.Losing))
            }
            override fun onLost(network: Network) {
                if (active == network) {
                    active = null
                    trySend(ConnectionSnapshot(ConnectivityObserver.Status.Lost))
                }
            }
            override fun onUnavailable() { trySend(ConnectionSnapshot()) }
        }
        trySend(snapshot(manager.getNetworkCapabilities(active)))
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}
