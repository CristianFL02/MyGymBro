package com.example.mygymbroapp.auth

data class RegistroUiState(
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val repetirPassword: String = "",
    val cliente: Boolean = true,
    val entrenador: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val mensajeExito: String? = null,
) {
    internal fun errorValidacion(): String? = when {
        nombre.trim().isEmpty() -> "Introduce tu nombre."
        nombre.trim().length > 100 -> "El nombre no puede superar los 100 caracteres."
        email.trim().length > 254 ||
            !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim()) ->
            "Introduce un correo electrónico válido."
        password.length < 8 -> "La contraseña debe tener al menos 8 caracteres."
        password.encodeToByteArray().size > 72 -> "La contraseña no puede superar los 72 bytes UTF-8."
        password != repetirPassword -> "Las contraseñas no coinciden."
        !cliente && !entrenador -> "Selecciona al menos un perfil."
        else -> null
    }
}
