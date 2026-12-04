package com.example.mygymbroapp.perfil

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mygymbroapp.auth.LoginUiState
import com.example.mygymbroapp.auth.SesionRespuesta
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class PerfilVM(private val perfilRepository: PerfilRepository) : ViewModel() {

    var uiState by mutableStateOf(ProfileUiState())
        private set

    fun getPerfil(accessToken: String) {
        viewModelScope.launch {
            uiState = uiState.copy(
                isLoading = true,
                errorMessage = null
            )
            try {
                val perfil = perfilRepository.obtenerPerfil(accessToken)
                uiState = uiState.copy(
                    isLoading = false,
                    perfil = perfil
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = "No se ha podido cargar el perfil"
                )
            }
        }
    }
}