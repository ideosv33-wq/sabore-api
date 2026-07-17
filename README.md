# Sabore API

API REST de **Sabore**. Sistema de compras a locales de comida con reparto a domicilio.

[![CI](https://github.com/mauricio-uy/sabore-api/actions/workflows/ci.yml/badge.svg)](https://github.com/mauricio-uy/sabore-api/actions/workflows/ci.yml)

## Stack

- **Java 25**, **Spring Boot 4** (Maven Wrapper `./mvnw`)
- **Spring Security** + JWT HS256, **Spring Data JPA**
- **PostgreSQL 18** (runtime), **H2** (tests)
- **Flyway** (migraciones de base versionadas)
- **SpringDoc OpenAPI** (Swagger UI), **Actuator** (salud/monitoreo)
- **Docker** multi-etapa (Eclipse Temurin 25 Alpine) + Docker Compose v2
- **Caddy** como reverse proxy con HTTPS automático (producción)
- **Mailpit (desarrollo SMTP local)**

## Mapa del ecosistema

| Servicio   | Puerto host | Origen |
|------------|-------------|--------|
| API        | 8080        | [`docker-compose.yml`](docker-compose.yml) / `./mvnw spring-boot:run` |
| PostgreSQL | 5432        | [`docker-compose.yml`](docker-compose.yml) / [`docker-compose.dev.yml`](docker-compose.dev.yml) |
| Mailpit    | 8025        | docker-compose.yml (solo desarrollo) |
| SMTP       | 1025        | Mailpit (uso interno de la API en desarrollo) |
| Swagger UI | 8080        | http://localhost:8080/swagger-ui.html |

## Emails en desarrollo (Mailpit)

En entorno de desarrollo, la aplicación no envía correos reales.

Se utiliza Mailpit como servidor SMTP local.

### Acceso

- Inbox web: http://localhost:8025
- SMTP host: sabore-mailpit
- SMTP port: 1025

## Configuración de email (.env)

```env
SPRING_MAIL_HOST=sabore-mailpit
SPRING_MAIL_PORT=1025
SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=false
SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=false
```

Para verificar qué configuración cargó el contenedor de la API:

```bash
docker exec sabore-app sh -c "printenv | grep -E '^(SPRING_MAIL_HOST|SPRING_MAIL_PORT|SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH|SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE)='"
```

El host esperado en Docker Compose es `SPRING_MAIL_HOST=sabore-mailpit`. Si aparece `mailpit`, actualizar `.env` desde `.env.example` y recrear la pila con `docker compose down --remove-orphans && docker compose up --build`.

## Flujo de emails

Spring Boot → sabore-mailpit:1025 → Mailpit Inbox (localhost:8025)

## Setup rápido

cp .env.example .env
docker compose up --build
./mvnw spring-boot:run

## Otros comandos

./mvnw test
./mvnw -B -ntp package -DskipTests
docker compose down -v --remove-orphans

## Producción

La rama `prod` se despliega **sola** al VPS en cada `git push` (tests → imagen → escaneo → deploy).
Paso a paso en [docs/deploy.md](docs/deploy.md).

## Documentación

- docs: docs/README.md
- deploy (producción): docs/deploy.md
- revisiones pendientes: docs/pending-reviews.md
- agents: AGENTS.md
