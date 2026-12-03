@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.photonne.app.data.devicebackup

import com.photonne.app.data.api.LocalReachabilityProbe
import com.photonne.app.data.api.ServerUrlStore
import com.photonne.app.data.auth.TokenStorage
import kotlin.concurrent.Volatile
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import platform.BackgroundTasks.BGProcessingTaskRequest
import platform.BackgroundTasks.BGTaskScheduler
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSLog
import platform.Foundation.dateWithTimeIntervalSinceNow

/**
 * Public Kotlin surface that the iOS `AppDelegate` calls from inside the
 * `BGTaskScheduler` handler. Three responsibilities:
 *
 * 1. Expose the task identifier (single source of truth — must match the
 *    string in `Info.plist > BGTaskSchedulerPermittedIdentifiers`).
 * 2. Run a backup batch on demand and report success/failure so the handler
 *    can call `task.setTaskCompleted(success:)`.
 * 3. Submit the next [BGProcessingTaskRequest] so iOS keeps waking us up
 *    (BGTaskScheduler doesn't repeat tasks automatically — you have to
 *    re-submit after every run).
 *
 * Exposed as an `object` so Swift sees it as a singleton
 * (`IosBackupBridge.shared`).
 */
object IosBackupBridge : KoinComponent {

    /** Must match `BGTaskSchedulerPermittedIdentifiers` in Info.plist. */
    const val TASK_IDENTIFIER = "com.photonne.app.backup"

    /** Set by [requestStop] when the BGTask budget expires. Cancelling the
     *  Swift `Task` does NOT propagate into a Kotlin suspend function, so the
     *  expiration handler flips this flag instead and the pass polls it
     *  between files. */
    @Volatile
    private var stopRequested = false

    /** Called from Swift's `expirationHandler`: asks the running pass to stop
     *  cooperatively (in-flight files finish, nothing new starts). */
    fun requestStop() {
        stopRequested = true
        NSLog("[IosBackup] stop requested — finishing in-flight files and bailing")
    }

    /** Earliest the OS may wake us up — same 15-min floor as Android. */
    private const val MIN_DELAY_SECONDS = 15.0 * 60.0

    /**
     * Reads the user's auto-backup preferences. Swift uses this to decide
     * whether to bail (and to apply additional client-side network checks
     * if [BackgroundSyncPreferences.requireWifi] is true — iOS BGTask
     * doesn't have a Wi-Fi-only constraint).
     */
    fun currentPreferences(): BackgroundSyncPreferences {
        val store: DeviceBackupStateStore = get()
        // Signed out ⇒ disabled, so Swift neither runs nor re-schedules.
        return store.sessionAwareSyncPreferences(get())
    }

    /**
     * Runs the full per-folder backup. Suspends until done. Returns
     * `true` on success (including the "nothing to do" case), `false` on
     * an unrecoverable error so Swift can pass it to `setTaskCompleted`.
     */
    suspend fun runBackup(): Boolean {
        val store: DeviceBackupStateStore = get()
        val tokenStorage: TokenStorage = get()

        if (!tokenStorage.hasSession()) {
            NSLog("[IosBackup] no signed-in session — skipping run")
            return true
        }
        if (!store.isAutoBackupEnabled() || !store.isBackupEnabled()) {
            NSLog("[IosBackup] auto-backup disabled — skipping run")
            return true
        }
        val folders = store.savedFolders()
        if (folders.isEmpty()) {
            NSLog("[IosBackup] no saved folders — skipping run")
            return true
        }

        // A BGTask wake may land on a process whose UI never composed, so the
        // LAN reachability probe hasn't run and the effective URL resolves to
        // the public one. Probe once so a local-only server is reachable.
        val urlStore: ServerUrlStore = get()
        if (!urlStore.isLocalReachable() && !urlStore.getLocal().isNullOrEmpty()) {
            runCatching { get<LocalReachabilityProbe>().runProbe() }
                .onFailure { NSLog("[IosBackup] reachability probe failed: ${it.message}") }
        }

        val runner: BackupRunner = get()
        stopRequested = false
        return try {
            val outcome = runner.runBackup(folders, shouldContinue = { !stopRequested && tokenStorage.hasSession() })
            NSLog(
                "[IosBackup] done — total=${outcome.total} uploaded=${outcome.uploaded} " +
                    "skipped=${outcome.skipped} failed=${outcome.failed}"
            )
            // Como en Android: silencio si fue bien, un aviso si quedaron archivos.
            runCatching { IosBackupNotifications.notifyFailures(outcome.failed) }
                .onFailure { NSLog("[IosBackup] failure notification failed: ${it.message}") }
            true
        } catch (ex: Throwable) {
            NSLog("[IosBackup] crashed: ${ex.message}")
            false
        }
    }

    /**
     * Submits a [BGProcessingTaskRequest] so iOS schedules us again. Safe
     * to call multiple times — BGTaskScheduler simply replaces the
     * pending request for the same identifier.
     *
     * Call this:
     * - After enabling auto-backup in settings.
     * - At the end of every BGTask handler (so the next run is queued).
     */
    fun scheduleNext() {
        val prefs = currentPreferences()
        if (!prefs.enabled) {
            NSLog("[IosBackup] auto-backup off — not scheduling")
            return
        }

        val request = BGProcessingTaskRequest(TASK_IDENTIFIER).apply {
            requiresNetworkConnectivity = true
            // BGTask requires charging is the closest equivalent to the
            // Android "only while charging" constraint.
            requiresExternalPower = prefs.requireCharging
            earliestBeginDate = NSDate.dateWithTimeIntervalSinceNow(MIN_DELAY_SECONDS)
        }

        // Submission can fail when the user has restricted background
        // refresh, or when iOS is throttling us. Log and move on; the next
        // foreground prefs change will re-attempt.
        val error = submit(request)
        if (error == null) {
            NSLog(
                "[IosBackup] scheduled next BGProcessingTask — requireCharging=${prefs.requireCharging}"
            )
        } else {
            NSLog("[IosBackup] failed to schedule next task: $error")
        }
    }

    /**
     * Best-effort "run as soon as you can": submitted with no earliest
     * date, because the user just enabled auto-backup and expects something
     * to happen. It still waits for external power when the preference asks
     * for it, like the periodic request: the screen says "se subirá cuando
     * esté cargando". iOS owns the actual timing (BGProcessingTask has no
     * guaranteed "now"). The task handler reschedules the periodic request
     * when it completes.
     */
    fun scheduleImmediate() {
        val prefs = currentPreferences()
        if (!prefs.enabled) {
            NSLog("[IosBackup] auto-backup off — not scheduling immediate run")
            return
        }

        val request = BGProcessingTaskRequest(TASK_IDENTIFIER).apply {
            requiresNetworkConnectivity = true
            requiresExternalPower = prefs.requireCharging
            earliestBeginDate = null
        }

        val error = submit(request)
        if (error == null) {
            NSLog("[IosBackup] requested immediate BGProcessingTask")
        } else {
            NSLog("[IosBackup] failed to request immediate task: $error")
        }
    }

    /**
     * Why the last submission failed (background refresh disabled, too many
     * pending requests, unsupported on the simulator…), or null after a
     * successful one.
     */
    @Volatile
    var lastScheduleError: String? = null
        private set

    /**
     * Submits [request] and returns the failure reason, or null on success.
     * Objective-C reports the failure through the NSError out-parameter and
     * the Boolean result, never as an exception, so a Kotlin try/catch around
     * the call (with `error = null`) could not see it.
     */
    private fun submit(request: BGProcessingTaskRequest): String? = memScoped {
        val errorRef = alloc<ObjCObjectVar<NSError?>>()
        val submitted = BGTaskScheduler.sharedScheduler.submitTaskRequest(request, errorRef.ptr)
        val reason = if (submitted) null
            else errorRef.value?.localizedDescription ?: "unknown error"
        lastScheduleError = reason
        reason
    }

    /** Removes any pending BGTask request. Called when the user disables auto-backup. */
    fun cancelPending() {
        BGTaskScheduler.sharedScheduler.cancelTaskRequestWithIdentifier(TASK_IDENTIFIER)
        NSLog("[IosBackup] cancelled pending BGTask request")
    }
}
