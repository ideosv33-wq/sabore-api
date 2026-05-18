# AGENTS.md

Contexto magro para agentes de IA. Convenciones y arquitectura completa: [`docs/conventions.md`](docs/conventions.md). Documentación humana: [`README.md`](README.md), [`docs/README.md`](docs/README.md).

## Stack y protocolos

- **Java 25**, **Spring Boot 4**, **Maven** (`./mvnw`), paquete raíz `com.sabore`.
- **Spring Security** + JWT HS256 Bearer; CORS configurable; sesiones stateless.
- **JPA** con Postgres (runtime) y H2 (tests). Herencia `JOINED` para `Usuario`.
- **REST** con Problem Details (RFC 7807); fechas `dd/MM/yyyy`, timestamps `dd/MM/yyyy HH:mm:ss` (UTC); campos JSON en español camelCase.
- **OpenAPI** vía SpringDoc; Swagger UI en `/swagger-ui.html`. Cada endpoint en `*Controller` lleva `@AutorizadoPara` (roles visibles en Swagger).

## Arquitectura de código (vertical slice por dominio)

```
com.sabore/
├── App.java                      # entrypoint
├── config/                       # OpenAPI, Jackson, CORS, JWT, almacenamiento
├── security/                     # JWT, SecurityConfig, filtros, handlers
├── web/                          # GlobalExceptionHandler (ProblemDetail)
├── usuarios/                     # módulo con herencia JOINED
│   ├── Usuario.java, UsuarioRepository.java
│   ├── enums/  validations/  errors/  media/   # avatares (ImagenArchivoSupport)
│   ├── clientes/        → /clientes (listado admin), /clientes/yo (perfil y avatar)
│   ├── administradores/ → /administradores
│   └── locales/         → /locales/yo (perfil y avatar del local)
├── solicitudes/                  # alta de locales (usa usuarios.locales.Local)
│   ├── Solicitud, SolicitudRepository, SolicitudLocalService
│   ├── enums/  validations/  errors/  media/
│   ├── SolicitudLocalController      → /locales/solicitudes
│   └── FotoSolicitudLocalController  → /locales/solicitudes/{id}/imagenes/{orden}
└── auth/                         → /login (depende de usuarios.UsuarioRepository)
```

| Módulo | Código |
|--------|--------|
| `usuarios` | [`src/main/java/com/sabore/usuarios/`](src/main/java/com/sabore/usuarios/) |
| `solicitudes` | [`src/main/java/com/sabore/solicitudes/`](src/main/java/com/sabore/solicitudes/) |
| `auth` | [`src/main/java/com/sabore/auth/`](src/main/java/com/sabore/auth/) |

Regla: **no** reintroducir capas globales (`service/`, `repository/`, `api/`). Detalle, plantillas por módulo y proceso para "añadir un nuevo módulo" en [`docs/conventions.md`](docs/conventions.md).

## Convenciones estrictas

- Nombres: paquetes/entidades/rutas/columnas en **español**; verbos de métodos en **inglés** (`registerUsuario`, `getClienteByIdForOwner`). Tabla completa en [`docs/conventions.md`](docs/conventions.md#nombres).
- Cada `.java` empieza con bloque `/* ... */` en español describiendo el archivo (antes de `package`). Detalle en [`docs/conventions.md`](docs/conventions.md#cabecera-de-archivos-java).
- **Conventional Commits** ([`.gitmessage`](.gitmessage)). Comentarios de `application*.properties` en español.
- Cambios mínimos y acotados a la tarea. No tocar estilo no relacionado.

## Seguridad

- Nunca subir `.env` (plantilla: [`.env.example`](.env.example)). Producción: `JWT_SECRET` fuerte, `SPRING_PROFILES_ACTIVE=prod` ([`application-prod.properties`](src/main/resources/application-prod.properties): `ddl-auto=validate`, SpringDoc off).
- Contraseñas con BCrypt; no devolver hashes en JSON.

## Comandos (cheat sheet)

```bash
./mvnw -B -ntp test                               # tests (H2)
./mvnw -B -ntp package -DskipTests                # JAR (igual que Docker)
./mvnw spring-boot:run                            # local con DevTools (requiere JWT_SECRET + Postgres)
docker compose -f docker-compose.dev.yml up -d    # solo Postgres
docker compose up --build                         # API + BD completos
```

Mismo comando de tests que CI ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)). Tests no requieren Postgres ([`src/test/resources/application.properties`](src/test/resources/application.properties)).

## Índice de referencia

- [`docs/README.md`](docs/README.md) — índice de todas las guías.
- [`docs/conventions.md`](docs/conventions.md) — arquitectura, naming, cabeceras, plantilla de módulo.
- [`docs/api.md`](docs/api.md) — endpoints, ejemplos `curl`, errores RFC 7807.
- [`docs/development.md`](docs/development.md) — flujo local, GitHub, hot reload.
- [`docs/docker.md`](docs/docker.md) — Compose, volúmenes, imagen, PG 18.
- [`solicitudes/`](src/main/java/com/sabore/solicitudes/) — alta de locales (`/locales/solicitudes`, media de producto).
