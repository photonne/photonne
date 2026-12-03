package com.photonne.app.data.devicebackup

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow

/**
 * What the automatic backup waits for, as the device is right now. Null when
 * the platform can't tell: the screen then falls back to naming the
 * preference ("se subirá cuando haya Wi-Fi") instead of claiming it's met.
 */
data class DeviceConditions(
    /** On Wi-Fi or another network without data cost. */
    val onUnmeteredNetwork: Boolean? = null,
    val charging: Boolean? = null,
)

/**
 * The device's real [DeviceConditions] as they change: Wi-Fi / unmetered
 * network and charging. Emits the current state on collection and follows it
 * until the collector stops. Composable only because Android needs a Context
 * to build it.
 */
@Composable
expect fun rememberDeviceConditionsFlow(): Flow<DeviceConditions>

/** The current [DeviceConditions], followed while the screen is in the foreground. */
@Composable
fun rememberDeviceConditions(): DeviceConditions =
    rememberDeviceConditionsFlow().collectAsStateWithLifecycle(DeviceConditions()).value

/**
 * The automatic backup's preferences that the device doesn't meet right now
 * (or might not: unknown counts as unmet). Both false = nothing to wait for.
 */
data class UnmetConditions(val wifi: Boolean, val charging: Boolean)

fun unmetConditions(requireWifi: Boolean, requireCharging: Boolean, now: DeviceConditions) = UnmetConditions(
    wifi = requireWifi && now.onUnmeteredNetwork != true,
    charging = requireCharging && now.charging != true,
)
