package com.photonne.app.ui.actions

import com.photonne.app.ui.theme.IconSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.photonne.app.resources.Res
import com.photonne.app.resources.action_cancel
import com.photonne.app.resources.actions_working_download
import com.photonne.app.resources.actions_working_download_progress
import com.photonne.app.resources.actions_working_link
import com.photonne.app.resources.actions_working_share
import com.photonne.app.resources.actions_working_share_progress
import com.photonne.app.resources.operations_backup
import com.photonne.app.resources.operations_less
import com.photonne.app.resources.operations_more
import com.photonne.app.resources.operations_more_description
import com.photonne.app.resources.operations_motion_clips
import com.photonne.app.resources.operations_move
import com.photonne.app.resources.operations_verify
import com.photonne.app.resources.upload_pill_pending
import com.photonne.app.ui.theme.ChromeElevation
import com.photonne.app.ui.theme.PillShape
import com.photonne.app.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The one floating pill for everything long that is running: download, ZIP,
 * share, link, move, the upload queue and the backup. The most pressing goes
 * first; with more than one, "+N" unfolds the rest, each with its own
 * progress and Cancel. Before, the upload had a pill of its own, the backup
 * only showed inside its screen and a move nowhere.
 */
@Composable
fun OperationsPill(
    operations: List<RunningOperation>,
    modifier: Modifier = Modifier,
) {
    if (operations.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    // Down to one again: nothing left to unfold.
    LaunchedEffect(operations.size > 1) { if (operations.size <= 1) expanded = false }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        AnimatedVisibility(visible = expanded) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                operations.drop(1).forEach { OperationRow(it) }
            }
        }
        OperationRow(
            operation = operations.first(),
            more = (operations.size - 1).takeIf { it > 0 },
            expanded = expanded,
            onToggleMore = { expanded = !expanded }
        )
    }
}

@Composable
private fun OperationRow(
    operation: RunningOperation,
    more: Int? = null,
    expanded: Boolean = false,
    onToggleMore: () -> Unit = {},
) {
    val message = operationMessage(operation)
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(
                start = Spacing.lg,
                end = if (operation.onCancel != null || more != null) Spacing.xs else Spacing.lg,
                top = Spacing.xs,
                bottom = Spacing.xs
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val progress = operation.progress
            if (progress != null) {
                CircularProgressIndicator(progress = { progress }, strokeWidth = 2.dp, modifier = Modifier.size(IconSize.chip))
            } else {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(IconSize.chip))
            }
            Text(
                message,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
            )
            if (more != null) {
                val description = stringResource(
                    if (expanded) Res.string.operations_less else Res.string.operations_more_description, more
                )
                TextButton(
                    onClick = onToggleMore,
                    modifier = Modifier.semantics { contentDescription = description }
                ) {
                    Text(stringResource(Res.string.operations_more, more))
                }
            }
            val cancel = operation.onCancel
            if (cancel != null) {
                TextButton(onClick = cancel) { Text(stringResource(Res.string.action_cancel)) }
            }
        }
    }
    val pillModifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    val open = operation.onOpen
    if (open != null) {
        Surface(
            onClick = open,
            modifier = pillModifier,
            shape = PillShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 3.dp,
            shadowElevation = ChromeElevation.bar,
            content = content
        )
    } else {
        Surface(
            modifier = pillModifier,
            shape = PillShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 3.dp,
            shadowElevation = ChromeElevation.bar,
            content = content
        )
    }
}

@Composable
private fun operationMessage(operation: RunningOperation): String {
    val percent = operation.progress?.let { (it * 100).toInt() }
    return when (operation.kind) {
        OperationKind.Download -> if (percent != null) {
            stringResource(Res.string.actions_working_download_progress, percent)
        } else stringResource(Res.string.actions_working_download)
        OperationKind.Share -> if (percent != null) {
            stringResource(Res.string.actions_working_share_progress, percent)
        } else stringResource(Res.string.actions_working_share)
        OperationKind.Link -> stringResource(Res.string.actions_working_link)
        OperationKind.Move -> pluralStringResource(Res.plurals.operations_move, operation.count, operation.count)
        OperationKind.Upload -> pluralStringResource(Res.plurals.upload_pill_pending, operation.count, operation.count)
        OperationKind.Backup -> stringResource(Res.string.operations_backup, operation.done, operation.count)
        OperationKind.Verify -> stringResource(Res.string.operations_verify, operation.done, operation.count)
        OperationKind.MotionClips -> stringResource(Res.string.operations_motion_clips, operation.done, operation.count)
    }
}
