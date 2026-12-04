# Eliminar una cuenta desde SQL (MySQL y MariaDB)

La migración **V8** instala el trigger `eliminar_dependencias_usuario`.
No modifica las migraciones V1-V7. Flyway selecciona `db/vendor/mysql` o
`db/vendor/mariadb` según el motor; el perfil PostgreSQL conserva sus migraciones
independientes y no incluye este trigger. H2 tampoco ejecuta V8: las pruebas de
borrado se ejecutan contra una instancia temporal real de MariaDB.

## Aplicar y comprobar

Antes de arrancar la API contra una base existente, guarda una copia de seguridad.
El siguiente arranque de la API con la configuración MySQL/MariaDB aplicará V8
mediante Flyway. No importes V8 manualmente además de ejecutarla con Flyway.

Comprueba que se ha instalado en la base seleccionada:

```sql
SELECT TRIGGER_NAME, EVENT_MANIPULATION, ACTION_TIMING
FROM information_schema.TRIGGERS
WHERE TRIGGER_SCHEMA = DATABASE()
  AND TRIGGER_NAME = 'eliminar_dependencias_usuario';
```

Después puedes borrar una cuenta desde phpMyAdmin o un cliente SQL:

```sql
SELECT id, nombre, email FROM usuarios WHERE id = 14;
DELETE FROM usuarios WHERE id = 14;
```

El trigger forma parte de la misma sentencia y transacción InnoDB. Un error
revierte también los borrados relacionados de esa sentencia. Si usas una
transacción explícita en un cliente que conserva la conexión, puedes inspeccionar
el resultado antes de `COMMIT` o deshacerlo con `ROLLBACK`.

## Qué elimina y qué conserva

- Elimina sesiones de acceso, verificaciones, asociaciones con roles y
  vinculaciones donde participa la cuenta. Conserva los otros usuarios y los roles.
- Elimina su historial propio con registros, series, aproximaciones y alternativas.
- Elimina sus rutinas exclusivas con días, ejercicios, aproximaciones y alternativas.
- Conserva las copias de rutinas de otros usuarios; retira la referencia al original
  cuando este desaparece.
- Conserva una rutina que siga asignada a otro cliente, con `usuario_id = NULL`.
  Conserva su contenido y sus asignaciones ajenas; no transfiere su propiedad.
- Conserva los historiales ajenos. Cuando una rutina original desaparece, retira
  sus referencias de origen y mantiene los datos capturados del entrenamiento.
- Elimina los ejercicios creados por la cuenta que ya no tienen referencias.
  Los usados por otros planes, historiales o alternativas conservan su ID y sus
  músculos, con `creador_id = NULL`. No convierte ejercicios privados en públicos.

No es una anonimización de textos libres: el nombre de una rutina, una técnica o
unas notas compartidas pueden seguir conteniendo texto introducido por el usuario.
La app todavía no ofrece eliminación de cuenta ni edición de planes sin propietario.

## Pruebas aisladas

`EliminacionUsuarioSqlTests` se habilita con
`-Dmygymbro.test.sql-delete=true`. Está restringida a
`127.0.0.1:33318/mygymbro_delete_test`, con una instancia temporal creada para las
pruebas; no utiliza `DB_URL` ni las credenciales de la aplicación.
Comprueba borrado exclusivo, conservación de datos compartidos, asignaciones y
reversión transaccional. No debe apuntarse ese puerto a una instancia con datos reales.
