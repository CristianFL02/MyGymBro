package com.example.mygymbroapp.perfil

import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.client.request.bearerAuth

class PerfilRepository(
    private val client: HttpClient,
    private val baseUrl: String
) {
    suspend fun obtenerPerfil(accessToken: String): PerfilUsuario {
        return client.get(urlString = "${baseUrl.trimEnd('/')}api/auth/me") {
            contentType(ContentType.Application.Json)
            setBody(accessToken)
        }.body<PerfilUsuario>()
    }
}