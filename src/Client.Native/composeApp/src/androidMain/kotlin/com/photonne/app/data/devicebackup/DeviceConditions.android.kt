package com.photonne.app.data.devicebackup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
actual fun rememberDeviceConditionsFlow(): Flow<DeviceConditions> {
    val context = LocalContext.current.applicationContext
    return remember(context) { deviceConditionsFlow(context) }
}

/**
 * Unmetered network (what WorkManager's NetworkType.UNMETERED waits for) from
 * the default network's capabilities, and charging from the sticky
 * ACTION_BATTERY_CHANGED broadcast.
 */
fun deviceConditionsFlow(context: Context): Flow<DeviceConditions> =
    combine(unmeteredNetworkFlow(context), chargingFlow(context)) { unmetered, charging ->
        DeviceConditions(onUnmeteredNetwork = unmetered, charging = charging)
    }.distinctUntilChanged()

private fun unmeteredNetworkFlow(context: Context): Flow<Boolean?> = callbackFlow {
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    if (connectivity == null) {
        send(null)
        awaitClose()
        return@callbackFlow
    }
    trySend(
        connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            ?: false
    )
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            trySend(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED))
        }

        override fun onLost(network: Network) {
            trySend(false)
        }
    }
    val registered = runCatching { connectivity.registerDefaultNetworkCallback(callback) }.isSuccess
    awaitClose {
        if (registered) runCatching { connectivity.unregisterNetworkCallback(callback) }
    }
}

private fun chargingFlow(context: Context): Flow<Boolean?> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            trySend(intent.isCharging())
        }
    }
    // Sticky: registering hands back the current state at once.
    val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    trySend(sticky?.isCharging())
    awaitClose { runCatching { context.unregisterReceiver(receiver) } }
}

private fun Intent.isCharging(): Boolean? = when (getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
    BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_STATUS_FULL -> true
    BatteryManager.BATTERY_STATUS_DISCHARGING, BatteryManager.BATTERY_STATUS_NOT_CHARGING -> false
    else -> null
}
