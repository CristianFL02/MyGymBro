package com.example.mygymbroapp.perfil

data class ProfileUiState(
    val isLoading: Boolean = false,
    val perfil: PerfilUsuario? = null,
    val errorMessage: String? = null
)