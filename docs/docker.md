# Docker

Infraestructura para empaquetar y ejecutar Sabore API. Esta guía cubre **qué hace cada archivo** de Docker y **cómo operarlos**. Para el bucle diario sin reconstruir imagen, ver [`development.md`](development.md).

## Archivos involucrados

| Archivo                                                  | Rol                                                                                                  |
|----------------------------------------------------------|------------------------------------------------------------------------------------------------------|
| [`Dockerfile`](../Dockerfile)                            | Build multi-etapa: capa de dependencias Maven + capa JRE de runtime con usuario `spring` (no root).  |
| [`docker-entrypoint.sh`](../docker-entrypoint.sh)        | Crea `APP_STORAGE_IMAGES_DIRECTORY` (default `/data/uploads/images`), ajusta permisos y exec a `java`. |
| [`docker-compose.yml`](../docker-compose.yml)            | Pila completa: `sabore-app` + `sabore-db` (PG 18). Red `sabore-net`, volúmenes `sabore-db-data` y `sabore-app-uploads`. |
| [`docker-compose.dev.yml`](../docker-compose.dev.yml)    | Solo `sabore-db` para correr la app desde el host con DevTools.                                       |
| [`.env.example`](../.env.example)                        | Plantilla de variables (`POSTGRES_*`, `SPRING_DATASOURCE_*`, `JWT_SECRET`, `APP_*`).                  |
| [`.dockerignore`](../.dockerignore)                      | Excluye `target/`, `.env`, etc. del contexto de build.                                                |

Proyecto Compose: `name: sabore`. Contenedores y servicios comparten nombre (`sabore-app`, `sabore-db`), por lo que dentro de la red Compose el host JDBC es **`sabore-db`** y desde el host es **`localhost`**.

## Pila completa

```bash
cp .env.example .env                  # JWT_SECRET, contraseñas, CORS
docker compose up --build             # construir + arrancar API y BD
docker compose up --build -d          # en segundo plano
docker compose logs -f sabore-app     # logs de la app
docker compose logs -f sabore-db      # logs de la BD
```

Parar:

```bash
docker compose down                   # conserva volúmenes (datos PG)
docker compose down -v                # borra volumen sabore-db-data (reinicia BD)
```

Reconstruir solo la app sin tocar la BD:

```bash
docker compose build sabore-app
docker compose up -d sabore-app
```

## Build multi-etapa ([`Dockerfile`](../Dockerfile))

1. **builder** (`eclipse-temurin:25-jdk-alpine`): copia `mvnw`, `.mvn/`, `pom.xml`, resuelve dependencias en una capa cacheable, después copia `src/` y compila con `./mvnw -B -ntp package -DskipTests`. El artefacto final es `target/app.jar` (por `<finalName>app</finalName>` en [`pom.xml`](../pom.xml)).
2. **runtime** (`eclipse-temurin:25-jre-alpine`): crea usuario `spring` (uid 1001), copia `app.jar` y `docker-entrypoint.sh`. `ENTRYPOINT` corre el script.

Imagen final etiquetada `sabore-app:latest` (sin prefijo del repo). Para construir suelta:

```bash
docker build -t sabore-app:local .
```

### Entrypoint ([`docker-entrypoint.sh`](../docker-entrypoint.sh))

Antes de `exec java`, el script (como root) crea `APP_STORAGE_IMAGES_DIRECTORY` y se asegura de que sea escribible por `spring:spring`. Esto resuelve el caso típico de volúmenes nombrados que aparecen montados como root. Después salta a `spring` con `su-exec`.

## Variables de entorno

Todas vienen de [`.env`](../.env.example). Las que llegan al runtime de la app:

| Variable                          | Uso                                                                  |
|-----------------------------------|----------------------------------------------------------------------|
| `POSTGRES_USER` / `POSTGRES_PASSWORD` / `POSTGRES_DB` | Inicialización del contenedor `sabore-db`.       |
| `SPRING_DATASOURCE_URL`           | JDBC de la app. En Compose: `jdbc:postgresql://sabore-db:5432/sabore`. |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | Credenciales JDBC.                              |
| `SPRING_JPA_HIBERNATE_DDL_AUTO`   | `update` por defecto y en perfil `prod`.                             |
| `SPRING_PROFILES_ACTIVE`          | `prod` activa [`application-prod.properties`](../src/main/resources/application-prod.properties) (DDL `update`, OpenAPI + Swagger UI on). |
| `JWT_SECRET`                      | Secreto HS256 (no vacío). En prod: `openssl rand -hex 32`.            |
| `APP_CORS_ALLOWED_ORIGINS`        | CSV de orígenes navegador para CORS.                                  |
| `APP_STORAGE_IMAGES_DIRECTORY`    | Ruta de uploads. Default `/data/uploads/images` (volumen `sabore-app-uploads`). |
| `APP_ADMIN_EMAIL` / `APP_ADMIN_INITIAL_PASSWORD` | Seed del administrador id=1 al arrancar con BD vacía.  |

## Redes, puertos y volúmenes

| Recurso                | Nombre                  | Propósito                                          |
|------------------------|-------------------------|----------------------------------------------------|
| Red                    | `sabore-net`            | Bridge para `sabore-app` ↔ `sabore-db`.            |
| Volumen BD             | `sabore-db-data`        | Datos persistentes de PostgreSQL.                  |
| Volumen uploads        | `sabore-app-uploads`    | Fotos de clientes (`APP_STORAGE_IMAGES_DIRECTORY`). |
| Puerto API host        | `8080:8080`             | <http://localhost:8080>                            |
| Puerto BD host         | `5432:5432`             | `psql -h localhost -p 5432 -U sabore_db sabore`    |

## PostgreSQL 18 y montaje del volumen

Desde `postgres:18`, los datos viven bajo `/var/lib/postgresql/<major>/docker`, no en `/var/lib/postgresql/data`. Por eso el compose monta `sabore-db-data` en `/var/lib/postgresql` ([docker-library/postgres#1259](https://github.com/docker-library/postgres/pull/1259)).

Si arrancas con un volumen creado por PG 16/17 o un mount antiguo verás un error de inicialización. En **desarrollo** se recrea:

```bash
docker compose down -v
docker compose up --build
```

En **producción** usa `pg_upgrade` o restaura desde backup; nunca `down -v` con datos vivos.

## Versiones de imagen

- **App build / runtime:** `eclipse-temurin:25-jdk-alpine` / `eclipse-temurin:25-jre-alpine`. JDK 25 es LTS (GA septiembre 2025, [hoja de ruta Java SE](https://www.oracle.com/java/technologies/java-se-support-roadmap.html)). Variantes Alpine para menor superficie de SO.
- **Spring Boot:** línea **4.x**. La política de soporte sigue [spring.io/support-policy](https://spring.io/support-policy); Spring no etiqueta versiones como "LTS".
- **PostgreSQL:** `postgres:18-alpine`. Cada mayor de PG tiene soporte ~5 años ([versionado PostgreSQL](https://www.postgresql.org/support/versioning/)).

## Producción (resumen)

El día a día en local **no cambia** (`docker compose up`, `docker-compose.dev.yml`, `./mvnw spring-boot:run`). Para un VPS con solo la API expuesta por HTTPS:

1. Copiá [`.env.prod.example`](infra/templates/.env.prod.example) a `.env.prod` en la raíz del servidor (no versionado).
2. Seguí [hostinger-vps.md](infra/hostinger-vps.md) y el [runbook](infra/runbook-despliegue.md).

```bash
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod up -d --build
```

El override [`docker-compose.prod.yml`](infra/templates/docker-compose.prod.yml) añade **Caddy** (puertos 80/443), quita la publicación de `5432` y `8080` en el host y define `restart` y límites de memoria. Índice completo: [`docs/infra/README.md`](infra/README.md).

- `SPRING_PROFILES_ACTIVE=prod`, `ddl-auto=update`, `/openapi.json` y Swagger UI habilitados (ver [infra](infra/README.md)).
- Imagen ejecutada como usuario `spring` (uid 1001).
- Secretos en `.env.prod`, no en git.
- Backups del volumen `sabore-db-data` antes de actualizar versión mayor de PG.
