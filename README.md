# spring-postgres-docker

**Plantilla** para arrancar servicios **Java Spring Boot**: APIs REST con **Spring Data JPA** y **PostgreSQL**, **Docker Compose** opcional para app + base de datos, **Spring Security** con **JWT** (HS256) en `/api/**`, y **SpringDoc OpenAPI** (Swagger UI). La API expone registro, login y CRUD de usuarios; los tests usan **H2** en memoria.

Úsala como base: sustituye el paquete de ejemplo, añade tu dominio y conecta tus flujos de autenticación según necesites.

[![CI](https://github.com/mauricio-uy/spring-postgres-docker/actions/workflows/ci.yml/badge.svg)](https://github.com/mauricio-uy/spring-postgres-docker/actions/workflows/ci.yml)

**CI:** los push y pull request a `main` ejecutan `./mvnw test` en GitHub Actions (Ubuntu, Eclipse Temurin 25). Actualiza la URL del badge si la ruta del repositorio en GitHub es distinta.

## Stack (resumen)

- **Java 25**, **Spring Boot** (4.x), **Maven** (incluye wrapper)
- **PostgreSQL** (en ejecución); **H2** (tests)
- **Docker**: `Dockerfile` multi-etapa, **Docker Compose** (`postgres:18-alpine`, app en **8080**, BD en **5432**)
- **springdoc-openapi** (Swagger UI + `/v3/api-docs`)

## Documentación

**Agentes de código:** consulta [AGENTS.md](AGENTS.md) para configuración, comandos de test y estructura.

Las guías detalladas están en **[docs/](docs/README.md)**:

- [Desarrollo](docs/development.md) — ejecución local y tests sin Docker  
- [API y OpenAPI](docs/api.md) — Swagger, JWT, usuarios y autenticación  
- [Docker](docs/docker.md) — Compose, variables de entorno, puertos, imágenes  

**Inicio rápido (Docker):** copia [`.env.example`](.env.example) a `.env` y ejecuta `docker compose up --build`. Variables y comandos: [docs/docker.md](docs/docker.md).

## Licencia

Distribuido bajo la **licencia MIT** — véase [LICENSE](LICENSE). Puedes usar, modificar y redistribuir la plantilla libremente; conserva el aviso de copyright y permiso en copias o partes sustanciales.
