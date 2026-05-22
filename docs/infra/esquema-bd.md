# Esquema de base de datos en producción

## Comportamiento actual (perfil `prod`)

- El perfil **`prod`** activa `spring.jpa.hibernate.ddl-auto=update` ([`application-prod.properties`](../../src/main/resources/application-prod.properties)).
- **No** hay Flyway ni Liquibase: en cada deploy, al arrancar `sabore-app`, Hibernate **crea o ajusta** tablas y columnas según las entidades JPA.
- Los **datos existentes no se borran** con `update` (no es un reinicio completo de la BD). Solo evoluciona el esquema.

### Qué hace `update` en cada deploy

| Situación | Efecto |
|-----------|--------|
| Volumen `sabore-db-data` vacío (primer deploy) | Crea todas las tablas necesarias |
| Nuevas entidades o columnas en el código | Añade tablas/columnas que falten |
| Columnas eliminadas del código | **No** las borra de PostgreSQL (Hibernate no hace drop automático en `update`) |
| Cambios de tipo incompatibles | Puede **fallar** el arranque; requiere script SQL manual |
| Quitar `NOT NULL` de una columna existente | **No** lo hace solo; ejecutar script SQL (p. ej. [`promociones-dia-aplica-nullable.sql`](../../scripts/sql/promociones-dia-aplica-nullable.sql)) |

## Primer despliegue

1. Configurá `.env.prod` con `SPRING_PROFILES_ACTIVE=prod`.
2. Levantá la pila según [runbook-despliegue.md](runbook-despliegue.md).
3. Verificá tablas:

```bash
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod \
  exec sabore-db psql -U sabore_db -d sabore -c '\dt'
```

## Releases siguientes (incrementos del sistema)

1. Desplegá la nueva imagen (`docker compose ... up -d --build`).
2. Al reiniciar `sabore-app`, Hibernate aplica los cambios de esquema compatibles con `update`.
3. Revisá logs de arranque por errores de DDL.

**Nunca** uses `docker compose down -v` en prod (elimina el volumen `sabore-db-data` y todos los datos).

## Alternativa: restaurar desde desarrollo

Si preferís copiar datos de un entorno local:

```bash
# En dev
docker compose exec sabore-db pg_dump -U sabore_db sabore > sabore-backup.sql

# En VPS (pila prod levantada)
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod exec -T sabore-db \
  psql -U sabore_db -d sabore < sabore-backup.sql
```

## Fase posterior (recomendado a medio plazo)

Introducir migraciones versionadas (Flyway/Liquibase) y pasar prod a `validate` o `none`. Documentado en [operaciones.md](operaciones.md#fase-2-post-mvp).

## PostgreSQL 18

El volumen debe montarse en `/var/lib/postgresql` (no en `.../data` legacy). Detalle en [docker.md](../docker.md#postgresql-18-y-montaje-del-volumen).
