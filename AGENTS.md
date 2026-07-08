# AGENTS.md

Contexto magro para agentes de IA. Convenciones y arquitectura completa: [`docs/conventions.md`](docs/conventions.md). Documentación humana: [`README.md`](README.md), [`docs/README.md`](docs/README.md).

## Stack y protocolos

- **Java 25**, **Spring Boot 4**, **Maven** (`./mvnw`), paquete raíz `com.sabore`.
- **Spring Security** + JWT HS256 Bearer; CORS configurable; sesiones stateless.
- **JPA** con Postgres (runtime) y H2 (tests). Herencia `JOINED` para `Usuario`. Esquema versionado con **Flyway** (`src/main/resources/db/migration`); `ddl-auto=validate` en prod.
- **REST** con Problem Details (RFC 7807); fechas `dd/MM/yyyy`, timestamps `dd/MM/yyyy HH:mm:ss` (UTC); campos JSON en español camelCase.
- **OpenAPI** vía SpringDoc; Swagger UI en `/swagger-ui.html`. Cada endpoint en `*Controller` lleva `@AutorizadoPara`: roles visibles en Swagger **y exigidos en runtime** (aspecto `AutorizacionAspect` → 403 si el rol no coincide).
- **Actuator** para salud/monitoreo (`/actuator/health` público; resto solo `ADMINISTRADOR`). En prod, **Caddy** hace de reverse proxy con HTTPS y rate limiting del login.

## Arquitectura de código (package-by-feature)

El código se organiza **por módulo de dominio** bajo `com.sabore` (entidad, repositorio, servicio, DTOs y controlador en el mismo paquete). Infraestructura transversal: `config/`, `exception/`, `validation/`, `util/`, `enums/`. Las **URLs REST** no siguen los paquetes Java (`/clientes`, `/login`, …).

```
com.sabore/
├── App.java
├── auth/                # JwtService, AuthController, login DTOs
├── config/              # Properties, Jackson, OpenAPI; security/ (SecurityConfig, filtros)
├── enums/               # Rol, EstadoUsuario, EstadoPedido, EstadoPago, MetodoPago, …
├── pedido/              # CU-C4 Realizar pedido: Pedido, ItemPedido, PedidoService, PagoService (MP), PedidoController
├── plato/               # Menú del local y consulta cliente
├── promocion/           # Promociones del local
├── solicitud/           # Solicitudes de habilitación (local + admin)
├── usuario/             # Usuario base, NotificacionService, RoutingAPIsService; subpaquetes cliente/, local/, administrador/
├── categoria/           # Catálogo global de categorías (lectura LOCAL; CRUD admin)
├── calificacion/        # Entidad Calificacion
├── postventa/           # Reclamos (cliente y local), favoritos y métricas del local
├── exception/           # Excepciones de dominio + GlobalExceptionHandler
├── validation/          # Anotaciones Bean Validation y ConstraintValidator
└── util/                # ImagenArchivoSupport, ProblemDetailHttpWriter, …
```

| Módulo | Código |
|--------|--------|
| `pedido` | [`src/main/java/com/sabore/pedido/`](src/main/java/com/sabore/pedido/) |
| `plato` | [`src/main/java/com/sabore/plato/`](src/main/java/com/sabore/plato/) |
| `usuario` | [`src/main/java/com/sabore/usuario/`](src/main/java/com/sabore/usuario/) |
| `postventa` | [`src/main/java/com/sabore/postventa/`](src/main/java/com/sabore/postventa/) (reclamos, favoritos, [`MetricasController`](src/main/java/com/sabore/postventa/MetricasController.java)) |
| `enums` | [`src/main/java/com/sabore/enums/`](src/main/java/com/sabore/enums/) |

Detalle de capas, naming y proceso para añadir funcionalidad en [`docs/conventions.md`](docs/conventions.md).

## Convenciones estrictas

- Nombres: entidades/rutas/columnas en **español**; verbos de métodos en **inglés** (`registerUsuario`, `getClienteByIdForOwner`). Tabla completa en [`docs/conventions.md`](docs/conventions.md#nombres).
- Cada `.java` empieza con bloque `/* ... */` en español describiendo el archivo (antes de `package`). Detalle en [`docs/conventions.md`](docs/conventions.md#cabecera-de-archivos-java).
- **Conventional Commits** ([`.gitmessage`](.gitmessage)). Comentarios de `application*.properties` en español.
- Cambios mínimos y acotados a la tarea. No tocar estilo no relacionado.

## Seguridad

- Nunca subir `.env` (plantilla: [`.env.example`](.env.example), tests: [`.env.test`](.env.test)). Configuración única: [`application.properties`](src/main/resources/application.properties) enlaza variables; valores en `.env` (local/VPS). En deploy: `APP_JWT_SECRET` fuerte, CORS y URLs del front; catálogo completo en `.env.example`.
- Contraseñas con BCrypt; no devolver hashes en JSON.

## Comandos (cheat sheet)

Requiere **Java 25** en el host. Si no lo tenés, compilá y testeá con la misma imagen del [`Dockerfile`](Dockerfile):

```bash
./mvnw -B -ntp test                               # tests (H2) — host con JDK 25
./mvnw -B -ntp package -DskipTests                # JAR (igual que Docker)
./mvnw spring-boot:run                            # local con DevTools (lee .env vía spring-dotenv + Postgres)
docker compose -f docker-compose.dev.yml up -d    # solo Postgres
docker compose up --build                         # API + BD completos

# Compilar / testear sin JDK 25 local (eclipse-temurin:25-jdk-alpine)
docker run --rm -v "$PWD:/build" -v sabore-m2:/root/.m2 -w /build \
  eclipse-temurin:25-jdk-alpine sh -c "chmod +x mvnw && ./mvnw -B -ntp test"
```

CI en [`ci.yml`](.github/workflows/ci.yml): `./mvnw -B -ntp package` (tests + JAR). Tests usan H2 ([`src/test/resources/application.properties`](src/test/resources/application.properties)) y valores de app desde [`.env.test`](.env.test) (spring-dotenv). Runtime local/Docker: [`.env.example`](.env.example) → `.env`.

## Índice de referencia

- [`docs/README.md`](docs/README.md) — índice de todas las guías.
- [`docs/conventions.md`](docs/conventions.md) — arquitectura, naming, cabeceras, añadir features.
- [`docs/api.md`](docs/api.md) — endpoints, ejemplos `curl`, errores RFC 7807.
- [`docs/development.md`](docs/development.md) — flujo local, GitHub, hot reload.
- [`docs/docker.md`](docs/docker.md) — Compose, volúmenes, imagen, PG 18, CI/CD.
- [`docs/deploy.md`](docs/deploy.md) — runbook de puesta en marcha (deploy a `prod`).
- [`docs/pending-reviews.md`](docs/pending-reviews.md) — revisión pre-producción: resuelto y pendiente.
