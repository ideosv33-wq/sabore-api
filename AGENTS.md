# AGENTS.md

Contexto magro para agentes de IA. Convenciones y arquitectura completa: [`docs/conventions.md`](docs/conventions.md). Documentación humana: [`README.md`](README.md), [`docs/README.md`](docs/README.md).

## Stack y protocolos

- **Java 25**, **Spring Boot 4**, **Maven** (`./mvnw`), paquete raíz `com.sabore`.
- **Spring Security** + JWT HS256 Bearer; CORS configurable; sesiones stateless.
- **JPA** con Postgres (runtime) y H2 (tests). Herencia `JOINED` para `Usuario`.
- **REST** con Problem Details (RFC 7807); fechas `dd/MM/yyyy`, timestamps `dd/MM/yyyy HH:mm:ss` (UTC); campos JSON en español camelCase.
- **OpenAPI** vía SpringDoc; Swagger UI en `/swagger-ui.html`. Cada endpoint en `*Controller` lleva `@AutorizadoPara` (roles visibles en Swagger).

## Arquitectura de código (capas globales)

El código se organiza **por capa técnica** bajo `com.sabore`. Los DTOs se agrupan por dominio en subpaquetes de `dto/`. Las **URLs REST** no siguen los paquetes Java (`/clientes`, `/login`, …).

```
com.sabore/
├── App.java
├── config/              # Properties, Jackson, OpenAPI; security/ (SecurityConfig, filtros)
├── controller/          # Auth (login, login-local, login-admin), RegistrarUsuario, Administrador, Local, SolicitudLocal, SolicitudAdministrador, FotoSolicitudLocal, …
├── service/             # Lógica de negocio, JwtService, almacenamiento en disco
├── repository/          # JpaRepository
├── model/               # @Entity, @Embeddable; enums/ (Rol, EstadoUsuario, …)
├── dto/                 # auth/, cliente/, administrador/, local/, solicitud/
├── exception/           # Excepciones de dominio + GlobalExceptionHandler
├── validation/          # Anotaciones Bean Validation y ConstraintValidator
└── util/                # ImagenArchivoSupport, ProblemDetailHttpWriter, …
```

| Capa | Código |
|------|--------|
| `controller` | [`src/main/java/com/sabore/controller/`](src/main/java/com/sabore/controller/) |
| `service` | [`src/main/java/com/sabore/service/`](src/main/java/com/sabore/service/) |
| `repository` | [`src/main/java/com/sabore/repository/`](src/main/java/com/sabore/repository/) |
| `model` | [`src/main/java/com/sabore/model/`](src/main/java/com/sabore/model/) |
| `dto` | [`src/main/java/com/sabore/dto/`](src/main/java/com/sabore/dto/) |

Detalle de capas, naming y proceso para añadir funcionalidad en [`docs/conventions.md`](docs/conventions.md).

## Convenciones estrictas

- Nombres: entidades/rutas/columnas en **español**; verbos de métodos en **inglés** (`registerUsuario`, `getClienteByIdForOwner`). Tabla completa en [`docs/conventions.md`](docs/conventions.md#nombres).
- Cada `.java` empieza con bloque `/* ... */` en español describiendo el archivo (antes de `package`). Detalle en [`docs/conventions.md`](docs/conventions.md#cabecera-de-archivos-java).
- **Conventional Commits** ([`.gitmessage`](.gitmessage)). Comentarios de `application*.properties` en español.
- Cambios mínimos y acotados a la tarea. No tocar estilo no relacionado.

## Seguridad

- Nunca subir `.env` (plantilla: [`.env.example`](.env.example)). Producción: `JWT_SECRET` fuerte, `SPRING_PROFILES_ACTIVE=prod` ([`application-prod.properties`](src/main/resources/application-prod.properties): `ddl-auto=update`, OpenAPI/Swagger UI on).
- Contraseñas con BCrypt; no devolver hashes en JSON.

## Comandos (cheat sheet)

```bash
./mvnw -B -ntp test                               # tests (H2)
./mvnw -B -ntp package -DskipTests                # JAR (igual que Docker)
./mvnw spring-boot:run                            # local con DevTools (requiere JWT_SECRET + Postgres)
docker compose -f docker-compose.dev.yml up -d    # solo Postgres
docker compose up --build                         # API + BD completos
```

CI en [`ci.yml`](.github/workflows/ci.yml): `./mvnw -B -ntp package` (tests + JAR). Local: `./mvnw -B -ntp test` o `package`. Tests no requieren Postgres ([`src/test/resources/application.properties`](src/test/resources/application.properties)).

## Índice de referencia

- [`docs/README.md`](docs/README.md) — índice de todas las guías.
- [`docs/conventions.md`](docs/conventions.md) — arquitectura, naming, cabeceras, añadir features.
- [`docs/api.md`](docs/api.md) — endpoints, ejemplos `curl`, errores RFC 7807.
- [`docs/development.md`](docs/development.md) — flujo local, GitHub, hot reload.
- [`docs/docker.md`](docs/docker.md) — Compose, volúmenes, imagen, PG 18.
