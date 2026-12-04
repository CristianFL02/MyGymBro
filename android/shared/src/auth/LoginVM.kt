package com.example.mygymbroapp.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ResponseException
import io.ktor.utils.io.CancellationException
import kotlinx.coroutines.launch

class LoginVM(private val repository: AuthRepository) : ViewModel() {
    var sesion by mutableStateOf<SesionRespuesta?>(null)
        private set
    var uiState by mutableStateOf(LoginUiState())
        private set
    // Solo en memoria durante el flujo; nunca se muestra ni se persiste el ID token.
    private var googleIdTokenPendiente: String? = null

    fun setEmail(email: String) {
        uiState = uiState.copy(email = email, error = null)
    }

    fun setPassword(password: String) {
        uiState = uiState.copy(password = password, error = null)
    }

    fun login() {
        if (uiState.isLoading) return
        val email = uiState.email.trim()
        val password = uiState.password

        if (email.isBlank() || password.isBlank()) {
            uiState = uiState.copy(
                error = "Introduce el correo y la contraseña correctamente."
            )
            return
        }
        uiState = uiState.copy(isLoading = true, error = null)

        viewModelScope.launch {
            try {
                sesion = repository.login(email, password)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ClientRequestException) {
                uiState = uiState.copy(
                    error = if (e.response.status.value == 401) {
                        "Correo o contraseña incorrecta"
                    } else {
                        "El servidor ha rechazado el inicio de sesión"
                    }
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    error = "No se ha podido iniciar sesión. Intentalo de nuevo."
                )
            } finally {
                uiState = uiState.copy(isLoading = false)
            }
        }
    }

    fun loginConGoogle(obtenerIdToken: suspend () -> String?) = accederConGoogle(obtenerIdToken, registro = false)

    fun registrarConGoogle(obtenerIdToken: suspend () -> String?) = accederConGoogle(obtenerIdToken, registro = true)

    private fun accederConGoogle(obtenerIdToken: suspend () -> String?, registro: Boolean) {
        if (uiState.isLoading || uiState.pasoGoogle != null) return
        googleIdTokenPendiente = null
        ejecutarGoogle(registro) {
            val token = obtenerIdToken() ?: return@ejecutarGoogle null
            googleIdTokenPendiente = token
            repository.loginConGoogle(token)
        }
    }

    fun ofrecerPerfilesGoogle() {
        if (!uiState.isLoading && uiState.pasoGoogle == PasoGoogle.OFRECER_REGISTRO) {
            uiState = uiState.copy(pasoGoogle = PasoGoogle.PERFILES, error = null)
        }
    }

    fun completarRegistroGoogle(roles: List<String>) {
        if (uiState.isLoading || uiState.pasoGoogle != PasoGoogle.PERFILES) return
        val token = googleIdTokenPendiente ?: return
        if (roles.isEmpty() || roles.any { it !in setOf("CLIENTE", "ENTRENADOR") }) {
            uiState = uiState.copy(error = "Selecciona cliente, entrenador o ambos.")
            return
        }
        ejecutarGoogle(registro = true) { repository.registrarConGoogle(token, roles) }
    }

    fun confirmarPasswordGoogle(password: String) {
        if (uiState.isLoading || uiState.pasoGoogle != PasoGoogle.CONFIRMAR_PASSWORD) return
        val token = googleIdTokenPendiente ?: return
        if (password.isBlank()) {
            uiState = uiState.copy(error = "Introduce tu contraseña actual.")
            return
        }
        ejecutarGoogle(registro = false) { repository.vincularGoogleConPassword(token, password) }
    }

    fun cancelarGoogle() {
        if (uiState.isLoading) return
        googleIdTokenPendiente = null
        uiState = uiState.copy(pasoGoogle = null, error = null)
    }

    private fun ejecutarGoogle(registro: Boolean, accion: suspend () -> SesionRespuesta?) {
        uiState = uiState.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val resultado = accion()
                if (resultado != null) {
                    sesion = resultado
                    googleIdTokenPendiente = null
                    uiState = uiState.copy(pasoGoogle = null, password = "")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GoogleLoginException) {
                uiState = uiState.copy(error = e.message)
            } catch (e: ResponseException) {
                val status = e.response.status.value
                if (status == 404 && googleIdTokenPendiente != null) {
                    uiState = uiState.copy(pasoGoogle = if (registro) PasoGoogle.PERFILES else PasoGoogle.OFRECER_REGISTRO)
                    return@launch
                }
                if (status == 428 && googleIdTokenPendiente != null) {
                    uiState = uiState.copy(pasoGoogle = PasoGoogle.CONFIRMAR_PASSWORD)
                    return@launch
                }
                val confirmandoPassword = uiState.pasoGoogle == PasoGoogle.CONFIRMAR_PASSWORD
                if (status in listOf(401, 403, 409) && !(status == 401 && confirmandoPassword)) {
                    googleIdTokenPendiente = null
                    uiState = uiState.copy(pasoGoogle = null)
                }
                uiState = uiState.copy(error = when (e.response.status.value) {
                    400 -> "Revisa el perfil seleccionado e inténtalo de nuevo."
                    401 -> if (confirmandoPassword) "Contraseña incorrecta o identificación de Google caducada. Revisa la contraseña; si persiste, cancela y vuelve a elegir tu cuenta."
                           else "La identificación de Google no es válida o ha caducado. Inténtalo de nuevo."
                    403 -> "Confirma el correo de tu cuenta antes de vincular Google."
                    409 -> "La cuenta ya tiene otra identidad de Google vinculada o el registro ha cambiado. Vuelve a iniciar sesión."
                    503 -> "El acceso con Google no está disponible en este momento. Inténtalo más tarde."
                    else -> "El servidor no ha podido completar el acceso con Google. Inténtalo más tarde."
                })
            } catch (_: Exception) {
                uiState = uiState.copy(error = "No se ha podido iniciar sesión con Google. Comprueba tu conexión y que el servidor esté disponible.")
            } finally {
                uiState = uiState.copy(isLoading = false)
            }
        }
    }
}
