package com.example.mygymbroapp.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation

@Composable
fun GoogleAuthDialogs(loginVM: LoginVM) {
    val state = loginVM.uiState
    val paso = state.pasoGoogle ?: return
    var cliente by remember(paso) { mutableStateOf(true) }
    var entrenador by remember(paso) { mutableStateOf(false) }
    var password by remember(paso) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = loginVM::cancelarGoogle,
        title = { Text(when (paso) {
            PasoGoogle.OFRECER_REGISTRO -> "Todavía no tienes cuenta"
            PasoGoogle.PERFILES -> "Tu perfil en MyGymBro"
            PasoGoogle.CONFIRMAR_PASSWORD -> "Vincular tu cuenta con Google"
        }) },
        text = {
            Column {
                when (paso) {
                    PasoGoogle.OFRECER_REGISTRO -> Text("¿Quieres crear una cuenta con la cuenta de Google que has elegido?")
                    PasoGoogle.PERFILES -> {
                        Text("Elige cómo vas a usar MyGymBro. Puedes seleccionar ambos perfiles.")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = cliente, onCheckedChange = { cliente = it }, enabled = !state.isLoading)
                            Text("Cliente")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = entrenador, onCheckedChange = { entrenador = it }, enabled = !state.isLoading)
                            Text("Entrenador")
                        }
                    }
                    PasoGoogle.CONFIRMAR_PASSWORD -> {
                        Text("Ya tienes una cuenta con este correo. Confirma tu contraseña de MyGymBro para vincular Google y entrar.")
                        OutlinedTextField(
                            value = password, onValueChange = { password = it },
                            label = { Text("Contraseña actual de MyGymBro") },
                            singleLine = true, enabled = !state.isLoading,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (state.isLoading) Text("Procesando…")
            }
        },
        confirmButton = {
            TextButton(
                enabled = !state.isLoading && when (paso) {
                    PasoGoogle.PERFILES -> cliente || entrenador
                    PasoGoogle.CONFIRMAR_PASSWORD -> password.isNotBlank()
                    PasoGoogle.OFRECER_REGISTRO -> true
                },
                onClick = {
                    when (paso) {
                        PasoGoogle.OFRECER_REGISTRO -> loginVM.ofrecerPerfilesGoogle()
                        PasoGoogle.PERFILES -> loginVM.completarRegistroGoogle(buildList {
                            if (cliente) add("CLIENTE")
                            if (entrenador) add("ENTRENADOR")
                        })
                        PasoGoogle.CONFIRMAR_PASSWORD -> {
                            loginVM.confirmarPasswordGoogle(password)
                            password = ""
                        }
                    }
                },
            ) { Text(when (paso) {
                PasoGoogle.OFRECER_REGISTRO -> "Crear cuenta"
                PasoGoogle.PERFILES -> "Completar registro"
                PasoGoogle.CONFIRMAR_PASSWORD -> "Vincular e iniciar sesión"
            }) }
        },
        dismissButton = {
            TextButton(onClick = loginVM::cancelarGoogle, enabled = !state.isLoading) { Text("Cancelar") }
        },
    )
}
