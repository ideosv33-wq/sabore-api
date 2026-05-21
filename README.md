# Sabore API

API REST de **Sabore**. Sistema de compras a locales de comida con reparto a domicilio.

[![CI](https://github.com/mauricio-uy/sabore-api/actions/workflows/ci.yml/badge.svg)](https://github.com/mauricio-uy/sabore-api/actions/workflows/ci.yml)

## Stack

- **Java 25**, **Spring Boot 4** (Maven Wrapper `./mvnw`)
- **Spring Security** + JWT HS256, **Spring Data JPA**
- **PostgreSQL 18** (runtime), **H2** (tests)
- **SpringDoc OpenAPI** (Swagger UI)
- **Docker** multi-etapa (Eclipse Temurin 25 Alpine) + Docker Compose v2

## Mapa del ecosistema

| Servicio   | Puerto host | Origen                                             |
|------------|-------------|----------------------------------------------------|
| API        | 8080        | [`docker-compose.yml`](docker-compose.yml) / `./mvnw spring-boot:run` |
| PostgreSQL | 5432        | [`docker-compose.yml`](docker-compose.yml) / [`docker-compose.dev.yml`](docker-compose.dev.yml) |
| Swagger UI | 8080        | <http://localhost:8080/swagger-ui.html>            |

Archivos clave: [`Dockerfile`](Dockerfile), [`docker-entrypoint.sh`](docker-entrypoint.sh), [`.env.example`](.env.example), [`pom.xml`](pom.xml), [`src/main/resources/application.properties`](src/main/resources/application.properties).

## Setup rápido (desarrollo diario)

```bash
cp .env.example .env                              # ajustar JWT_SECRET y credenciales BD
docker compose -f docker-compose.dev.yml up -d    # solo Postgres
export JWT_SECRET=dev-only-change-me-use-a-long-random-string
./mvnw spring-boot:run                            # API en host, DevTools activo
```

Otros comandos del día a día:

```bash
./mvnw test                                       # tests en H2 (sin Postgres)
./mvnw -B -ntp package -DskipTests                # construir JAR como en Docker
docker compose up --build                         # pila completa (API + BD) en Docker
docker compose down -v                            # parar y borrar volumen BD
```

## Documentación

- Índice completo: [`docs/README.md`](docs/README.md)
- Deploy MVP (VPS, HTTPS): [`docs/infra/README.md`](docs/infra/README.md)
- Deploy prod DigitalOcean Droplet (SysAdmin): [`docs/infra/digitalocean-droplet.md`](docs/infra/digitalocean-droplet.md)
- Para agentes de IA: [`AGENTS.md`](AGENTS.md)
