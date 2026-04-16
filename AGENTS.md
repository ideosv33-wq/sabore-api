# AGENTS.md

Contexto para agentes de IA que trabajan en este repositorio. Documentación orientada a personas: [README.md](README.md), [docs/README.md](docs/README.md). Este archivo sigue la convención abierta [AGENTS.md](https://agents.md/).

## Resumen del proyecto

Plantilla de APIs REST **Spring Boot 4** con **Spring Data JPA**, **PostgreSQL** en ejecución y **H2** en tests. **Spring Security** protege la mayor parte de `/api/**` con un filtro **JWT** (HS256) tipo Bearer; el **registro** (`POST /api/v1/users`) y el **login** (`POST /api/v1/auth/login`) son públicos según [SecurityConfig](src/main/java/com/sabore/security/SecurityConfig.java). **SpringDoc** expone OpenAPI y Swagger UI. El código está bajo el paquete `com.sabore`.

## Requisitos

- **Java 25** (alineado con `pom.xml` y CI).
- **Maven**: usa el wrapper **`./mvnw`** desde la raíz del repo (no asumas una versión global de `mvn`).
- **Docker** (opcional): app + Postgres vía Compose.

## Compilar

```bash
./mvnw -B -ntp package -DskipTests
```

Coincide con la etapa de imagen Docker. Usa `package` sin `-DskipTests` para ejecutar tests en la compilación.

## Ejecutar en local

Define un secreto de firma JWT no vacío (lo exige `JwtService`):

```bash
export JWT_SECRET=dev-only-change-me-use-a-long-random-string
./mvnw spring-boot:run
```

Por defecto: URL JDBC y credenciales en [`src/main/resources/application.properties`](src/main/resources/application.properties). Para Postgres real en localhost, alinea `spring.datasource.*` o variables de entorno (`SPRING_DATASOURCE_*`). Ver [docs/development.md](docs/development.md).

## Docker (pila completa)

```bash
cp .env.example .env
docker compose up --build
```

- App: **8080**, Postgres: **5432** en el host. Detalles: [docs/docker.md](docs/docker.md).

## Tests

```bash
./mvnw -B -ntp test
```

Mismo comando que [`.github/workflows/ci.yml`](.github/workflows/ci.yml). Los tests usan **H2** en memoria ([`src/test/resources/application.properties`](src/test/resources/application.properties)); **no hace falta Postgres** para `test`. Conviene ejecutar tests antes de cerrar una tarea que cambie código.

## Estructura del código

| Área | Propósito |
|------|-----------|
| [`App.java`](src/main/java/com/sabore/App.java) | Punto de entrada; excluye el auto-config por defecto de `UserDetailsService` (seguridad solo JWT). |
| [`security/`](src/main/java/com/sabore/security/) | `SecurityConfig`, `JwtAuthenticationFilter`, `JwtService`, manejadores REST de entrada/denegación. |
| [`api/v1/users/`](src/main/java/com/sabore/api/v1/users/), [`api/v1/auth/`](src/main/java/com/sabore/api/v1/auth/) | CRUD de usuarios y login: DTOs y controladores. |
| [`domain/`](src/main/java/com/sabore/domain/) | Entidades JPA (p. ej. `User` → tabla `users`). |
| [`repository/`](src/main/java/com/sabore/repository/) | Repositorios Spring Data. |
| [`service/`](src/main/java/com/sabore/service/) | `UserService`, `AuthService`. |
| [`error/`](src/main/java/com/sabore/error/) | Excepciones de dominio mapeadas en `GlobalExceptionHandler`. |
| [`config/`](src/main/java/com/sabore/config/) | OpenAPI, Jackson, CORS, propiedades JWT. |
| [`web/`](src/main/java/com/sabore/web/) | Manejo global de excepciones, ayudantes Problem Details. |
| `src/main/resources/application.properties` | Configuración base; `application-prod.properties` para el perfil de producción. |

## Convenciones

- Respeta el estilo y el paquete existentes; cambios mínimos y acotados a la tarea.
- **Conventional Commits** para mensajes.
- Comentarios de configuración en **español** (véase `application*.properties`).

## Seguridad

- **No subas nunca** `.env` (está en gitignore). Usa [`.env.example`](.env.example) solo como plantilla.
- En producción: `JWT_SECRET` fuerte, contraseñas de BD fuertes y `SPRING_PROFILES_ACTIVE=prod` para que aplique [`application-prod.properties`](src/main/resources/application-prod.properties) (`ddl-auto=validate`, SpringDoc desactivado por defecto).

## Más lectura

- [README.md](README.md) — stack, inicio rápido, badge de CI  
- [docs/README.md](docs/README.md) — índice de guías  
- [docs/api.md](docs/api.md) — JWT, usuarios y login  
