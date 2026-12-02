package com.photonne.app.ui.admin

import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.photonne.app.ui.theme.PhotonneIcons
import com.photonne.app.ui.theme.Spacing
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.photonne.app.data.models.UserDto
import com.photonne.app.resources.Res
import com.photonne.app.resources.admin_user_action_new
import com.photonne.app.resources.admin_user_inactive_badge
import com.photonne.app.resources.admin_user_last_login
import com.photonne.app.resources.admin_user_never_logged_in
import com.photonne.app.resources.admin_user_primary_admin_badge
import com.photonne.app.resources.admin_user_quota_format
import com.photonne.app.resources.admin_user_role_admin
import com.photonne.app.resources.admin_user_role_user
import com.photonne.app.resources.admin_users_empty
import com.photonne.app.ui.main.CreateAction
import org.jetbrains.compose.resources.stringResource
import com.photonne.app.ui.format.humanBytes
import com.photonne.app.ui.format.StorageQuotaLevel
import com.photonne.app.ui.format.storageQuotaFraction
import com.photonne.app.ui.format.storageQuotaLevel
import com.photonne.app.ui.theme.PhotonneColors
import com.photonne.app.resources.admin_user_quota_exceeded
import com.photonne.app.resources.admin_user_quota_usage_format
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUsersScreen(
    title: String,
    onBack: () -> Unit,
    onCreateNew: () -> Unit,
    viewModel: AdminUsersViewModel,
    onEdit: (UserDto) -> Unit,
    onChromeVisibleChange: (Boolean) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Every entry, not just the first: last logins and quotas went stale for
    // the whole session otherwise. The rows on screen stay while it reloads.
    LaunchedEffect(Unit) { viewModel.refresh() }

    AdminListScaffold(
        title = title,
        onBack = onBack,
        onChromeVisibleChange = onChromeVisibleChange,
        isLoading = state.isLoading,
        isEmpty = state.users.isEmpty(),
        error = state.error,
        onRefresh = viewModel::refresh,
        emptyIcon = PhotonneIcons.Members,
        emptyTitle = stringResource(Res.string.admin_users_empty),
        resultMessage = state.statusMessage,
        onResultShown = viewModel::consumeStatus,
        onDismissError = viewModel::clearMessages,
        actions = {
            CreateAction(
                icon = Icons.Outlined.PersonAdd,
                contentDescription = stringResource(Res.string.admin_user_action_new),
                onClick = onCreateNew
            )
        }
    ) {
        items(state.users, key = { it.id }) { user ->
            UserRow(
                user = user,
                // Stats cover every user; one missing from them has nothing stored.
                usedBytes = state.usedBytesByUser?.let { it[user.id] ?: 0L },
                onClick = { onEdit(user) }
            )
        }
    }
}

@Composable
private fun UserRow(user: UserDto, usedBytes: Long?, onClick: () -> Unit) {
    val quota = user.storageQuotaBytes?.takeIf { it > 0 }
    val quotaFraction = usedBytes?.let { storageQuotaFraction(it, quota) }
    val quotaLevel = quotaFraction?.let { storageQuotaLevel(it) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            val displayName = listOfNotNull(
                user.firstName?.takeIf { it.isNotBlank() },
                user.lastName?.takeIf { it.isNotBlank() }
            ).joinToString(" ").ifBlank { user.username }
            Text(displayName, style = MaterialTheme.typography.titleMedium)
            Text(
                user.email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Spacing.xs))
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val roleLabel = if (user.role.equals("Admin", ignoreCase = true)) {
                    stringResource(Res.string.admin_user_role_admin)
                } else {
                    stringResource(Res.string.admin_user_role_user)
                }
                MetricPill(roleLabel)
                if (user.isPrimaryAdmin) {
                    MetricPill(
                        stringResource(Res.string.admin_user_primary_admin_badge),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (!user.isActive) {
                    MetricPill(
                        stringResource(Res.string.admin_user_inactive_badge),
                        container = MaterialTheme.colorScheme.errorContainer,
                        content = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                if (quotaLevel == StorageQuotaLevel.Exceeded) {
                    MetricPill(
                        stringResource(Res.string.admin_user_quota_exceeded),
                        container = MaterialTheme.colorScheme.errorContainer,
                        content = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            val lastLogin = adminDateTime(user.lastLoginAt)
            Text(
                text = if (lastLogin != null) {
                    stringResource(Res.string.admin_user_last_login, lastLogin)
                } else {
                    stringResource(Res.string.admin_user_never_logged_in)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (quota != null) {
                // With the usage known, how full the quota is — in amber from
                // 90 % and in red past it, like the account's own storage page.
                Text(
                    if (usedBytes != null && quotaFraction != null) stringResource(
                        Res.string.admin_user_quota_usage_format,
                        humanBytes(usedBytes),
                        humanBytes(quota),
                        (quotaFraction * 100).roundToInt()
                    ) else stringResource(Res.string.admin_user_quota_format, humanBytes(quota)),
                    style = MaterialTheme.typography.bodySmall,
                    color = when (quotaLevel) {
                        StorageQuotaLevel.Exceeded -> MaterialTheme.colorScheme.error
                        StorageQuotaLevel.Warning -> PhotonneColors.warning
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
