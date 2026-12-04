package dam.com.tfg.mygymbro.mygymbro_api.autenticacion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.Clock;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.mockito.ArgumentCaptor;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder encoder;
    @Autowired AuthService auth;
    @MockitoBean CorreoConfirmacion correo;
    @MockitoBean GoogleIdentityVerifier google;
    @MockitoBean Clock clock;

    @BeforeEach
    void limpiar() {
        when(clock.instant()).thenAnswer(invocation -> Instant.now());
        jdbc.update("DELETE FROM verificaciones_correo");
        jdbc.update("DELETE FROM sesiones");
        jdbc.update("DELETE FROM usuario_roles");
        jdbc.update("DELETE FROM usuarios");
    }

    @Test
    void registroConAmbosRolesSinExponerContrasena() throws Exception {
        registrar("ANA@example.com", "[\"CLIENTE\",\"ENTRENADOR\"]");
        String hash = jdbc.queryForObject("SELECT contrasena_hash FROM usuarios", String.class);
        assertThat(hash).isNotEqualTo("ClaveSegura123");
        assertThat(hash).startsWith("{bcrypt}");
        assertThat(encoder.matches("ClaveSegura123", hash)).isTrue();
        assertThat(jdbc.queryForObject("SELECT email FROM usuarios", String.class)).isEqualTo("ana@example.com");
        String token = login("ana@example.com", "ClaveSegura123");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", containsInAnyOrder("CLIENTE", "ENTRENADOR")))
                .andExpect(jsonPath("$.contrasenaHash").doesNotExist());
        String almacenado = jdbc.queryForObject("SELECT token_hash FROM sesiones", String.class);
        assertThat(almacenado).isNotEqualTo(token).isEqualTo(AuthService.hashToken(token));
    }

    @Test
    void registroAceptaCadaRolIndividual() throws Exception {
        registrar("cliente@example.com", "[\"CLIENTE\"]");
        registrar("entrenador@example.com", "[\"ENTRENADOR\"]");
    }

    @Test
    void correoDuplicadoSinDistinguirMayusculas() throws Exception {
        registrar("ana@example.com", "[\"CLIENTE\"]");
        mvc.perform(post("/api/auth/register").contentType("application/json")
                        .content(registroJson("ANA@example.com", "[\"CLIENTE\"]")))
                .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class)).isEqualTo(1);
    }

    @Test
    void datosInvalidosNoCreanUsuarios() throws Exception {
        for (String body : new String[] {
                registroJson("correo-invalido", "[\"CLIENTE\"]"),
                registroJson("ana@example.com", "[]"),
                registroJson("ana@example.com", "[\"ADMIN\"]"),
                registroJson("ana@example.com", "[\"NUTRICIONISTA\"]"),
                registroJson("ana@example.com", "[null]"),
                registroJson("ana@example.com", "[\"CLIENTE\"]").replace("ClaveSegura123", "corta"),
                registroJson("ana@example.com", "[\"CLIENTE\"]").replace("Ana", " ")
        }) {
            mvc.perform(post("/api/auth/register").contentType("application/json").content(body))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/auth/login").contentType("application/json").content("{mal"))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class)).isZero();
    }

    @Test
    void credencialesInvalidasDanElMismoError() throws Exception {
        registrar("ana@example.com", "[\"CLIENTE\"]");
        for (String email : new String[] {"ana@example.com", "nadie@example.com"}) {
            mvc.perform(post("/api/auth/login").contentType("application/json")
                            .content(json.writeValueAsString(new AuthDtos.Login(email, "incorrecta"))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensaje").value("Credenciales incorrectas"));
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isZero();
    }

    @Test
    void logoutRevocaLaSesionSinAfectarAOtrosUsuarios() throws Exception {
        registrar("ana@example.com", "[\"CLIENTE\"]");
        registrar("otro@example.com", "[\"CLIENTE\"]");
        String primera = login("ana@example.com", "ClaveSegura123");
        String segunda = login("otro@example.com", "ClaveSegura123");
        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + primera))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + primera))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + segunda))
                .andExpect(status().isOk());
    }

    @Test
    void sesionesExpiranExactamenteSieteDiasDespuesDelLogin() throws Exception {
        Instant inicio = Instant.parse("2026-12-02T10:00:00Z");
        Instant vencimiento = inicio.plus(java.time.Duration.ofDays(7));
        when(clock.instant()).thenReturn(inicio);
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/logout")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer inventado"))
                .andExpect(status().isUnauthorized());
        registrar("ana@example.com", "[\"CLIENTE\"]");
        String token = login("ana@example.com", "ClaveSegura123");
        assertThat(jdbc.queryForObject("SELECT expira_en FROM sesiones", Timestamp.class).toInstant()).isEqualTo(vencimiento);
        when(clock.instant()).thenReturn(vencimiento.minusSeconds(1));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        when(clock.instant()).thenReturn(vencimiento);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        when(clock.instant()).thenReturn(vencimiento.plusSeconds(1));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void limpiezaBorraCaducadasYSesionesAntiguasSinFechaPeroConservaLasVigentes() throws Exception {
        Instant ahora = Instant.parse("2026-12-02T10:00:00Z");
        when(clock.instant()).thenReturn(ahora);
        registrar("ana@example.com", "[\"CLIENTE\"]");
        registrar("otro@example.com", "[\"CLIENTE\"]");
        String caducada = login("ana@example.com", "ClaveSegura123");
        String vigente = login("otro@example.com", "ClaveSegura123");
        jdbc.update("UPDATE sesiones SET expira_en = ? WHERE token_hash = ?", Timestamp.from(ahora), AuthService.hashToken(caducada));
        Long usuarioId = jdbc.queryForObject("SELECT id FROM usuarios WHERE email='ana@example.com'", Long.class);
        jdbc.update("INSERT INTO sesiones(token_hash,usuario_id,expira_en) VALUES (?,?,NULL)", "c".repeat(64), usuarioId);
        String tokenAntiguo = "A".repeat(43);
        jdbc.update("INSERT INTO sesiones(token_hash,usuario_id,expira_en) VALUES (?,?,NULL)", AuthService.hashToken(tokenAntiguo), usuarioId);
        assertThat(auth.autenticar(tokenAntiguo)).isEmpty();
        assertThat(auth.eliminarSesionesCaducadas()).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isEqualTo(1);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + vigente)).andExpect(status().isOk());
        assertThat(auth.eliminarSesionesCaducadas()).isZero();
    }

    @Test
    void googleDevuelveVencimientoYNoRenuevaLaSesionAlUsarla() throws Exception {
        Instant inicio = Instant.parse("2026-12-02T10:00:00Z");
        Instant vencimiento = inicio.plus(java.time.Duration.ofDays(7));
        when(clock.instant()).thenReturn(inicio);
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-1", "ana@gmail.com", "Ana", true));
        String body = mvc.perform(post("/api/auth/google/register").contentType("application/json")
                        .content("{\"idToken\":\"valido\",\"roles\":[\"CLIENTE\"]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.expiresAt").value(vencimiento.toString()))
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).get("accessToken").asString();
        when(clock.instant()).thenReturn(inicio.plus(java.time.Duration.ofDays(6)));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT expira_en FROM sesiones", Timestamp.class).toInstant()).isEqualTo(vencimiento);
        when(clock.instant()).thenReturn(vencimiento);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
    }

    private void registrar(String email, String roles) throws Exception {
        mvc.perform(post("/api/auth/register").contentType("application/json").content(registroJson(email, roles)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").isString())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.contrasenaHash").doesNotExist());
        var captor = ArgumentCaptor.forClass(String.class);
        verify(correo).enviar(eq(email.toLowerCase(java.util.Locale.ROOT)), captor.capture());
        mvc.perform(post("/api/auth/confirm-email").contentType("application/json")
                        .content(json.writeValueAsString(new AuthDtos.Confirmacion(captor.getValue()))))
                .andExpect(status().isOk());
    }

    @Test
    void noPermiteEntrarAntesDeConfirmarYElEnlaceSoloSeUsaUnaVez() throws Exception {
        String token = registrarPendiente();
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(json.writeValueAsString(new AuthDtos.Login("ana@example.com", "ClaveSegura123"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/auth/verify-email").param("token", token))
                .andExpect(status().isOk()).andExpect(header().string("Referrer-Policy", "no-referrer"));
        assertThat(jdbc.queryForObject("SELECT email_verificado FROM usuarios", Boolean.class)).isFalse();
        mvc.perform(post("/api/auth/verify-email").contentType("application/x-www-form-urlencoded").param("token", token))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/confirm-email").contentType("application/json")
                        .content(json.writeValueAsString(new AuthDtos.Confirmacion(token))))
                .andExpect(status().isBadRequest());
        login("ana@example.com", "ClaveSegura123");
    }

    @Test
    void enlaceCaducadoYReenvioConEsperaInvalidanElAnterior() throws Exception {
        String anterior = registrarPendiente();
        mvc.perform(post("/api/auth/resend-verification").contentType("application/json")
                        .content("{\"email\":\"ana@example.com\"}"))
                .andExpect(status().isOk());
        verify(correo, times(1)).enviar(anyString(), anyString());
        when(clock.instant()).thenReturn(Instant.now().plusSeconds(25 * 60 * 60));
        mvc.perform(post("/api/auth/confirm-email").contentType("application/json")
                        .content(json.writeValueAsString(new AuthDtos.Confirmacion(anterior))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/resend-verification").contentType("application/json")
                        .content("{\"email\":\"ana@example.com\"}"))
                .andExpect(status().isOk());
        var captor = ArgumentCaptor.forClass(String.class);
        verify(correo, times(2)).enviar(eq("ana@example.com"), captor.capture());
        String nuevo = captor.getAllValues().getLast();
        assertThat(nuevo).isNotEqualTo(anterior);
        mvc.perform(post("/api/auth/confirm-email").contentType("application/json")
                        .content(json.writeValueAsString(new AuthDtos.Confirmacion(anterior))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/confirm-email").contentType("application/json")
                        .content(json.writeValueAsString(new AuthDtos.Confirmacion(nuevo))))
                .andExpect(status().isOk());
    }

    @Test
    void falloDeCorreoRevierteRegistroSinAnunciarExito() throws Exception {
        doThrow(new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "No se ha podido enviar el correo"))
                .when(correo).enviar(anyString(), anyString());
        mvc.perform(post("/api/auth/register").contentType("application/json")
                        .content(registroJson("ana@example.com", "[\"CLIENTE\"]")))
                .andExpect(status().isServiceUnavailable());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM verificaciones_correo", Integer.class)).isZero();
    }

    @Test
    void bcryptRechazaMasDe72BytesSinTruncarLaContrasena() throws Exception {
        mvc.perform(post("/api/auth/register").contentType("application/json")
                        .content(registroJson("ana@example.com", "[\"CLIENTE\"]").replace("ClaveSegura123", "ñ".repeat(37))))
                .andExpect(status().isBadRequest());
        registrar("ana@example.com", "[\"CLIENTE\"]");
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(json.writeValueAsString(new AuthDtos.Login("ana@example.com", "ñ".repeat(37)))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void actualizaHashAnteriorSinCambiarContrasena() throws Exception {
        registrar("ana@example.com", "[\"CLIENTE\"]");
        String antiguo = "{pbkdf2}" + org.springframework.security.crypto.password.Pbkdf2PasswordEncoder
                .defaultsForSpringSecurity_v5_8().encode("ClaveSegura123");
        jdbc.update("UPDATE usuarios SET contrasena_hash = ?", antiguo);
        login("ana@example.com", "ClaveSegura123");
        assertThat(jdbc.queryForObject("SELECT contrasena_hash FROM usuarios", String.class)).startsWith("{bcrypt}");
    }

    @Test
    void googleCreaCuentaYUsaSubSinCambiarRolesEnCadaAcceso() throws Exception {
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-1", "ana@gmail.com", "Ana", true));
        String body = mvc.perform(post("/api/auth/google/register").contentType("application/json")
                        .content("{\"idToken\":\"valido\",\"roles\":[\"CLIENTE\"]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuario.roles", containsInAnyOrder("CLIENTE")))
                .andReturn().getResponse().getContentAsString();
        assertThat(jdbc.queryForObject("SELECT contrasena_hash FROM usuarios", String.class)).isNull();
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-1", "otro@gmail.com", "Ana", true));
        String segundoBody = mvc.perform(post("/api/auth/google/register").contentType("application/json")
                        .content("{\"idToken\":\"valido\",\"roles\":[\"ENTRENADOR\"]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuario.roles", containsInAnyOrder("CLIENTE")))
                .andReturn().getResponse().getContentAsString();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class)).isEqualTo(1);
        String token = json.readTree(body).get("accessToken").asString();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
        String segundoToken = json.readTree(segundoBody).get("accessToken").asString();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + segundoToken)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isEqualTo(1);
    }

    @Test
    void googleNoUneCuentasSoloPorCorreoPeroPermiteVincularConSesion() throws Exception {
        registrar("ana@example.com", "[\"CLIENTE\"]");
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-1", "ana@example.com", "Ana", false));
        mvc.perform(post("/api/auth/google").contentType("application/json")
                        .content("{\"idToken\":\"valido\"}"))
                .andExpect(status().is(428));
        mvc.perform(post("/api/auth/google/link").contentType("application/json").content("{\"idToken\":\"valido\"}"))
                .andExpect(status().isUnauthorized());
        String sesion = login("ana@example.com", "ClaveSegura123");
        mvc.perform(post("/api/auth/google/link").header("Authorization", "Bearer " + sesion)
                        .contentType("application/json").content("{\"idToken\":\"valido\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/google").contentType("application/json").content("{\"idToken\":\"valido\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void loginGoogleSinCuentaNoRegistraNiCreaSesion() throws Exception {
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-1", "ana@gmail.com", "Ana", true));
        mvc.perform(post("/api/auth/google/login").contentType("application/json")
                        .content("{\"idToken\":\"valido\"}"))
                .andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isZero();
    }

    @Test
    void googleVinculaCorreoAutoritativoSinCambiarDatosNiPassword() throws Exception {
        registrar("ana@gmail.com", "[\"ENTRENADOR\"]");
        Long id = jdbc.queryForObject("SELECT id FROM usuarios", Long.class);
        String hash = jdbc.queryForObject("SELECT contrasena_hash FROM usuarios", String.class);
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-1", "ANA@gmail.com", "Nombre distinto", true));
        mvc.perform(post("/api/auth/google/login").contentType("application/json").content("{\"idToken\":\"valido\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuario.id").value(id))
                .andExpect(jsonPath("$.usuario.nombre").value("Ana"))
                .andExpect(jsonPath("$.usuario.roles", containsInAnyOrder("ENTRENADOR")));
        mvc.perform(post("/api/auth/google/register").contentType("application/json")
                        .content("{\"idToken\":\"valido\",\"roles\":[\"CLIENTE\"]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuario.id").value(id))
                .andExpect(jsonPath("$.usuario.roles", containsInAnyOrder("ENTRENADOR")));
        assertThat(jdbc.queryForObject("SELECT google_sub FROM usuarios", String.class)).isEqualTo("google-1");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT contrasena_hash FROM usuarios", String.class)).isEqualTo(hash);
        login("ana@gmail.com", "ClaveSegura123");
    }

    @Test
    void correoExternoExigePasswordYNoVinculaSiEsIncorrecta() throws Exception {
        registrar("ana@example.com", "[\"CLIENTE\"]");
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-1", "ana@example.com", "Ana", false));
        for (String ruta : new String[]{"/api/auth/google/login", "/api/auth/google/register"}) {
            mvc.perform(post(ruta).contentType("application/json")
                            .content(ruta.endsWith("/register") ? "{\"idToken\":\"valido\",\"roles\":[\"ENTRENADOR\"]}" : "{\"idToken\":\"valido\"}"))
                    .andExpect(status().is(428));
        }
        mvc.perform(post("/api/auth/google/link-password").contentType("application/json")
                        .content("{\"idToken\":\"valido\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT google_sub FROM usuarios", String.class)).isNull();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isZero();
        mvc.perform(post("/api/auth/google/link-password").contentType("application/json")
                        .content("{\"idToken\":\"valido\",\"password\":\"ClaveSegura123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuario.roles", containsInAnyOrder("CLIENTE")));
        mvc.perform(post("/api/auth/google/login").contentType("application/json").content("{\"idToken\":\"valido\"}"))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class)).isEqualTo(1);
    }

    @Test
    void googleNoVinculaCuentaLocalPendienteDeConfirmar() throws Exception {
        registrarPendiente();
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-1", "ana@example.com", "Ana", true));
        mvc.perform(post("/api/auth/google/login").contentType("application/json").content("{\"idToken\":\"valido\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/google/link-password").contentType("application/json")
                        .content("{\"idToken\":\"valido\",\"password\":\"ClaveSegura123\"}"))
                .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("SELECT google_sub FROM usuarios", String.class)).isNull();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isZero();
    }

    @Test
    void nuncaSustituyeOtraIdentidadGoogleNiConPasswordNiConSesion() throws Exception {
        registrar("ana@gmail.com", "[\"CLIENTE\"]");
        jdbc.update("UPDATE usuarios SET google_sub = 'google-original'");
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-nueva", "ana@gmail.com", "Ana", true));
        for (String ruta : new String[]{"/api/auth/google/login", "/api/auth/google/register"}) {
            mvc.perform(post(ruta).contentType("application/json")
                            .content(ruta.endsWith("/register") ? "{\"idToken\":\"valido\",\"roles\":[\"ENTRENADOR\"]}" : "{\"idToken\":\"valido\"}"))
                    .andExpect(status().isConflict());
        }
        mvc.perform(post("/api/auth/google/link-password").contentType("application/json")
                        .content("{\"idToken\":\"valido\",\"password\":\"ClaveSegura123\"}"))
                .andExpect(status().isConflict());
        String sesion = login("ana@gmail.com", "ClaveSegura123");
        mvc.perform(post("/api/auth/google/link").header("Authorization", "Bearer " + sesion)
                        .contentType("application/json").content("{\"idToken\":\"valido\"}"))
                .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT google_sub FROM usuarios", String.class)).isEqualTo("google-original");
    }

    @Test
    void registroGoogleExigePerfilesValidosYNoAdmiteAdministrador() throws Exception {
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-1", "ana@gmail.com", "Ana", true));
        for (String roles : new String[]{"[]", "[\"ADMIN\"]", "[null]"}) {
            mvc.perform(post("/api/auth/google/register").contentType("application/json")
                            .content("{\"idToken\":\"valido\",\"roles\":" + roles + "}"))
                    .andExpect(status().isBadRequest());
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class)).isZero();
    }

    @Test
    void cadaLoginSustituyeLaSesionAnteriorYNoAcumulaFilas() throws Exception {
        registrar("ana@example.com", "[\"CLIENTE\"]");
        String anterior = login("ana@example.com", "ClaveSegura123");
        for (int intento = 0; intento < 4; intento++) {
            String actual = login("ana@example.com", "ClaveSegura123");
            assertThat(actual).isNotEqualTo(anterior);
            mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + anterior))
                    .andExpect(status().isUnauthorized());
            mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + actual))
                    .andExpect(status().isOk());
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isEqualTo(1);
            anterior = actual;
        }
        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + anterior))
                .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isZero();
    }

    @Test
    void loginFallidoNoRevocaLaSesionValida() throws Exception {
        registrar("ana@example.com", "[\"CLIENTE\"]");
        String token = login("ana@example.com", "ClaveSegura123");
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(json.writeValueAsString(new AuthDtos.Login("ana@example.com", "incorrecta"))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isEqualTo(1);
    }

    @Test
    void loginGoogleRevocaLaSesionDePasswordYViceversa() throws Exception {
        registrar("ana@gmail.com", "[\"CLIENTE\"]");
        String passwordToken = login("ana@gmail.com", "ClaveSegura123");
        when(google.verificar("valido")).thenReturn(new GoogleIdentityVerifier.Identidad("google-1", "ana@gmail.com", "Ana", true));
        String body = mvc.perform(post("/api/auth/google/login").contentType("application/json")
                        .content("{\"idToken\":\"valido\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String googleToken = json.readTree(body).get("accessToken").asString();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + passwordToken)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + googleToken)).andExpect(status().isOk());
        String nuevoPasswordToken = login("ana@gmail.com", "ClaveSegura123");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + googleToken)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + nuevoPasswordToken)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isEqualTo(1);
    }

    @Test
    void dosLoginsSimultaneosDejanUnaSolaSesionValida() throws Exception {
        registrar("ana@example.com", "[\"CLIENTE\"]");
        var inicio = new java.util.concurrent.CountDownLatch(1);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<String> entrar = () -> {
                if (!inicio.await(10, java.util.concurrent.TimeUnit.SECONDS)) throw new IllegalStateException("No se inició el login");
                return auth.iniciarSesion(new AuthDtos.Login("ana@example.com", "ClaveSegura123")).accessToken();
            };
            var primera = executor.submit(entrar);
            var segunda = executor.submit(entrar);
            inicio.countDown();
            String token1 = primera.get(15, java.util.concurrent.TimeUnit.SECONDS);
            String token2 = segunda.get(15, java.util.concurrent.TimeUnit.SECONDS);
            assertThat(token1).isNotEqualTo(token2);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesiones", Integer.class)).isEqualTo(1);
            assertThat(auth.autenticar(token1).isPresent() ^ auth.autenticar(token2).isPresent()).isTrue();
        }
    }

    private String registrarPendiente() throws Exception {
        mvc.perform(post("/api/auth/register").contentType("application/json")
                        .content(registroJson("ana@example.com", "[\"CLIENTE\"]")))
                .andExpect(status().isCreated());
        var captor = ArgumentCaptor.forClass(String.class);
        verify(correo).enviar(eq("ana@example.com"), captor.capture());
        assertThat(jdbc.queryForObject("SELECT token_hash FROM verificaciones_correo", String.class))
                .isEqualTo(AuthService.hashToken(captor.getValue())).isNotEqualTo(captor.getValue());
        return captor.getValue();
    }

    private String login(String email, String contrasena) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(json.writeValueAsString(new AuthDtos.Login(email, contrasena))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.usuario.contrasenaHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("accessToken").asString();
    }

    private String registroJson(String email, String roles) {
        return "{\"nombre\":\"Ana\",\"email\":\"" + email
                + "\",\"password\":\"ClaveSegura123\",\"roles\":" + roles + "}";
    }
}
