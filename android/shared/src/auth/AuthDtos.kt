package com.example.mygymbroapp.auth

import kotlinx.serialization.Serializable

@Serializable
data class SesionRespuesta(
    val accessToken: String,
    val tokenType: String,
    val expiresAt: String?,
    val usuario: UsuarioRespuesta,
)

@Serializable
data class UsuarioRespuesta( //register
    val id: Long,
    val nombre: String,
    val email: String,
    val roles: List<String>,
)

@Serializable
data class LoginPeticion(
    val email: String,
    val password: String,
)

@Serializable
data class GoogleLoginPeticion(
    val idToken: String,
) {
    override fun toString(): String = "GoogleLoginPeticion[idToken=PROTEGIDO]"
}

@Serializable
data class GoogleRegistroPeticion(val idToken: String, val roles: List<String>) {
    override fun toString(): String = "GoogleRegistroPeticion[idToken=PROTEGIDO]"
}

@Serializable
data class GoogleVinculoPasswordPeticion(val idToken: String, val password: String) {
    override fun toString(): String = "GoogleVinculoPasswordPeticion[credenciales=PROTEGIDAS]"
}

class GoogleLoginException(message: String) : Exception(message)

@Serializable
data class RegistroPeticion(
    val nombre: String,
    val email: String,
    val password: String,
    val roles: List<String>,
)

@Serializable
data class MensajeRespuesta(val mensaje: String)

@Serializable
internal data class ErrorAuthRespuesta(
    val mensaje: String = "No se ha podido completar la solicitud.",
    val campos: Map<String, String> = emptyMap(),
)
