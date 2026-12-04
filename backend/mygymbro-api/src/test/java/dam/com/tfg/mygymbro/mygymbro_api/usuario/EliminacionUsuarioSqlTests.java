package dam.com.tfg.mygymbro.mygymbro_api.usuario;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.sql.Connection;
import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.*;

/** Solo contra la instancia temporal local, nunca contra DB_URL ni la base del usuario. */
@EnabledIfSystemProperty(named = "mygymbro.test.sql-delete", matches = "true")
class EliminacionUsuarioSqlTests {
    private static final String SERVIDOR = "jdbc:mysql://127.0.0.1:33318/";
    private static final String BASE = "mygymbro_delete_test";
    private Connection connection;
    private JdbcTemplate jdbc;

    @BeforeAll static void migrarBaseAislada() throws Exception {
        try (var conn = DriverManager.getConnection(SERVIDOR, "root", ""); var st = conn.createStatement()) {
            st.execute("CREATE DATABASE IF NOT EXISTS " + BASE);
        }
        Flyway.configure().dataSource(SERVIDOR + BASE, "root", "")
                .locations("classpath:db/migration", "classpath:db/vendor/mariadb").load().migrate();
    }

    @BeforeEach void preparar() throws Exception {
        connection = DriverManager.getConnection(SERVIDOR + BASE, "root", "");
        connection.setAutoCommit(false);
        jdbc = new JdbcTemplate(new SingleConnectionDataSource(connection, true));
        jdbc.update("INSERT INTO usuarios(id,nombre,email,contrasena_hash,email_verificado) VALUES " +
                "(14,'Entrenador','entrenador@example.com','hash',true),(15,'Cliente','cliente@example.com','hash',true)");
        jdbc.update("INSERT INTO usuario_roles(usuario_id,rol_codigo) VALUES (14,'ENTRENADOR'),(15,'CLIENTE')");
        jdbc.update("INSERT INTO sesiones(token_hash,usuario_id) VALUES (?,14),(?,15)", "a".repeat(64), "b".repeat(64));
        jdbc.update("INSERT INTO verificaciones_correo(token_hash,usuario_id,creado_en,expira_en) VALUES (?,14,CURRENT_TIMESTAMP,DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 1 DAY))", "c".repeat(64));
        jdbc.update("INSERT INTO vinculacion(entrenador_id,cliente_id,tipo_vinculacion,estado_vinculacion,fecha_solicitud) VALUES (14,15,'ENTRENAMIENTO','ACEPTADA',CURRENT_TIMESTAMP)");
    }

    @AfterEach void revertir() throws Exception {
        if (connection != null) {
            try { connection.rollback(); } finally { connection.close(); }
        }
    }

    private void ejercicio(int id, Integer creador, String visibilidad) {
        jdbc.update("INSERT INTO ejercicios(id,nombre,categoria,equipamiento,tipo_medicion,visibilidad,creador_id) VALUES (?,?,'FUERZA','BARRA','REPS_CARGA',?,?)", id, "Ejercicio " + id, visibilidad, creador);
        jdbc.update("INSERT INTO ejercicio_musculos_primarios(ejercicio_id,posicion,musculo) VALUES (?,0,'PECTORAL')", id);
        jdbc.update("INSERT INTO ejercicio_musculos_secundarios(ejercicio_id,posicion,musculo) VALUES (?,0,'TRICEPS')", id);
    }

    private void rutina(int id, int usuario, Integer origen) {
        jdbc.update("INSERT INTO rutinas(id,nombre,usuario_id,rutina_origen_id,eliminada) VALUES (?, ?, ?, ?, false)", id, "Rutina " + id, usuario, origen);
        jdbc.update("INSERT INTO dias_rutina(id,rutina_id,nombre,orden) VALUES (?,?,'Dia 1',1)", id, id);
        jdbc.update("INSERT INTO ejercicios_rutina(id,dia_rutina_id,ejercicio_id,series_objetivo,repeticiones_min,repeticiones_max) VALUES (?,?,101,3,8,12)", id, id);
        jdbc.update("INSERT INTO aproximaciones_rutina(ejercicio_rutina_id,posicion,repeticiones) VALUES (?,0,5)", id);
    }

    private void sesion(int id, int usuario, Integer rutina, int ejercicio) {
        jdbc.update("INSERT INTO sesiones_entrenamiento(id,fecha,duracion_min,sensacion,finalizada,usuario_id,rutina_id,dia_rutina_origen_id,nombre_dia_origen) VALUES (?,CURRENT_TIMESTAMP,40,8,true,?,?,?,'Dia capturado')", id, usuario, rutina, rutina);
        jdbc.update("INSERT INTO registros_ejercicio(id,sesion_id,ejercicio_id) VALUES (?,?,?)", id, id, ejercicio);
        jdbc.update("INSERT INTO series_registradas(registro_id,numero,repeticiones,carga,tiempo_seg,distancia_m,rpe,descanso_seg) VALUES (?,1,10,50,0,0,8,90)", id);
        jdbc.update("INSERT INTO aproximaciones_sesion(registro_id,posicion,repeticiones) VALUES (?,0,5)", id);
    }

    private int contar(String tabla) { return jdbc.queryForObject("SELECT COUNT(*) FROM " + tabla, Integer.class); }

    @Test void borrarDesdeSqlEliminaDependenciasExclusivasYConservaElOtroUsuario() {
        ejercicio(101,14,"PRIVADO");
        ejercicio(102,14,"PRIVADO");
        rutina(201,14,null);
        jdbc.update("INSERT INTO alternativas_rutina(ejercicio_rutina_id,posicion,ejercicio_id) VALUES (201,0,102)");
        sesion(301,14,201,101);
        jdbc.update("UPDATE registros_ejercicio SET ejercicio_propuesto_id=102 WHERE id=301");
        jdbc.update("INSERT INTO alternativas_sesion(registro_id,posicion,ejercicio_id) VALUES (301,0,102)");
        assertThat(jdbc.update("DELETE FROM usuarios WHERE id=14")).isEqualTo(1);
        for (String tabla : new String[]{"verificaciones_correo","vinculacion","rutinas","dias_rutina","ejercicios_rutina",
                "aproximaciones_rutina","alternativas_rutina","sesiones_entrenamiento","registros_ejercicio",
                "series_registradas","aproximaciones_sesion","alternativas_sesion","ejercicios",
                "ejercicio_musculos_primarios","ejercicio_musculos_secundarios"}) assertThat(contar(tabla)).as(tabla).isZero();
        assertThat(contar("usuarios")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT usuario_id FROM sesiones", Long.class)).isEqualTo(15L);
        assertThat(jdbc.queryForObject("SELECT usuario_id FROM usuario_roles", Long.class)).isEqualTo(15L);
        assertThat(contar("roles")).isEqualTo(2);
    }

    @Test void conservaCopiasHistorialAjenoYEjerciciosCompartidosSinHacerPublicosLosPrivados() {
        ejercicio(101,14,"PUBLICO");
        ejercicio(102,14,"PRIVADO");
        ejercicio(103,14,"PUBLICO");
        ejercicio(104,14,"PRIVADO");
        ejercicio(105,14,"PRIVADO");
        ejercicio(106,14,"PRIVADO");
        rutina(201,14,null);
        rutina(202,15,201);
        jdbc.update("INSERT INTO alternativas_rutina(ejercicio_rutina_id,posicion,ejercicio_id) VALUES (202,0,102)");
        sesion(301,14,201,101);
        sesion(302,15,201,103);
        jdbc.update("UPDATE registros_ejercicio SET ejercicio_propuesto_id=104 WHERE id=302");
        jdbc.update("INSERT INTO alternativas_sesion(registro_id,posicion,ejercicio_id) VALUES (302,0,105)");
        jdbc.update("DELETE FROM usuarios WHERE id=14");
        assertThat(jdbc.queryForObject("SELECT id FROM rutinas", Integer.class)).isEqualTo(202);
        assertThat(jdbc.queryForObject("SELECT usuario_id FROM rutinas", Long.class)).isEqualTo(15L);
        assertThat(jdbc.queryForObject("SELECT rutina_origen_id FROM rutinas", Integer.class)).isNull();
        assertThat(jdbc.queryForObject("SELECT id FROM sesiones_entrenamiento", Integer.class)).isEqualTo(302);
        assertThat(jdbc.queryForObject("SELECT rutina_id FROM sesiones_entrenamiento", Integer.class)).isNull();
        assertThat(jdbc.queryForObject("SELECT dia_rutina_origen_id FROM sesiones_entrenamiento", Integer.class)).isNull();
        assertThat(jdbc.queryForObject("SELECT nombre_dia_origen FROM sesiones_entrenamiento", String.class)).isEqualTo("Dia capturado");
        assertThat(jdbc.queryForObject("SELECT carga FROM series_registradas", Double.class)).isEqualTo(50);
        assertThat(contar("ejercicios")).isEqualTo(5);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ejercicios WHERE creador_id IS NOT NULL", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT visibilidad FROM ejercicios WHERE id=102", String.class)).isEqualTo("PRIVADO");
        assertThat(contar("ejercicio_musculos_primarios")).isEqualTo(5);
        assertThat(contar("aproximaciones_rutina")).isEqualTo(1);
        assertThat(contar("aproximaciones_sesion")).isEqualTo(1);
        assertThat(contar("alternativas_sesion")).isEqualTo(1);
    }

    @Test void conservaPlanAsignadoAOtroClienteAunqueSeElimineSuPropietario() {
        ejercicio(101,14,"PUBLICO");
        rutina(201,14,null);
        jdbc.update("INSERT INTO asignaciones_rutina(rutina_id,cliente_id,fecha_inicio) VALUES (201,15,'2026-12-02')");
        jdbc.update("DELETE FROM usuarios WHERE id=14");
        assertThat(jdbc.queryForObject("SELECT usuario_id FROM rutinas", Long.class)).isNull();
        assertThat(contar("dias_rutina")).isEqualTo(1);
        assertThat(contar("ejercicios_rutina")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT cliente_id FROM asignaciones_rutina", Long.class)).isEqualTo(15L);
        assertThat(jdbc.queryForObject("SELECT creador_id FROM ejercicios", Long.class)).isNull();
    }

    @Test void rollbackRecuperaUsuarioYSusDependencias() throws Exception {
        connection.commit();
        try {
            jdbc.update("DELETE FROM usuarios WHERE id=14");
            assertThat(contar("usuarios")).isEqualTo(1);
            connection.rollback();
            assertThat(contar("usuarios")).isEqualTo(2);
            assertThat(contar("sesiones")).isEqualTo(2);
            assertThat(contar("usuario_roles")).isEqualTo(2);
            assertThat(contar("verificaciones_correo")).isEqualTo(1);
            assertThat(contar("vinculacion")).isEqualTo(1);
        } finally {
            jdbc.update("DELETE FROM usuarios WHERE id IN (14,15)");
            connection.commit();
        }
    }
}
