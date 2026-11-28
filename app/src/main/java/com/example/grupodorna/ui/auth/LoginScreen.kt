package com.example.grupodorna.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LoginScreen(
    state: AuthUiState,
    onUsernameChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    companyName: String = "GRUPO DORNA",
    onChangeCompany: (() -> Unit)? = null
) {
    // Deliberately not rememberTextFieldState/rememberSaveable: never persist the password in memory/state
    val password = remember { TextFieldState() }
    var passwordVisible by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { password.edit { replace(0, length, "") } }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val canEdit = state.isLoginAvailable && !state.isSubmitting
    val submit = {
        if (canEdit) {
            val value = password.text.toString()
            password.edit { replace(0, length, "") }
            focus.clearFocus()
            keyboard?.hide()
            onSubmit(value)
        }
    }

    val isAnrod = companyName.contains("Anrod", ignoreCase = true)
    DornaDarkStatusBarEffect()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(dornaBg())
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        // Top Curved Hero Block
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(DornaFigmaNavy)
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header brand logo & text
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isAnrod) 60.dp else 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(if (isAnrod) R.drawable.anrod_latem else R.drawable.dorna_logo),
                            contentDescription = if (isAnrod) "Logo Anrod Latem" else "Logo Dorna",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column {
                        Text(
                            text = if (isAnrod) "ANROD LATEM" else "GRUPO DORNA",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (isAnrod) "Construcción técnica" else "Gestión empresarial",
                            color = Color(0xFFB4C4D4),
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                // Optional change company link
                Text(
                    text = "< Cambiar empresa",
                    color = Color(0xFF9FC7FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable { onChangeCompany?.invoke() }
                        .padding(vertical = 4.dp)
                )

                Spacer(Modifier.height(8.dp))

                // Eyebrow label
                Text(
                    text = stringResource(R.string.login_title),
                    color = DornaFigmaEyebrowBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Spacer(Modifier.height(8.dp))

                // Welcome title
                Text(
                    text = "Bienvenido de nuevo",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Introduce tus credenciales para acceder a $companyName.",
                    color = Color(0xFFC1CFDD),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }

        // Form Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val usernameError = stringResource(R.string.login_username_required)
            val passwordError = stringResource(R.string.login_password_required)
            val passwordMissing = state.passwordMissing && password.text.isEmpty()

            if (!state.isLoginAvailable) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(dornaCardBg())
                        .padding(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.login_pending),
                        style = MaterialTheme.typography.bodyMedium,
                        color = dornaTextSecondary()
                    )
                }
            }

            // Username Field
            OutlinedTextField(
                value = state.username,
                onValueChange = onUsernameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { if (state.usernameMissing) error(usernameError) }
                    .testTag("login_username"),
                enabled = canEdit,
                singleLine = true,
                label = { Text(stringResource(R.string.login_username)) },
                placeholder = {
                    Text(
                        text = "socio@grupodorna.es",
                        color = dornaTextMuted(),
                        fontSize = 14.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = dornaTextPrimary(),
                    unfocusedTextColor = dornaTextPrimary(),
                    focusedContainerColor = dornaCardBg(),
                    unfocusedContainerColor = dornaCardBg(),
                    focusedBorderColor = DornaFigmaBlue,
                    unfocusedBorderColor = dornaCardBorder(),
                    errorBorderColor = DornaFigmaRed
                ),
                shape = RoundedCornerShape(11.dp),
                isError = state.usernameMissing,
                supportingText = if (state.usernameMissing) {
                    { Text(usernameError, color = DornaFigmaRed) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Next) })
            )

            // Password Field
            OutlinedSecureTextField(
                state = password,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { if (passwordMissing) error(passwordError) }
                    .testTag("login_password"),
                enabled = canEdit,
                label = { Text(stringResource(R.string.login_password)) },
                textObfuscationMode = if (passwordVisible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            painter = painterResource(if (passwordVisible) R.drawable.ic_eye_off else R.drawable.ic_eye),
                            contentDescription = "Mostrar u ocultar contraseña",
                            tint = dornaTextSecondary(),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = dornaTextPrimary(),
                    unfocusedTextColor = dornaTextPrimary(),
                    focusedContainerColor = dornaCardBg(),
                    unfocusedContainerColor = dornaCardBg(),
                    focusedBorderColor = DornaFigmaBlue,
                    unfocusedBorderColor = dornaCardBorder(),
                    errorBorderColor = DornaFigmaRed
                ),
                shape = RoundedCornerShape(11.dp),
                isError = passwordMissing,
                supportingText = if (passwordMissing) {
                    { Text(passwordError, color = DornaFigmaRed) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done
                ),
                onKeyboardAction = { submit() }
            )

            // Error display if failed
            state.failure?.let { failure ->
                val isDark = dornaIsDark()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) DornaFigmaRedBg else Color(0xFFFEE2E2))
                        .padding(12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Text(
                        text = stringResource(failure.messageRes()),
                        color = if (isDark) DornaFigmaRed else Color(0xFFB91C1C),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Primary Access Button
            Button(
                onClick = submit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("login_submit"),
                enabled = canEdit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DornaFigmaBlue,
                    contentColor = Color.White,
                    disabledContainerColor = DornaFigmaBlue.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(11.dp)
            ) {
                Text(
                    text = stringResource(if (state.isSubmitting) R.string.login_submitting else R.string.login_submit),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            // Forgot password link
            Text(
                text = "He olvidado mi contraseña",
                color = dornaAccentBlue(),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { /* UI demonstration link */ }
                    .padding(vertical = 8.dp)
            )
        }

        Spacer(Modifier.weight(1f))

        // Footer Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp, top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Desarrollado por",
                color = dornaTextMuted(),
                fontSize = 11.sp
            )
            Text(
                text = "InteligenciaMóvil",
                color = dornaTextPrimary(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Gestión empresarial · Acceso seguro",
                color = dornaTextMuted(),
                fontSize = 10.sp
            )
        }
    }
}
