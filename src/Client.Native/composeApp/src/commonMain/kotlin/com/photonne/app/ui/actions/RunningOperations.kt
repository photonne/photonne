package com.photonne.app.ui.actions

import com.photonne.app.ui.devicebackup.DeviceBackupUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** What a running operation is, which decides its words in the pill. */
enum class OperationKind { Download, Share, Link, Move, Upload, Backup, Verify, MotionClips }

/**
 * One long operation under way, as the operations pill shows it.
 *
 * @param count how many items it works on (photos moved, uploads pending,
 *   files to copy…); 0 when it doesn't say.
 * @param done how many of [count] are finished, for "N de M".
 * @param progress 0..1 when known; null draws an indeterminate ring.
 * @param onCancel stops it; null when it can't be stopped from here (a move
 *   is one request, a backup the system runs can't be cut alone).
 * @param onOpen goes to the screen that shows it in full; null for none.
 */
data class RunningOperation(
    val kind: OperationKind,
    val count: Int = 0,
    val done: Int = 0,
    val progress: Float? = null,
    val onCancel: (() -> Unit)? = null,
    val onOpen: (() -> Unit)? = null,
)

/**
 * Photos being moved to a folder right now, across every screen that moves
 * them (Fotos, a folder, Para organizar…). A move is one server request, so
 * there's no progress to give, but a big one takes a while and nothing else
 * said it was still going once the selection bar closed.
 */
object RunningMoves {
    private val _moving = MutableStateFlow(0)
    val moving: StateFlow<Int> = _moving.asStateFlow()

    /** Counts [count] photos as moving while [block] runs. */
    suspend fun <T> track(count: Int, block: suspend () -> T): T {
        _moving.update { it + count }
        try {
            return block()
        } finally {
            _moving.update { it - count }
        }
    }
}

/**
 * Everything running now, most pressing first: what the user just asked for
 * (download, share, link, move), then the upload queue, then the backup.
 * [showQueues] false leaves out the upload and the backup (on their own
 * screens, and in the viewer, which has its own chrome).
 */
internal fun runningOperations(
    working: AssetActionWorking,
    workingProgress: Float?,
    onCancelWorking: () -> Unit,
    moving: Int,
    uploadPending: Int,
    onOpenUpload: () -> Unit,
    onCancelUpload: () -> Unit,
    backup: DeviceBackupUiState,
    onOpenBackup: () -> Unit,
    onStopBackup: () -> Unit,
    showUpload: Boolean,
    showBackup: Boolean,
): List<RunningOperation> = buildList {
    when (working) {
        AssetActionWorking.Idle -> Unit
        AssetActionWorking.Downloading ->
            add(RunningOperation(OperationKind.Download, progress = workingProgress, onCancel = onCancelWorking))
        AssetActionWorking.Sharing ->
            add(RunningOperation(OperationKind.Share, progress = workingProgress, onCancel = onCancelWorking))
        AssetActionWorking.CreatingLink ->
            add(RunningOperation(OperationKind.Link, onCancel = onCancelWorking))
    }
    if (moving > 0) add(RunningOperation(OperationKind.Move, count = moving))
    if (showUpload && uploadPending > 0) {
        add(
            RunningOperation(
                OperationKind.Upload,
                count = uploadPending,
                onCancel = onCancelUpload,
                onOpen = onOpenUpload
            )
        )
    }
    if (showBackup) {
        val stop = if (backup.canStopCurrentPass) onStopBackup else null
        val sync = backup.syncProgress
        val hashes = backup.hashProgress
        val clips = backup.motionClipProgress
        when {
            backup.isSyncing && sync != null && sync.total > 0 -> add(
                RunningOperation(
                    OperationKind.Backup,
                    count = sync.total,
                    done = sync.completed + sync.skipped + sync.failed,
                    progress = sync.fraction,
                    onCancel = stop,
                    onOpen = onOpenBackup
                )
            )
            // Only a check with real work: the quick one on every visit to
            // Backup would make the pill blink.
            backup.isCheckingHashes && hashes != null && hashes.hashTotal > 0 -> add(
                RunningOperation(
                    OperationKind.Verify,
                    count = hashes.hashTotal,
                    done = hashes.hashedCount,
                    progress = (hashes.hashedCount.toFloat() / hashes.hashTotal).coerceIn(0f, 1f),
                    onCancel = stop,
                    onOpen = onOpenBackup
                )
            )
            clips != null && clips.total > 0 -> add(
                RunningOperation(
                    OperationKind.MotionClips,
                    count = clips.total,
                    done = clips.done,
                    progress = clips.fraction,
                    onCancel = stop,
                    onOpen = onOpenBackup
                )
            )
        }
    }
}
