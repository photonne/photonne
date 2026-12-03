package com.photonne.app.ui.devicebackup

import com.photonne.app.data.devicebackup.BackgroundSyncPreferences
import com.photonne.app.data.devicebackup.DeviceConditions
import com.photonne.app.resources.Res
import com.photonne.app.resources.backup_status_waiting_charging
import com.photonne.app.resources.backup_status_waiting_wifi
import com.photonne.app.resources.backup_status_waiting_wifi_charging
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BackupWaitingReasonTest {
    private val wifiAndCharging = BackgroundSyncPreferences(enabled = true, requireWifi = true, requireCharging = true)
    private val onWifiCharging = DeviceConditions(onUnmeteredNetwork = true, charging = true)
    private val onWifiUnplugged = DeviceConditions(onUnmeteredNetwork = true, charging = false)
    private val onDataCharging = DeviceConditions(onUnmeteredNetwork = false, charging = true)
    private val onDataUnplugged = DeviceConditions(onUnmeteredNetwork = false, charging = false)

    private fun reason(
        prefs: BackgroundSyncPreferences = wifiAndCharging,
        now: DeviceConditions,
        pending: Int = 5,
        busy: Boolean = false,
    ) = backupWaitingReason(pendingCount = pending, busy = busy, prefs = prefs, now = now)

    @Test
    fun `on Wi-Fi and charging nothing is waited for`() {
        assertNull(reason(now = onWifiCharging))
    }

    @Test
    fun `names only what is missing`() {
        assertEquals(Res.string.backup_status_waiting_charging, reason(now = onWifiUnplugged))
        assertEquals(Res.string.backup_status_waiting_wifi, reason(now = onDataCharging))
        assertEquals(Res.string.backup_status_waiting_wifi_charging, reason(now = onDataUnplugged))
    }

    @Test
    fun `what the preferences don't ask for isn't waited for`() {
        val wifiOnly = wifiAndCharging.copy(requireCharging = false)
        assertNull(reason(prefs = wifiOnly, now = onWifiUnplugged))
        assertEquals(Res.string.backup_status_waiting_wifi, reason(prefs = wifiOnly, now = onDataUnplugged))

        val chargingOnly = wifiAndCharging.copy(requireWifi = false)
        assertNull(reason(prefs = chargingOnly, now = onDataCharging))
        assertEquals(Res.string.backup_status_waiting_charging, reason(prefs = chargingOnly, now = onDataUnplugged))

        val neither = wifiAndCharging.copy(requireWifi = false, requireCharging = false)
        assertNull(reason(prefs = neither, now = onDataUnplugged))
    }

    @Test
    fun `when the system can't tell it names the preference as before`() {
        assertEquals(Res.string.backup_status_waiting_wifi_charging, reason(now = DeviceConditions()))
        assertEquals(
            Res.string.backup_status_waiting_wifi,
            reason(now = DeviceConditions(onUnmeteredNetwork = null, charging = true))
        )
    }

    @Test
    fun `nothing pending or a pass running or auto-sync off says nothing`() {
        assertNull(reason(now = onDataUnplugged, pending = 0))
        assertNull(reason(now = onDataUnplugged, busy = true))
        assertNull(reason(prefs = wifiAndCharging.copy(enabled = false), now = onDataUnplugged))
    }
}
