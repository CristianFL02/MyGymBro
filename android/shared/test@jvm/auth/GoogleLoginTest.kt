package com.example.mygymbroapp.auth

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class GoogleLoginTest {
    private val respuesta = """{"accessToken":"sesion-mygymbro","tokenType":"Bearer","expiresAt":null,"usuario":{"id":1,"nombre":"Ana","email":"ana@example.com","roles":["CLIENTE","ENTRENADOR"]}}"""

    private fun conMain(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            block()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun cliente(engine: MockEngine) = HttpClient(engine) {
        expectSuccess = true
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }

    private fun motor(handler: MockRequestHandler) = MockEngine(MockEngineConfig().apply {
        dispatcher = Dispatchers.Main
        addHandler(handler)
    })

    @Test
    fun loginEnviaSoloTokenYRecogeSesionSinPedirPerfiles() = conMain {
        var peticiones = 0
        cliente(motor { request ->
            peticiones++
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("https://api.example.com/api/auth/google/login", request.url.toString())
            val body = request.body as TextContent
            assertEquals(ContentType.Application.Json, body.contentType)
            val datos = Json.parseToJsonElement(body.text).jsonObject
            assertEquals("token-google-de-prueba", datos.getValue("idToken").jsonPrimitive.content)
            assertFalse(datos.containsKey("roles"))
            assertFalse(datos.containsKey("password"))
            respond(respuesta, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }).use { client ->
            val vm = LoginVM(AuthRepository(client, "https://api.example.com/"))
            vm.loginConGoogle { "token-google-de-prueba" }
            assertTrue(vm.uiState.isLoading)
            // Un segundo toque no debe abrir otro selector ni duplicar la petición.
            vm.loginConGoogle { error("No debe solicitar otro token") }
            advanceUntilIdle()
            assertEquals(1, peticiones)
            assertEquals("sesion-mygymbro", vm.sesion?.accessToken)
            assertNull(vm.sesion?.expiresAt)
            assertNull(vm.uiState.error)
            assertNull(vm.uiState.pasoGoogle)
            assertFalse(vm.uiState.isLoading)
        }
    }

    @Test
    fun cancelarGoogleNoLlamaAlBackendYPermiteReintentar() = conMain {
        var peticiones = 0
        cliente(motor {
            peticiones++
            respond(respuesta, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }).use { client ->
            val vm = LoginVM(AuthRepository(client, "https://api.example.com"))
            vm.loginConGoogle { null }
            advanceUntilIdle()
            assertEquals(0, peticiones)
            assertNull(vm.sesion)
            assertNull(vm.uiState.error)
            assertFalse(vm.uiState.isLoading)
            vm.loginConGoogle { "token-google-de-prueba" }
            advanceUntilIdle()
            assertEquals(1, peticiones)
            assertNotNull(vm.sesion)
        }
    }

    @Test
    fun informaConflictoTokenInvalidoYServicioNoDisponible() = conMain {
        for ((status, mensaje) in listOf(
            HttpStatusCode.Conflict to "otra identidad",
            HttpStatusCode.Unauthorized to "no es válida",
            HttpStatusCode.ServiceUnavailable to "no está disponible",
        )) {
            cliente(motor {
                respond("{}", status, headersOf(HttpHeaders.ContentType, "application/json"))
            }).use { client ->
                val vm = LoginVM(AuthRepository(client, "https://api.example.com"))
                vm.loginConGoogle { "token-google-de-prueba" }
                advanceUntilIdle()
                assertNull(vm.sesion)
                assertContains(assertNotNull(vm.uiState.error), mensaje)
                assertFalse(vm.uiState.isLoading)
            }
        }
    }

    @Test
    fun errorDelSelectorNoLlamaAlBackend() = conMain {
        cliente(motor { error("No debe llamar al backend") }).use { client ->
            val vm = LoginVM(AuthRepository(client, "https://api.example.com"))
            vm.loginConGoogle { throw GoogleLoginException("No hay cuentas disponibles") }
            advanceUntilIdle()
            assertEquals("No hay cuentas disponibles", vm.uiState.error)
            assertFalse(vm.uiState.isLoading)
            assertNull(vm.sesion)
        }
    }

    @Test
    fun registroConCuentaExistenteEntraSinSolicitarPerfiles() = conMain {
        cliente(motor { request ->
            assertEquals("/api/auth/google/login", request.url.encodedPath)
            respond(respuesta, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }).use { client ->
            val vm = LoginVM(AuthRepository(client, "https://api.example.com"))
            vm.registrarConGoogle { "token" }
            advanceUntilIdle()
            assertNotNull(vm.sesion)
            assertNull(vm.uiState.pasoGoogle)
        }
    }

    @Test
    fun registroNuevoSoloPidePerfilesTrasComprobarCuentaYReutilizaToken() = conMain {
        var selectores = 0
        val rutas = mutableListOf<String>()
        cliente(motor { request ->
            rutas.add(request.url.encodedPath)
            val datos = Json.parseToJsonElement((request.body as TextContent).text).jsonObject
            assertEquals("mismo-token", datos.getValue("idToken").jsonPrimitive.content)
            if (request.url.encodedPath.endsWith("/login")) {
                respond("{}", HttpStatusCode.NotFound, headersOf(HttpHeaders.ContentType, "application/json"))
            } else {
                assertEquals("/api/auth/google/register", request.url.encodedPath)
                assertEquals(listOf("CLIENTE", "ENTRENADOR"), datos.getValue("roles").jsonArray.map { it.jsonPrimitive.content })
                respond(respuesta, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }).use { client ->
            val vm = LoginVM(AuthRepository(client, "https://api.example.com"))
            vm.registrarConGoogle { selectores++; "mismo-token" }
            advanceUntilIdle()
            assertNull(vm.sesion)
            assertEquals(PasoGoogle.PERFILES, vm.uiState.pasoGoogle)
            assertEquals(1, rutas.size)
            vm.completarRegistroGoogle(emptyList())
            advanceUntilIdle()
            assertEquals(1, rutas.size)
            vm.completarRegistroGoogle(listOf("CLIENTE", "ENTRENADOR"))
            advanceUntilIdle()
            assertNotNull(vm.sesion)
            assertNull(vm.uiState.pasoGoogle)
            assertEquals(1, selectores)
            assertEquals(listOf("/api/auth/google/login", "/api/auth/google/register"), rutas)
        }
    }

    @Test
    fun loginSinCuentaOfreceRegistroYCancelarNoCreaCuenta() = conMain {
        var peticiones = 0
        cliente(motor { request ->
            peticiones++
            assertEquals("/api/auth/google/login", request.url.encodedPath)
            respond("{}", HttpStatusCode.NotFound, headersOf(HttpHeaders.ContentType, "application/json"))
        }).use { client ->
            val vm = LoginVM(AuthRepository(client, "https://api.example.com"))
            vm.loginConGoogle { "token" }
            advanceUntilIdle()
            assertEquals(PasoGoogle.OFRECER_REGISTRO, vm.uiState.pasoGoogle)
            assertNull(vm.uiState.error)
            vm.ofrecerPerfilesGoogle()
            assertEquals(PasoGoogle.PERFILES, vm.uiState.pasoGoogle)
            vm.cancelarGoogle()
            vm.completarRegistroGoogle(listOf("CLIENTE"))
            advanceUntilIdle()
            assertNull(vm.uiState.pasoGoogle)
            assertNull(vm.sesion)
            assertEquals(1, peticiones)
        }
    }

    @Test
    fun vinculacionExternaPidePasswordYPermiteReintentarSinReabrirGoogle() = conMain {
        var selectores = 0
        var intentos = 0
        cliente(motor { request ->
            val datos = Json.parseToJsonElement((request.body as TextContent).text).jsonObject
            assertEquals("token", datos.getValue("idToken").jsonPrimitive.content)
            when (request.url.encodedPath) {
                "/api/auth/google/login" -> respond("{}", HttpStatusCode.PreconditionRequired, headersOf(HttpHeaders.ContentType, "application/json"))
                else -> {
                    assertEquals("/api/auth/google/link-password", request.url.encodedPath)
                    intentos++
                    assertEquals(if (intentos == 1) "incorrecta" else "correcta", datos.getValue("password").jsonPrimitive.content)
                    respond(if (intentos == 1) "{}" else respuesta,
                        if (intentos == 1) HttpStatusCode.Unauthorized else HttpStatusCode.OK,
                        headersOf(HttpHeaders.ContentType, "application/json"))
                }
            }
        }).use { client ->
            val vm = LoginVM(AuthRepository(client, "https://api.example.com"))
            vm.loginConGoogle { selectores++; "token" }
            advanceUntilIdle()
            assertEquals(PasoGoogle.CONFIRMAR_PASSWORD, vm.uiState.pasoGoogle)
            vm.confirmarPasswordGoogle("incorrecta")
            advanceUntilIdle()
            assertNull(vm.sesion)
            assertNotNull(vm.uiState.error)
            assertEquals(PasoGoogle.CONFIRMAR_PASSWORD, vm.uiState.pasoGoogle)
            vm.confirmarPasswordGoogle("correcta")
            advanceUntilIdle()
            assertNotNull(vm.sesion)
            assertNull(vm.uiState.pasoGoogle)
            assertNull(vm.uiState.error)
            assertEquals(1, selectores)
        }
    }

    @Test
    fun tokenCaducadoEnRegistroCierraElDialogoYExigeElegirGoogleDeNuevo() = conMain {
        cliente(motor { request ->
            respond("{}", if (request.url.encodedPath.endsWith("/login")) HttpStatusCode.NotFound else HttpStatusCode.Unauthorized,
                headersOf(HttpHeaders.ContentType, "application/json"))
        }).use { client ->
            val vm = LoginVM(AuthRepository(client, "https://api.example.com"))
            vm.registrarConGoogle { "token-caducado" }
            advanceUntilIdle()
            vm.completarRegistroGoogle(listOf("CLIENTE"))
            advanceUntilIdle()
            assertNull(vm.uiState.pasoGoogle)
            assertNotNull(vm.uiState.error)
            assertNull(vm.sesion)
            vm.registrarConGoogle { "token-nuevo" }
            advanceUntilIdle()
            assertEquals(PasoGoogle.PERFILES, vm.uiState.pasoGoogle)
        }
    }
}
