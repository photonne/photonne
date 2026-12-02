package com.photonne.app.ui.login

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillNode
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalAutofill
import androidx.compose.ui.platform.LocalAutofillTree
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.photonne.app.data.api.rememberApiBaseUrl
import com.photonne.app.resources.Res
import com.photonne.app.resources.app_name
import com.photonne.app.resources.login_step_server
import com.photonne.app.resources.login_step_server_hint
import com.photonne.app.resources.login_server_url
import com.photonne.app.resources.login_local_url
import com.photonne.app.resources.login_local_url_hint
import com.photonne.app.resources.login_continue
import com.photonne.app.resources.login_step_credentials
import com.photonne.app.resources.login_username
import com.photonne.app.resources.login_password
import com.photonne.app.resources.login_oidc
import com.photonne.app.resources.login_or
import com.photonne.app.resources.login_totp_hint
import com.photonne.app.resources.login_totp_code
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import com.photonne.app.resources.login_password_hide
import com.photonne.app.resources.login_password_show
import com.photonne.app.resources.login_remember_me
import com.photonne.app.resources.login_sign_in
import com.photonne.app.resources.login_change_server
import com.photonne.app.resources.login_session_expired
import com.photonne.app.data.auth.AuthState
import com.photonne.app.resources.login_insecure_public_url
import com.photonne.app.data.api.ServerUrlStore
import com.photonne.app.ui.theme.PhotonneIcons
import com.photonne.app.ui.theme.PrimaryActionButton
import com.photonne.app.ui.theme.photonneLogoPainter
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import com.photonne.app.ui.theme.Spacing

@Composable
fun LoginScreen(expiredSession: AuthState.SessionExpired? = null) {
    val viewModel: LoginViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(expiredSession) {
        expiredSession?.let { viewModel.prefillExpiredUsername(it.username) }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Image(
                        painter = photonneLogoPainter(),
                        contentDescription = stringResource(Res.string.app_name),
                        modifier = Modifier.height(56.dp)
                    )
                }
                Spacer(Modifier.height(Spacing.xs))

                if (expiredSession != null) SessionExpiredNotice()

                when (state.step) {
                    LoginStep.ServerUrl -> ServerUrlStep(state, viewModel)
                    LoginStep.Credentials -> CredentialsStep(state, viewModel)
                }
            }
        }
    }
}

/** Lote M3: la sesión caducó sola; sin esto el login aparecía sin motivo. */
@Composable
private fun SessionExpiredNotice() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            modifier = Modifier.padding(Spacing.md)
        ) {
            Icon(PhotonneIcons.Info, contentDescription = null)
            Text(
                stringResource(Res.string.login_session_expired),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun ServerUrlStep(state: LoginUiState, viewModel: LoginViewModel) {
    Text(
        stringResource(Res.string.login_step_server),
        style = MaterialTheme.typography.bodyMedium
    )
    Text(
        stringResource(Res.string.login_step_server_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(Spacing.sm))

    OutlinedTextField(
        value = state.serverUrl,
        onValueChange = viewModel::onServerUrlChange,
        label = { Text(stringResource(Res.string.login_server_url)) },
        placeholder = { Text("https://photos.example.com") },
        supportingText = if (ServerUrlStore.isCleartextToPublicHost(state.serverUrl)) {
            {
                Text(
                    stringResource(Res.string.login_insecure_public_url),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else null,
        enabled = !state.isSubmitting,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Next
        ),
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = state.localUrl,
        onValueChange = viewModel::onLocalUrlChange,
        label = { Text(stringResource(Res.string.login_local_url)) },
        placeholder = { Text("http://192.168.1.10:5000") },
        supportingText = {
            Text(
                stringResource(Res.string.login_local_url_hint),
                style = MaterialTheme.typography.bodySmall
            )
        },
        enabled = !state.isSubmitting,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Go
        ),
        keyboardActions = KeyboardActions(onGo = {
            if (!state.isSubmitting && state.serverUrl.isNotBlank()) {
                viewModel.submitServerUrl()
            }
        }),
        modifier = Modifier.fillMaxWidth()
    )

    state.error?.userMessage?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
    }

    PrimaryActionButton(
        label = stringResource(Res.string.login_continue),
        onClick = viewModel::submitServerUrl,
        enabled = state.serverUrl.isNotBlank(),
        isLoading = state.isSubmitting
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun CredentialsStep(state: LoginUiState, viewModel: LoginViewModel) {
    Text(
        stringResource(Res.string.login_step_credentials),
        style = MaterialTheme.typography.bodyMedium
    )
    val effectiveUrl = rememberApiBaseUrl().ifEmpty { state.serverUrl }
    Text(
        effectiveUrl,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(Spacing.sm))

    OutlinedTextField(
        value = state.username,
        onValueChange = viewModel::onUsernameChange,
        label = { Text(stringResource(Res.string.login_username)) },
        enabled = !state.isSubmitting,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Next
        ),
        modifier = Modifier
            .fillMaxWidth()
            .autofill(
                autofillTypes = listOf(AutofillType.Username, AutofillType.EmailAddress),
                onFill = viewModel::onUsernameChange
            )
    )

    // Ver/ocultar contraseña: en un campo que se escribe una vez y a menudo
    // con teclado torpe, poder comprobarla evita el segundo intento.
    var passwordVisible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = state.password,
        onValueChange = viewModel::onPasswordChange,
        label = { Text(stringResource(Res.string.login_password)) },
        visualTransformation = if (passwordVisible) VisualTransformation.None
        else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                    if (passwordVisible) Icons.Outlined.VisibilityOff
                    else Icons.Outlined.Visibility,
                    contentDescription = if (passwordVisible) stringResource(Res.string.login_password_hide)
                    else stringResource(Res.string.login_password_show)
                )
            }
        },
        enabled = !state.isSubmitting,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Go
        ),
        keyboardActions = KeyboardActions(onGo = {
            if (!state.isSubmitting) viewModel.submit()
        }),
        modifier = Modifier
            .fillMaxWidth()
            .autofill(
                autofillTypes = listOf(AutofillType.Password),
                onFill = viewModel::onPasswordChange
            )
    )

    if (state.needsTotp) {
        // Two-step verification: the code from the authenticator app (or a
        // recovery code, hence plain text rather than digits only).
        val codeFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { codeFocus.requestFocus() }
        OutlinedTextField(
            value = state.totpCode,
            onValueChange = viewModel::onTotpCodeChange,
            label = { Text(stringResource(Res.string.login_totp_code)) },
            supportingText = { Text(stringResource(Res.string.login_totp_hint)) },
            enabled = !state.isSubmitting,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Go
            ),
            keyboardActions = KeyboardActions(onGo = {
                if (!state.isSubmitting) viewModel.submit()
            }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(codeFocus)
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = state.rememberMe,
                enabled = !state.isSubmitting,
                role = Role.Checkbox,
                onValueChange = { viewModel.onRememberMeChange(it) }
            )
    ) {
        Checkbox(
            checked = state.rememberMe,
            onCheckedChange = null,
            enabled = !state.isSubmitting
        )
        Text(
            stringResource(Res.string.login_remember_me),
            style = MaterialTheme.typography.bodyMedium
        )
    }

    state.error?.userMessage?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
    }

    PrimaryActionButton(
        label = stringResource(Res.string.login_sign_in),
        onClick = viewModel::submit,
        isLoading = state.isSubmitting
    )

    state.oidcName?.let { provider ->
        Text(
            stringResource(Res.string.login_or),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        androidx.compose.material3.OutlinedButton(
            onClick = viewModel::startOidc,
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(Res.string.login_oidc, provider))
        }
    }

    TextButton(
        onClick = viewModel::changeServer,
        enabled = !state.isSubmitting,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(Res.string.login_change_server))
    }
}

/**
 * Registers the field with Android's autofill framework so password managers
 * (1Password, Bitwarden, Google, …) can detect and fill it. No-op on iOS and
 * desktop, where Compose Multiplatform does not yet bridge to native autofill.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Modifier.autofill(
    autofillTypes: List<AutofillType>,
    onFill: (String) -> Unit
): Modifier {
    val autofill = LocalAutofill.current
    val autofillTree = LocalAutofillTree.current
    val currentOnFill by rememberUpdatedState(onFill)
    val autofillNode = remember(autofillTypes) {
        AutofillNode(
            autofillTypes = autofillTypes,
            onFill = { value -> currentOnFill(value) }
        )
    }
    DisposableEffect(autofillNode) {
        autofillTree += autofillNode
        onDispose { autofillTree.children.remove(autofillNode.id) }
    }
    return this
        .onGloballyPositioned { coordinates ->
            autofillNode.boundingBox = coordinates.boundsInWindow()
        }
        .onFocusChanged { focusState ->
            autofill?.run {
                if (focusState.isFocused) {
                    requestAutofillForNode(autofillNode)
                } else {
                    cancelAutofillForNode(autofillNode)
                }
            }
        }
}
