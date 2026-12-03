package com.photonne.app.ui.devicebackup

import com.photonne.app.data.devicebackup.BackgroundSyncPreferences
import com.photonne.app.data.devicebackup.DeviceConditions
import com.photonne.app.data.devicebackup.unmetConditions
import com.photonne.app.resources.Res
import com.photonne.app.resources.backup_status_waiting_charging
import com.photonne.app.resources.backup_status_waiting_wifi
import com.photonne.app.resources.backup_status_waiting_wifi_charging
import org.jetbrains.compose.resources.StringResource

/**
 * Why a pending backlog isn't moving: auto-sync is on but its preferences
 * (Wi-Fi, charging) aren't met by the device right now. Null when there's
 * nothing pending, a pass is already running, auto-sync is off (nothing is
 * waiting, the user just has to press the button) or the device already meets
 * what the preferences ask. What the system can't tell counts as unmet, so
 * the preference is named as before.
 */
internal fun backupWaitingReason(
    pendingCount: Int,
    busy: Boolean,
    prefs: BackgroundSyncPreferences,
    now: DeviceConditions,
): StringResource? {
    if (pendingCount == 0 || busy || !prefs.enabled) return null
    val unmet = unmetConditions(
        requireWifi = prefs.requireWifi,
        requireCharging = prefs.requireCharging,
        now = now
    )
    return when {
        unmet.wifi && unmet.charging -> Res.string.backup_status_waiting_wifi_charging
        unmet.wifi -> Res.string.backup_status_waiting_wifi
        unmet.charging -> Res.string.backup_status_waiting_charging
        else -> null
    }
}
