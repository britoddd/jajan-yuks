package com.amdg.jajanyuks.ui.auth

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amdg.jajanyuks.R
import com.amdg.jajanyuks.domain.Role
import com.amdg.jajanyuks.ui.components.JajanLogo
import com.amdg.jajanyuks.ui.theme.Spacing
import kotlinx.coroutines.delay

@Composable
fun LoginScreen(
    onLoggedIn: (Role) -> Unit,
    onGoToRegister: () -> Unit,
    viewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // `rememberSaveable` also survives screen rotation, unlike plain `remember`.
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val emailFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { emailFocus.requestFocus() }

    AuthForm(title = stringResource(R.string.login_title), state = state) {
        EmailField(
            value = email,
            onChange = { email = it },
            modifier = Modifier.focusRequester(emailFocus),
            onNext = { focusManager.moveFocus(FocusDirection.Down) },
        )
        PasswordField(
            value = password,
            onChange = { password = it },
            onDone = {
                focusManager.clearFocus()
                viewModel.signIn(email, password, onLoggedIn)
            },
        )
        AuthSubmitButton(
            text = stringResource(R.string.login_button),
            loading = state.loading,
            onClick = {
                focusManager.clearFocus()
                viewModel.signIn(email, password, onLoggedIn)
            },
        )
        TextButton(onClick = onGoToRegister) { Text(stringResource(R.string.go_to_register)) }
    }
}

@Composable
fun RegisterScreen(
    onRegistered: (Role) -> Unit,
    onGoToLogin: () -> Unit,
    viewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(Role.BUYER) }
    val nameFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { nameFocus.requestFocus() }

    AuthForm(title = stringResource(R.string.register_title), state = state) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
        )
        EmailField(
            value = email,
            onChange = { email = it },
            onNext = { focusManager.moveFocus(FocusDirection.Down) },
        )
        PasswordField(
            value = password,
            onChange = { password = it },
            onDone = {
                focusManager.clearFocus()
                viewModel.register(name, email, password, role, onRegistered)
            },
        )
        Text(stringResource(R.string.register_as))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            FilterChip(
                selected = role == Role.SELLER,
                onClick = { role = Role.SELLER },
                label = { Text(stringResource(R.string.role_seller)) },
            )
            FilterChip(
                selected = role == Role.BUYER,
                onClick = { role = Role.BUYER },
                label = { Text(stringResource(R.string.role_buyer)) },
            )
        }
        AuthSubmitButton(
            text = stringResource(R.string.register_button),
            loading = state.loading,
            onClick = {
                focusManager.clearFocus()
                viewModel.register(name, email, password, role, onRegistered)
            },
        )
        TextButton(onClick = onGoToLogin) { Text(stringResource(R.string.go_to_login)) }
    }
}

// Shared layout: starts at top (no jump when switching Masuk/Daftar), animates smoothly to exact vertical center on unfocus.
@Composable
private fun AuthForm(title: String, state: AuthUiState, content: @Composable () -> Unit) {
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    var hasFocus by remember { mutableStateOf(true) }
    var settled by remember { mutableStateOf(false) }
    var contentHeightPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        delay(100)
        settled = true
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
            .onFocusChanged { if (settled) hasFocus = it.hasFocus }
            .imePadding(),
    ) {
        val contentHeight = with(density) { contentHeightPx.toDp() }
        val centeredTop = ((maxHeight - contentHeight) / 2).coerceAtLeast(Spacing.md)
        val topSpace by animateDpAsState(
            targetValue = if (hasFocus || contentHeightPx == 0) Spacing.md else centeredTop,
            animationSpec = tween(durationMillis = 250),
            label = "authTopSpace",
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(topSpace))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { contentHeightPx = it.height },
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                JajanLogo(size = 112.dp)
                Spacer(Modifier.height(Spacing.xxs))
                Text(title, style = MaterialTheme.typography.headlineSmall)
                content()
                state.error?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(Spacing.md))
        }
    }
}

@Composable
private fun AuthSubmitButton(text: String, loading: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !loading,
        modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Text(text)
        }
    }
}

@Composable
private fun EmailField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onNext: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.email_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun PasswordField(
    value: String,
    onChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.password_label)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}
