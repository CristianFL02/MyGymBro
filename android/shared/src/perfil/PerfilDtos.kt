package com.example.mygymbroapp.perfil

//Para petición /api/auth/me
data class PerfilUsuario(
    val nombre: String,
    val email: String,
    val roles: Set<String>
)

