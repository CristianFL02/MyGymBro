package com.example.mygymbroapp.auth

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

class AuthRepository(
    private val client: HttpClient,
    private val baseUrl: String
) {

    suspend fun loginConGoogle(idToken: String): SesionRespuesta {
        return client.post("${baseUrl.trimEnd('/')}/api/auth/google/login") {
            contentType(ContentType.Application.Json)
            setBody(GoogleLoginPeticion(idToken))
        }.body<SesionRespuesta>()
    }

    suspend fun registrarConGoogle(idToken: String, roles: List<String>): SesionRespuesta {
        return client.post("${baseUrl.trimEnd('/')}/api/auth/google/register") {
            contentType(ContentType.Application.Json)
            setBody(GoogleRegistroPeticion(idToken, roles))
        }.body<SesionRespuesta>()
    }

    suspend fun vincularGoogleConPassword(idToken: String, password: String): SesionRespuesta {
        return client.post("${baseUrl.trimEnd('/')}/api/auth/google/link-password") {
            contentType(ContentType.Application.Json)
            setBody(GoogleVinculoPasswordPeticion(idToken, password))
        }.body<SesionRespuesta>()
    }

    suspend fun registrar(datos: RegistroPeticion): MensajeRespuesta {
        return client.post("${baseUrl.trimEnd('/')}/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(datos)
        }.body<MensajeRespuesta>()
    }


    suspend fun login(
        email: String,
        password: String,
    ): SesionRespuesta {
        return client.post("${baseUrl.trimEnd('/')}/api/auth/login") {
            contentType(ContentType.Application.Json)

            setBody(
                LoginPeticion(
                    email = email,
                    password = password
                )
            )
        }.body<SesionRespuesta>()

    }
}
