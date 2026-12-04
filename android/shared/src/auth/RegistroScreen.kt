package com.example.mygymbroapp.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun RegistroScreen(
    registroVM: RegistroVM,
    onVolverLogin: () -> Unit,
    modifier: Modifier = Modifier,
    onRegistrarGoogle: (() -> Unit)? = null,
    googleLoading: Boolean = false,
    googleError: String? = null,
) {
    RegistroContent(
        state = registroVM.uiState.copy(isLoading = registroVM.uiState.isLoading || googleLoading),
        onNombre = registroVM::setNombre,
        onEmail = registroVM::setEmail,
        onPassword = registroVM::setPassword,
        onRepetirPassword = registroVM::setRepetirPassword,
        onCliente = registroVM::setCliente,
        onEntrenador = registroVM::setEntrenador,
        onRegistrar = registroVM::registrar,
        onVolverLogin = onVolverLogin,
        modifier = modifier,
        onRegistrarGoogle = onRegistrarGoogle,
        googleError = googleError,
    )
}

@Composable
private fun RegistroContent(
    state: RegistroUiState,
    onNombre: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onRepetirPassword: (String) -> Unit,
    onCliente: (Boolean) -> Unit,
    onEntrenador: (Boolean) -> Unit,
    onRegistrar: () -> Unit,
    onVolverLogin: () -> Unit,
    modifier: Modifier = Modifier,
    onRegistrarGoogle: (() -> Unit)? = null,
    googleError: String? = null,
) {
    val accent = Color(0xFFB9F66B)
    var mostrarPassword by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().background(Color(0xFF101713))
            .safeContentPadding().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("MYGYMBRO", color = accent, fontWeight = FontWeight.Bold)
            Text(
                "Empieza tu camino.", color = Color.White,
                style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold,
            )
            Text("Crea tu cuenta con tu correo electrónico.", color = Color(0xFFB6C2B9))
            Surface(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.mensajeExito != null) {
                        Text("Revisa tu correo", style = MaterialTheme.typography.headlineSmall)
                        Text(state.mensajeExito)
                        Text("Abre el enlace recibido y pulsa Confirmar correo. Después vuelve a la app para iniciar sesión. Revisa también la carpeta de spam.")
                        Button(onClick = onVolverLogin, modifier = Modifier.fillMaxWidth()) {
                            Text("Volver a iniciar sesión")
                        }
                    } else {
                        Text("Crear cuenta", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = state.nombre, onValueChange = onNombre,
                            label = { Text("Nombre") }, singleLine = true,
                            enabled = !state.isLoading, modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.email, onValueChange = onEmail,
                            label = { Text("Correo electrónico") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            enabled = !state.isLoading, modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.password, onValueChange = onPassword,
                            label = { Text("Contraseña") }, singleLine = true,
                            supportingText = { Text("Mínimo 8 caracteres y máximo 72 bytes UTF-8.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = if (mostrarPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { mostrarPassword = !mostrarPassword }) {
                                    Text(if (mostrarPassword) "Ocultar" else "Mostrar")
                                }
                            },
                            enabled = !state.isLoading, modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.repetirPassword, onValueChange = onRepetirPassword,
                            label = { Text("Repetir contraseña") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = if (mostrarPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            enabled = !state.isLoading, modifier = Modifier.fillMaxWidth(),
                        )
                        Text("¿Cómo vas a usar MyGymBro?", fontWeight = FontWeight.Medium)
                        Text("Puedes seleccionar ambos perfiles.", style = MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = state.cliente, onCheckedChange = onCliente, enabled = !state.isLoading)
                            Text("Cliente")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = state.entrenador, onCheckedChange = onEntrenador, enabled = !state.isLoading)
                            Text("Entrenador")
                        }
                        state.error?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                        Button(
                            onClick = onRegistrar, enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF142008)),
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (state.isLoading) "Creando cuenta…" else "Crear cuenta")
                        }
                        if (onRegistrarGoogle != null) {
                            OutlinedButton(
                                onClick = onRegistrarGoogle, enabled = !state.isLoading,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) { Text("Registrarse con Google") }
                        }
                        googleError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        TextButton(
                            onClick = onVolverLogin, enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Ya tengo cuenta. Iniciar sesión")
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun RegistroScreenPreview() {
    MaterialTheme {
        RegistroContent(
            state = RegistroUiState(), onNombre = {}, onEmail = {}, onPassword = {},
            onRepetirPassword = {}, onCliente = {}, onEntrenador = {},
            onRegistrar = {}, onVolverLogin = {},
        )
    }
}
