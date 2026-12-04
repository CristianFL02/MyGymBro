package com.example.mygymbroapp.auth

enum class PasoGoogle { OFRECER_REGISTRO, PERFILES, CONFIRMAR_PASSWORD }

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val pasoGoogle: PasoGoogle? = null,
)

