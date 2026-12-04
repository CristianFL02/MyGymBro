package com.example.mygymbroapp

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mygymbroapp.auth.LoginScreen
import com.example.mygymbroapp.auth.LoginVM
import com.example.mygymbroapp.auth.RegistroScreen
import com.example.mygymbroapp.auth.RegistroVM
import com.example.mygymbroapp.auth.GoogleAuthDialogs
import com.example.mygymbroapp.navigation.MainNavigation
import org.jetbrains.compose.reload.DevelopmentEntryPoint

@Composable
@Preview
@DevelopmentEntryPoint
fun App(obtenerGoogleIdToken: (suspend () -> String?)? = null) {
    var mostrarRegistro by remember { mutableStateOf(false) }
    val loginVM = viewModel {
        LoginVM(repository = AppContainer.authRepository)
    }
    LaunchedEffect(loginVM.sesion) {
        if (loginVM.sesion != null) mostrarRegistro = false
    }

    MaterialTheme {
        GoogleAuthDialogs(loginVM)
        if (loginVM.sesion != null) {
            MainNavigation()
        } else if (mostrarRegistro) {
            val registroVM = viewModel { RegistroVM(AppContainer.authRepository) }
            RegistroScreen(
                registroVM = registroVM,
                onVolverLogin = { loginVM.cancelarGoogle(); mostrarRegistro = false },
                onRegistrarGoogle = obtenerGoogleIdToken?.let { obtener -> { loginVM.registrarConGoogle(obtener) } },
                googleLoading = loginVM.uiState.isLoading,
                googleError = loginVM.uiState.error,
            )
        } else {
            LoginScreen(
                modifier = Modifier,
                loginVM = loginVM,
                onCrearCuenta = { loginVM.cancelarGoogle(); mostrarRegistro = true },
                obtenerGoogleIdToken = obtenerGoogleIdToken,
            )
        }
    }
}
