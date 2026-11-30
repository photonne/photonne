package com.photonne.app.ui.actions

import com.photonne.app.data.devicebackup.DeviceBackupRepository
import com.photonne.app.ui.devicebackup.DeviceBackupUiState
import com.photonne.app.ui.devicebackup.SyncProgress
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RunningOperationsTest {

    private fun operations(
        working: AssetActionWorking = AssetActionWorking.Idle,
        moving: Int = 0,
        uploadPending: Int = 0,
        backup: DeviceBackupUiState = DeviceBackupUiState(),
        showUpload: Boolean = true,
        showBackup: Boolean = true,
    ) = runningOperations(
        working = working,
        workingProgress = 0.4f,
        onCancelWorking = {},
        moving = moving,
        uploadPending = uploadPending,
        onOpenUpload = {},
        onCancelUpload = {},
        backup = backup,
        onOpenBackup = {},
        onStopBackup = {},
        showUpload = showUpload,
        showBackup = showBackup,
    )

    private val syncing = DeviceBackupUiState(
        isSyncing = true,
        syncProgress = SyncProgress(total = 10, completed = 3, skipped = 1, failed = 0)
    )

    @Test
    fun nothing_running_means_no_pill() {
        assertTrue(operations().isEmpty())
    }

    @Test
    fun what_the_user_just_asked_for_goes_first() {
        val ops = operations(
            working = AssetActionWorking.Downloading,
            moving = 5,
            uploadPending = 2,
            backup = syncing
        )
        assertEquals(
            listOf(OperationKind.Download, OperationKind.Move, OperationKind.Upload, OperationKind.Backup),
            ops.map { it.kind }
        )
        assertEquals(0.4f, ops[0].progress)
        assertNotNull(ops[0].onCancel)
        // A move is one request: nothing to cancel.
        assertNull(ops[1].onCancel)
        assertEquals(5, ops[1].count)
    }

    @Test
    fun the_backup_counts_files_done_and_stops_only_when_it_can() {
        val op = operations(backup = syncing).single()
        assertEquals(4, op.done)
        assertEquals(10, op.count)
        assertNotNull(op.onCancel)
        assertNotNull(op.onOpen)

        // The system's own pass can't be cut alone.
        val background = operations(
            backup = syncing.copy(activeOrigin = com.photonne.app.data.devicebackup.BackupOrigin.Background)
        ).single()
        assertNull(background.onCancel)
    }

    @Test
    fun a_check_without_real_work_stays_out() {
        val idleCheck = DeviceBackupUiState(
            isCheckingHashes = true,
            hashProgress = DeviceBackupRepository.VerificationProgress(hashedCount = 0, hashTotal = 0)
        )
        assertTrue(operations(backup = idleCheck).isEmpty())
        val realCheck = idleCheck.copy(
            hashProgress = DeviceBackupRepository.VerificationProgress(hashedCount = 50, hashTotal = 200)
        )
        assertEquals(OperationKind.Verify, operations(backup = realCheck).single().kind)
    }

    @Test
    fun queues_stay_out_where_their_screen_shows_them() {
        assertTrue(operations(uploadPending = 3, backup = syncing, showUpload = false, showBackup = false).isEmpty())
    }

    @Test
    fun a_move_counts_while_it_runs() = runTest {
        val gate = CompletableDeferred<Unit>()
        val move = async { RunningMoves.track(7) { gate.await() } }
        yield()
        assertEquals(7, RunningMoves.moving.value)
        gate.complete(Unit)
        move.await()
        assertEquals(0, RunningMoves.moving.value)
    }
}
