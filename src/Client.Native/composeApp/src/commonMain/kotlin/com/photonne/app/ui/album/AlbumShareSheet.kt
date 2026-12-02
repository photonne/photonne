package com.photonne.app.ui.album

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.photonne.app.data.models.AlbumMemberRole
import com.photonne.app.data.models.AlbumPermission
import com.photonne.app.data.models.AlbumShareLink
import com.photonne.app.resources.Res
import com.photonne.app.resources.action_close
import com.photonne.app.resources.action_invite
import com.photonne.app.resources.album_share_links
import com.photonne.app.resources.album_share_people
import com.photonne.app.resources.album_share_sheet_title
import com.photonne.app.resources.permissions_empty
import com.photonne.app.resources.share_action_new
import com.photonne.app.resources.share_action_share_failed
import com.photonne.app.resources.share_action_share_link
import com.photonne.app.resources.share_empty
import com.photonne.app.resources.share_link_copied
import com.photonne.app.resources.share_qr_hint
import com.photonne.app.resources.share_qr_title
import com.photonne.app.ui.actions.AssetSharing
import com.photonne.app.ui.main.LocalSnackbarController
import com.photonne.app.ui.share.MemberRow
import com.photonne.app.ui.theme.CompactSecondaryButton
import com.photonne.app.ui.theme.SheetActions
import com.photonne.app.ui.theme.SheetHeader
import com.photonne.app.ui.theme.Spacing
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * One "Compartir" sheet per album: the people it is shared with and its
 * public links, together. Before, "Miembros" and "Compartir" were two sheets
 * from two menu entries for one question: who can see this album.
 *
 * Each link copies, goes to the system share sheet, shows its QR for someone
 * in the room to scan, edits and revokes; a photo request link says how many
 * photos guests have sent. [showMembers] and [showLinks] follow what the
 * user may do: an editor shares links but doesn't manage members.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumShareSheet(
    albumName: String,
    showMembers: Boolean,
    members: AlbumPermissionsUiState,
    showLinks: Boolean,
    links: AlbumSharesUiState,
    onDismiss: () -> Unit,
    onInvite: () -> Unit,
    onChangeRole: (AlbumPermission, AlbumMemberRole) -> Unit,
    onRevokeMember: (AlbumPermission) -> Unit,
    onCreateLink: () -> Unit,
    onEditLink: (AlbumShareLink) -> Unit,
    onRevokeLink: (token: String) -> Unit,
    /** Opens the photos guests sent through a request link. */
    onOpenGuestPhotos: (AlbumShareLink) -> Unit = {},
) {
    val clipboard = LocalClipboardManager.current
    val snackbar = LocalSnackbarController.current
    val copiedMessage = stringResource(Res.string.share_link_copied)
    val shareFailedMessage = stringResource(Res.string.share_action_share_failed)
    val sharing: AssetSharing = koinInject()
    val scope = rememberCoroutineScope()
    val shareUrl: (String) -> Unit = { url ->
        scope.launch {
            runCatching { sharing.shareText(url) }
                .onFailure { error -> snackbar?.show(error.message ?: shareFailedMessage) }
        }
    }
    var qrLink by remember { mutableStateOf<AlbumShareLink?>(null) }
    val busy = members.isMutating || links.isMutating
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            SheetHeader(stringResource(Res.string.album_share_sheet_title, albumName))
            LazyColumn(
                modifier = Modifier.heightIn(min = 140.dp, max = 560.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs)
            ) {
                if (showMembers) {
                    item(key = "people-header") {
                        SectionHeader(
                            title = stringResource(Res.string.album_share_people),
                            action = stringResource(Res.string.action_invite),
                            enabled = !busy,
                            onAction = onInvite
                        )
                    }
                    when {
                        members.isLoading && members.members.isEmpty() -> item(key = "people-loading") { Loading() }
                        members.members.isEmpty() -> item(key = "people-empty") {
                            EmptyText(stringResource(Res.string.permissions_empty))
                        }
                        else -> items(members.members, key = { "member-${it.id}" }) { member ->
                            MemberRow(
                                member = member,
                                onChangeRole = { role -> onChangeRole(member, role) },
                                onRevoke = { onRevokeMember(member) }
                            )
                        }
                    }
                    members.error?.let { err -> item(key = "people-error") { ErrorText(err.userMessage) } }
                }
                if (showLinks) {
                    item(key = "links-header") {
                        SectionHeader(
                            title = stringResource(Res.string.album_share_links),
                            action = stringResource(Res.string.share_action_new),
                            enabled = !busy,
                            onAction = onCreateLink
                        )
                    }
                    when {
                        links.isLoading && links.links.isEmpty() -> item(key = "links-loading") { Loading() }
                        links.links.isEmpty() -> item(key = "links-empty") {
                            EmptyText(stringResource(Res.string.share_empty))
                        }
                        else -> items(links.links, key = { "link-${it.token}" }) { link ->
                            ShareLinkRow(
                                link = link,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(link.shareUrl))
                                    snackbar?.show(copiedMessage)
                                },
                                onShare = { shareUrl(link.shareUrl) },
                                onEdit = { onEditLink(link) },
                                onRevoke = { onRevokeLink(link.token) },
                                onQr = if (link.shareUrl.isNotBlank()) ({ qrLink = link }) else null,
                                onGuestPhotos = if (link.allowUpload && link.uploadCount > 0) {
                                    { onOpenGuestPhotos(link) }
                                } else null
                            )
                        }
                    }
                    links.error?.let { err -> item(key = "links-error") { ErrorText(err.userMessage) } }
                }
            }
            SheetActions {
                CompactSecondaryButton(
                    label = stringResource(Res.string.action_close),
                    onClick = onDismiss,
                    enabled = !busy
                )
            }
        }
    }

    qrLink?.let { link ->
        ShareQrDialog(
            url = link.shareUrl,
            onShare = { shareUrl(link.shareUrl) },
            onDismiss = { qrLink = null }
        )
    }
}

@Composable
private fun SectionHeader(title: String, action: String, enabled: Boolean, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onAction, enabled = enabled) { Text(action) }
    }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxWidth().padding(Spacing.lg), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = Spacing.xs)
    )
}

@Composable
private fun ErrorText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = Spacing.xs))
}

/**
 * The link as a QR, for someone next to you: they point their camera at the
 * screen instead of waiting for a message. Black on white whatever the
 * theme, which is what scanners read best.
 */
@Composable
private fun ShareQrDialog(url: String, onShare: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.share_qr_title)) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .padding(Spacing.md)
                ) {
                    Image(
                        painter = rememberQrCodePainter(url),
                        contentDescription = url,
                        modifier = Modifier.size(220.dp)
                    )
                }
                Text(
                    stringResource(Res.string.share_qr_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    url,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onShare) { Text(stringResource(Res.string.share_action_share_link)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_close)) }
        }
    )
}
