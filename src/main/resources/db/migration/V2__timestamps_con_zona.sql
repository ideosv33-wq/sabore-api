-- Normalización de zona horaria: pasa a `timestamptz` las columnas de fecha que estaban como
-- `timestamp` sin zona (pedidos, calificaciones, codigo_verificacion), alineándolas con el patrón
-- ya usado por usuarios/solicitudes (`creado_en timestamptz`) y con el mapeo JPA a `Instant`.
--
-- IMPORTANTE — zona de origen del USING:
-- Los valores históricos se escribieron como wall-clock SIN zona, usando la zona por defecto de la
-- JVM al momento de persistir. En los contenedores de producción la JVM corría en UTC (no había TZ
-- configurada), por eso el USING interpreta esos valores como 'UTC' para preservar el instante
-- absoluto. Si tu base tuviera datos escritos con la JVM en otra zona (p. ej. datos de prueba en un
-- host en America/Montevideo), ajustá la zona del USING o, en pre-prod, recreá la base
-- (docker compose down -v) para partir de un esquema limpio: en una base vacía este USING es inocuo.

ALTER TABLE pedidos
    ALTER COLUMN fecha TYPE timestamptz USING fecha AT TIME ZONE 'UTC';

ALTER TABLE pedidos
    ALTER COLUMN fecha_estimada_entrega TYPE timestamptz USING fecha_estimada_entrega AT TIME ZONE 'UTC';

ALTER TABLE calificaciones
    ALTER COLUMN fecha TYPE timestamptz USING fecha AT TIME ZONE 'UTC';

ALTER TABLE codigo_verificacion
    ALTER COLUMN expiracion TYPE timestamptz USING expiracion AT TIME ZONE 'UTC';
