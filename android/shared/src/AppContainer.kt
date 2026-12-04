package com.example.mygymbroapp

import com.example.mygymbroapp.auth.AuthRepository
import com.example.mygymbroapp.core.network.ApiConfig
import com.example.mygymbroapp.core.network.createHttpClient

/**
 * Dependencias compartidas durante la vida de la aplicación.
 * Los nuevos repositorios pueden reutilizar el mismo cliente y la misma URL.
 */
object AppContainer {
    private val httpClient = createHttpClient()

    val authRepository = AuthRepository(
        client = httpClient,
        //baseUrl = ApiConfig.BASE_URL,
        //baseUrl = ApiConfig.BASE_URL_ANDROID,
        baseUrl = ApiConfig.BASE_URL_LOCAL,
    )
}
