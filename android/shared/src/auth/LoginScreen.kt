package com.example.mygymbroapp.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    loginVM: LoginVM,
    onCrearCuenta: () -> Unit = {},
    obtenerGoogleIdToken: (suspend () -> String?)? = null,
) {
    val uiState = loginVM.uiState
    val email = uiState.email
    val password = uiState.password

    //var email by remember { mutableStateOf("") }
    //var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    val emailInvalid = submitted && (
            email.trim().isEmpty() ||
                    !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim())
            )
    val passwordInvalid = submitted && password.isBlank()
    val accent = Color(0xFFB9F66B)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF101713))
            .safeContentPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "MYGYMBRO",
                color = accent,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Tu progreso\nempieza aquí.",
                color = Color.White,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Entrena con un plan. Avanza a tu ritmo.",
                color = Color(0xFFB6C2B9),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(20.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = "Iniciar sesión",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { loginVM.setEmail(it); submitted = false },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Correo electrónico") },
                        placeholder = { Text("tu@correo.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        isError = emailInvalid,
                        supportingText = if (emailInvalid) {
                            { Text("Introduce un correo electrónico válido.") }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { loginVM.setPassword(it); submitted = false },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Contraseña") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else PasswordVisualTransformation(),
                        trailingIcon = {
                            TextButton(onClick = { passwordVisible = !passwordVisible }) {
                                Text(if (passwordVisible) "Ocultar" else "Mostrar")
                            }
                        },
                        isError = passwordInvalid,
                        supportingText = if (passwordInvalid) {
                            { Text("Introduce tu contraseña.") }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                    )
                    Button(
                        onClick = {
                            submitted = true
                            if (!emailInvalid && !passwordInvalid) {
                                loginVM.login()
                            }
                        },
                        enabled = !uiState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF142008),
                        ),
                    ) {
                        Text(
                            text = if (uiState.isLoading) "Entrando…" else "Entrar",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (obtenerGoogleIdToken != null) {
                        OutlinedButton(
                            onClick = { submitted = false; loginVM.loginConGoogle(obtenerGoogleIdToken) },
                            enabled = !uiState.isLoading,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) { Text("Iniciar sesión con Google") }
                    }
                    uiState.error?.let { mensaje ->
                        Text(
                            text = mensaje,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (loginVM.sesion != null) {
                        Text("Sesión iniciada correctamente.")
                    }
                    TextButton(
                        onClick = onCrearCuenta,
                        enabled = !uiState.isLoading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("¿No tienes cuenta? Crear cuenta")
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun LoginScreenPreview() {
    LoginScreen(
        modifier = Modifier,
        loginVM = TODO(),
    )
}
