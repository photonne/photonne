package com.photonne.app.ui.folder

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.photonne.app.ui.library.ConfirmActionDialog
import com.photonne.app.resources.Res
import com.photonne.app.resources.action_delete
import com.photonne.app.resources.folder_create_shared_hint
import com.photonne.app.resources.folder_create_shared_label
import com.photonne.app.resources.folder_delete_message
import com.photonne.app.resources.folder_delete_message_items
import com.photonne.app.resources.folder_delete_title
import com.photonne.app.resources.folder_field_name
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.photonne.app.ui.theme.Spacing
import com.photonne.app.ui.theme.SheetHeader
import com.photonne.app.ui.theme.CompactPrimaryButton
import com.photonne.app.ui.theme.CompactSecondaryButton
import com.photonne.app.ui.theme.SheetActions
import com.photonne.app.resources.action_cancel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderFormDialog(
    title: String,
    confirmLabel: String,
    initialName: String = "",
    isSubmitting: Boolean,
    errorMessage: String? = null,
    showSharedSpaceOption: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (name: String, isSharedSpace: Boolean) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var isSharedSpace by remember { mutableStateOf(false) }
    val canSubmit = name.trim().isNotEmpty() && !isSubmitting
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nameFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { nameFocus.requestFocus() }
    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            SheetHeader(title)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.folder_field_name)) },
                singleLine = true,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = {
                    if (canSubmit) {
                        onConfirm(name.trim(), showSharedSpaceOption && isSharedSpace)
                    }
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(nameFocus)
            )
            if (showSharedSpaceOption) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = isSharedSpace,
                            enabled = !isSubmitting,
                            role = Role.Checkbox,
                            onValueChange = { isSharedSpace = it }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isSharedSpace,
                        // La fila entera es el control: una sola parada para el lector.
                        onCheckedChange = null,
                        enabled = !isSubmitting
                    )
                    Spacer(Modifier.width(Spacing.xs))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(Res.string.folder_create_shared_label),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            stringResource(Res.string.folder_create_shared_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (errorMessage != null) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error)
            }
            SheetActions {
                CompactSecondaryButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = onDismiss,
                    enabled = !isSubmitting
                )
                CompactPrimaryButton(
                    label = confirmLabel,
                    onClick = { onConfirm(name.trim(), showSharedSpaceOption && isSharedSpace) },
                    enabled = canSubmit,
                    isLoading = isSubmitting
                )
            }
        }
    }
}

@Composable
fun DeleteFolderDialog(
    folderName: String,
    isSubmitting: Boolean,
    itemCount: Int = 0,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    ConfirmActionDialog(
        title = stringResource(Res.string.folder_delete_title),
        message = if (itemCount > 0) {
            pluralStringResource(
                Res.plurals.folder_delete_message_items, itemCount, folderName, itemCount
            )
        } else {
            stringResource(Res.string.folder_delete_message, folderName)
        },
        confirmLabel = stringResource(Res.string.action_delete),
        isDestructive = true,
        isSubmitting = isSubmitting,
        errorMessage = errorMessage,
        onDismiss = onDismiss,
        onConfirm = onConfirm
    )
}
