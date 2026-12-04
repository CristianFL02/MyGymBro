package com.example.mygymbroapp.core.network

/**
 * Dirección de desarrollo para el navegador o la app de escritorio
 * en el mismo ordenador que el backend.
 *
 * Para el emulador Android utiliza http://10.0.2.2:8080.
 * Para un móvil físico utiliza la IP local del ordenador.
 */
object ApiConfig {
    const val BASE_URL = "http://localhost:8080"
    const val BASE_URL_ANDROID = "http://10.0.2.2:8080"
    const val BASE_URL_LOCAL = "http://192.168.18.2:8080"
}
