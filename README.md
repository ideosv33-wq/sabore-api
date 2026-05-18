# API Sabore

API REST del proyecto **Sabore**: **Spring Boot 4**, **JPA**, **PostgreSQL**, autenticación **JWT** (HS256) y documentación **OpenAPI** (Swagger UI).

[![CI](https://github.com/mauricio-uy/sabore-api/actions/workflows/ci.yml/badge.svg)](https://github.com/mauricio-uy/sabore-api/actions/workflows/ci.yml)

## Requisitos

- **Java 25**
- **Docker** y **Docker Compose** v2 (recomendado para la base de datos y la pila completa)
- Archivo **`.env`** (copia desde [`.env.example`](.env.example))

## Configuración inicial

```bash
cp .env.example .env
# Edita .env: JWT_SECRET, contraseñas, CORS, etc. No subas .env al repositorio.
```

La app exige `JWT_SECRET` no vacío. En desarrollo puedes usar un valor largo de prueba; en producción genera uno fuerte (`openssl rand -hex 32`).

## Comandos útiles

### Desarrollo diario (recomendado)

Postgres en Docker y la API en el host con **DevTools** (reinicio al recompilar, sin rebuild de imagen):

```bash
docker compose -f docker-compose.dev.yml up -d

export JWT_SECRET=dev-only-change-me-use-a-long-random-string
./mvnw spring-boot:run
```

Parar solo la base de datos:

```bash
docker compose -f docker-compose.dev.yml down
```

Equivalente con el compose principal (solo el servicio `sabore-db`):

```bash
docker compose up sabore-db -d
docker compose stop sabore-db
```

Al correr la API **fuera** de Docker, usa JDBC a `localhost:5432` (valor por defecto en `application.properties`). No exportes `SPRING_DATASOURCE_URL` con host `sabore-db` en el host; ese nombre solo existe dentro de la red Compose.

### Pila completa en Docker (API + PostgreSQL)

Validar el JAR empaquetado y el contenedor de la app:

```bash
docker compose up --build
```

Levantar en segundo plano:

```bash
docker compose up --build -d
```

Parar contenedores (conserva datos en el volumen):

```bash
docker compose down
```

Parar y **borrar** el volumen de PostgreSQL (reinicia la BD local):

```bash
docker compose down -v
```

Ver logs:

```bash
docker compose logs -f sabore-app
docker compose logs -f sabore-db
```

Solo reconstruir la imagen de la app:

```bash
docker compose build sabore-app
docker compose up -d sabore-app
```

### Maven

```bash
./mvnw test                          # tests (H2 en memoria)
./mvnw spring-boot:run               # API en local (con JWT_SECRET exportado)
./mvnw -B -ntp package -DskipTests   # compilar JAR (como en Docker)
```

### Puertos

| Servicio   | Puerto (host) |
|------------|---------------|
| API        | 8080          |
| PostgreSQL | 5432          |

Swagger UI (con la API en marcha): [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

## Stack

- **Java 25**, **Spring Boot 4**, **Maven** (`./mvnw`)
- **PostgreSQL 18** (runtime); **H2** (tests)
- **Spring Security** + JWT; **SpringDoc OpenAPI**
- **Docker**: imagen multi-etapa (`sabore-app:latest`), Compose (`docker-compose.yml`, `docker-compose.dev.yml`)

## Documentación

| Guía | Contenido |
|------|-----------|
| [Desarrollo](docs/development.md) | DevTools, recarga, uploads locales, IntelliJ |
| [Docker](docs/docker.md) | Variables, volúmenes, imágenes, troubleshooting PG 18 |
| [API y OpenAPI](docs/api.md) | JWT, rutas, ejemplos `curl` |
| [AGENTS.md](AGENTS.md) | Contexto para agentes de código y estructura del repo |

Índice completo: [docs/README.md](docs/README.md).
