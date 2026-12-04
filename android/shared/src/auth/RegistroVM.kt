package com.example.mygymbroapp.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class RegistroVM(private val repository: AuthRepository) : ViewModel() {
    var uiState by mutableStateOf(RegistroUiState())
        private set

    private fun editar(transform: (RegistroUiState) -> RegistroUiState) {
        if (!uiState.isLoading && uiState.mensajeExito == null) {
            uiState = transform(uiState).copy(error = null)
        }
    }

    fun setNombre(value: String) = editar { it.copy(nombre = value) }
    fun setEmail(value: String) = editar { it.copy(email = value) }
    fun setPassword(value: String) = editar { it.copy(password = value) }
    fun setRepetirPassword(value: String) = editar { it.copy(repetirPassword = value) }
    fun setCliente(value: Boolean) = editar { it.copy(cliente = value) }
    fun setEntrenador(value: Boolean) = editar { it.copy(entrenador = value) }

    fun registrar() {
        if (uiState.isLoading || uiState.mensajeExito != null) return
        val datos = uiState
        datos.errorValidacion()?.let {
            uiState = uiState.copy(error = it)
            return
        }
        uiState = uiState.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val respuesta = repository.registrar(
                    RegistroPeticion(
                        nombre = datos.nombre.trim(),
                        email = datos.email.trim(),
                        password = datos.password,
                        roles = buildList {
                            if (datos.cliente) add("CLIENTE")
                            if (datos.entrenador) add("ENTRENADOR")
                        },
                    )
                )
                uiState = uiState.copy(
                    password = "",
                    repetirPassword = "",
                    mensajeExito = respuesta.mensaje,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: ResponseException) {
                val detalle = try {
                    e.response.body<ErrorAuthRespuesta>()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                val mensaje = when (e.response.status.value) {
                    400 -> detalle?.campos?.values?.joinToString("\n")?.takeIf { it.isNotBlank() }
                        ?: detalle?.mensaje ?: "Revisa los datos del formulario."
                    409 -> "Este correo ya está registrado. Confirma el correo o inicia sesión."
                    in 500..599 -> "El servidor no ha podido completar el registro o enviar el correo. Inténtalo más tarde."
                    else -> detalle?.mensaje ?: "El servidor ha rechazado el registro (${e.response.status.value})."
                }
                uiState = uiState.copy(error = mensaje)
            } catch (e: Exception) {
                uiState = uiState.copy(
                    error = "No se ha podido completar el registro. Comprueba tu conexión y que el servidor esté disponible.",
                )
                print(e.message)
            } finally {
                uiState = uiState.copy(isLoading = false)
            }
        }
    }
}
