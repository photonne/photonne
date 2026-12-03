package com.photonne.app.data.devicebackup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Network.nw_path_get_status
import platform.Network.nw_path_is_expensive
import platform.Network.nw_path_monitor_cancel
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.UIKit.UIDevice
import platform.UIKit.UIDeviceBatteryState
import platform.UIKit.UIDeviceBatteryStateDidChangeNotification
import platform.darwin.DISPATCH_QUEUE_PRIORITY_DEFAULT
import platform.darwin.dispatch_get_global_queue

@Composable
actual fun rememberDeviceConditionsFlow(): Flow<DeviceConditions> =
    remember { deviceConditionsFlow() }

/**
 * Network without data cost from NWPathMonitor (a satisfied path that isn't
 * expensive: Wi-Fi or wired, not cellular nor a personal hotspot) and
 * charging from UIDevice's battery state.
 */
fun deviceConditionsFlow(): Flow<DeviceConditions> =
    combine(unmeteredNetworkFlow(), chargingFlow()) { unmetered, charging ->
        DeviceConditions(onUnmeteredNetwork = unmetered, charging = charging)
    }.distinctUntilChanged()

@OptIn(ExperimentalForeignApi::class)
private fun unmeteredNetworkFlow(): Flow<Boolean?> = callbackFlow {
    // Unknown until the monitor's first update, which comes right after start.
    trySend(null)
    val monitor = nw_path_monitor_create()
    nw_path_monitor_set_queue(
        monitor,
        dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT.toLong(), 0u)
    )
    nw_path_monitor_set_update_handler(monitor) { path ->
        trySend(nw_path_get_status(path) == nw_path_status_satisfied && !nw_path_is_expensive(path))
    }
    nw_path_monitor_start(monitor)
    awaitClose { nw_path_monitor_cancel(monitor) }
}

private fun chargingFlow(): Flow<Boolean?> = callbackFlow {
    // batteryState only reports while monitoring is on; it's UIKit, so main thread.
    val device = UIDevice.currentDevice
    val wasMonitoring = device.batteryMonitoringEnabled
    device.batteryMonitoringEnabled = true
    trySend(device.isCharging())
    val observer = NSNotificationCenter.defaultCenter.addObserverForName(
        name = UIDeviceBatteryStateDidChangeNotification,
        `object` = null,
        queue = NSOperationQueue.mainQueue
    ) { _ -> trySend(device.isCharging()) }
    awaitClose {
        NSNotificationCenter.defaultCenter.removeObserver(observer)
        device.batteryMonitoringEnabled = wasMonitoring
    }
}.flowOn(Dispatchers.Main)

private fun UIDevice.isCharging(): Boolean? = when (batteryState) {
    UIDeviceBatteryState.UIDeviceBatteryStateCharging,
    UIDeviceBatteryState.UIDeviceBatteryStateFull -> true
    UIDeviceBatteryState.UIDeviceBatteryStateUnplugged -> false
    else -> null
}
