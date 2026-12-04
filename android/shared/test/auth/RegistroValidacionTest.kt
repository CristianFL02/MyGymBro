package com.example.mygymbroapp.auth

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RegistroValidacionTest {
    private val valido = RegistroUiState(
        nombre = "Persona de prueba", email = "prueba@example.com",
        password = "abcdefgh", repetirPassword = "abcdefgh",
    )

    @Test
    fun aceptaDatosValidosYAmbosRoles() {
        assertNull(valido.errorValidacion())
        assertNull(valido.copy(entrenador = true).errorValidacion())
    }

    @Test
    fun rechazaCamposInvalidosAntesDeEnviar() {
        assertNotNull(valido.copy(nombre = " ").errorValidacion())
        assertNotNull(valido.copy(email = "correo").errorValidacion())
        assertNotNull(valido.copy(password = "1234", repetirPassword = "1234").errorValidacion())
        assertNotNull(valido.copy(repetirPassword = "diferente").errorValidacion())
        assertNotNull(valido.copy(cliente = false).errorValidacion())
    }

    @Test
    fun compruebaBytesUtf8EnLugarDeSoloCaracteres() {
        val limite = "é".repeat(36)
        assertNull(valido.copy(password = limite, repetirPassword = limite).errorValidacion())
        val excesiva = "é".repeat(37)
        assertNotNull(valido.copy(password = excesiva, repetirPassword = excesiva).errorValidacion())
    }
}
