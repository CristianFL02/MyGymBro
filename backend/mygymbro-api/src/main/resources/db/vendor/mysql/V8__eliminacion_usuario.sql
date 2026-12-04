-- Borrado directo por SQL. Los datos compartidos conservan sus identificadores.
-- No se modifican las migraciones V1-V7 ya aplicadas.
ALTER TABLE rutinas MODIFY COLUMN usuario_id BIGINT NULL;

DELIMITER $$
CREATE TRIGGER eliminar_dependencias_usuario
BEFORE DELETE ON usuarios
FOR EACH ROW
BEGIN
    -- Las asignaciones de otros clientes siguen necesitando la planificación.
    UPDATE rutinas
    SET usuario_id = NULL
    WHERE usuario_id = OLD.id
      AND EXISTS (SELECT 1 FROM asignaciones_rutina a
                  WHERE a.rutina_id = rutinas.id AND a.cliente_id <> OLD.id);

    -- Los historiales ajenos conservan ejercicios, series y datos capturados.
    -- Solo se retira la referencia a una planificación que va a desaparecer.
    UPDATE sesiones_entrenamiento
    SET rutina_id = NULL, dia_rutina_origen_id = NULL
    WHERE usuario_id <> OLD.id AND (
        rutina_id IN (SELECT id FROM rutinas WHERE usuario_id = OLD.id)
        OR dia_rutina_origen_id IN (
            SELECT d.id FROM dias_rutina d JOIN rutinas r ON r.id = d.rutina_id
            WHERE r.usuario_id = OLD.id));

    DELETE FROM aproximaciones_sesion WHERE registro_id IN (
        SELECT re.id FROM registros_ejercicio re
        JOIN sesiones_entrenamiento s ON s.id = re.sesion_id WHERE s.usuario_id = OLD.id);
    DELETE FROM alternativas_sesion WHERE registro_id IN (
        SELECT re.id FROM registros_ejercicio re
        JOIN sesiones_entrenamiento s ON s.id = re.sesion_id WHERE s.usuario_id = OLD.id);
    DELETE FROM series_registradas WHERE registro_id IN (
        SELECT re.id FROM registros_ejercicio re
        JOIN sesiones_entrenamiento s ON s.id = re.sesion_id WHERE s.usuario_id = OLD.id);
    DELETE FROM registros_ejercicio WHERE sesion_id IN (
        SELECT id FROM sesiones_entrenamiento WHERE usuario_id = OLD.id);
    DELETE FROM sesiones_entrenamiento WHERE usuario_id = OLD.id;

    DELETE FROM asignaciones_rutina
    WHERE cliente_id = OLD.id OR rutina_id IN (SELECT id FROM rutinas WHERE usuario_id = OLD.id);

    -- DISTINCT impide fusionar la tabla derivada con el UPDATE en MySQL.
    UPDATE rutinas SET rutina_origen_id = NULL
    WHERE rutina_origen_id IN (
        SELECT id FROM (SELECT DISTINCT id FROM rutinas WHERE usuario_id = OLD.id) AS origenes);
    DELETE FROM aproximaciones_rutina WHERE ejercicio_rutina_id IN (
        SELECT er.id FROM ejercicios_rutina er JOIN dias_rutina d ON d.id = er.dia_rutina_id
        JOIN rutinas r ON r.id = d.rutina_id WHERE r.usuario_id = OLD.id);
    DELETE FROM alternativas_rutina WHERE ejercicio_rutina_id IN (
        SELECT er.id FROM ejercicios_rutina er JOIN dias_rutina d ON d.id = er.dia_rutina_id
        JOIN rutinas r ON r.id = d.rutina_id WHERE r.usuario_id = OLD.id);
    DELETE FROM ejercicios_rutina WHERE dia_rutina_id IN (
        SELECT d.id FROM dias_rutina d JOIN rutinas r ON r.id = d.rutina_id WHERE r.usuario_id = OLD.id);
    DELETE FROM dias_rutina WHERE rutina_id IN (SELECT id FROM rutinas WHERE usuario_id = OLD.id);
    DELETE FROM rutinas WHERE usuario_id = OLD.id;

    -- Quedan únicamente referencias de otros usuarios o de planes conservados.
    -- No se hace público ningún ejercicio privado al retirar su creador.
    UPDATE ejercicios e SET creador_id = NULL
    WHERE creador_id = OLD.id AND (
        EXISTS (SELECT 1 FROM ejercicios_rutina er WHERE er.ejercicio_id = e.id)
        OR EXISTS (SELECT 1 FROM registros_ejercicio re WHERE re.ejercicio_id = e.id OR re.ejercicio_propuesto_id = e.id)
        OR EXISTS (SELECT 1 FROM alternativas_rutina ar WHERE ar.ejercicio_id = e.id)
        OR EXISTS (SELECT 1 FROM alternativas_sesion a WHERE a.ejercicio_id = e.id));
    DELETE FROM ejercicio_musculos_primarios WHERE ejercicio_id IN (
        SELECT id FROM ejercicios WHERE creador_id = OLD.id);
    DELETE FROM ejercicio_musculos_secundarios WHERE ejercicio_id IN (
        SELECT id FROM ejercicios WHERE creador_id = OLD.id);
    DELETE FROM ejercicios WHERE creador_id = OLD.id;

    DELETE FROM vinculacion WHERE entrenador_id = OLD.id OR cliente_id = OLD.id;
    DELETE FROM sesiones WHERE usuario_id = OLD.id;
    DELETE FROM verificaciones_correo WHERE usuario_id = OLD.id;
    DELETE FROM usuario_roles WHERE usuario_id = OLD.id;
END$$
DELIMITER ;
