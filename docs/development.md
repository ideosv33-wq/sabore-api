# Desarrollo local

Guía para humanos que iteran código en el host con la base de datos en Docker. Convenciones de código en [`conventions.md`](conventions.md). Pila completa Docker en [`docker.md`](docker.md).

## Requisitos

- **Java 25** y el wrapper Maven (`./mvnw`; no asumas un `mvn` global).
- **Docker** + **Docker Compose v2** (recomendado para PostgreSQL).
- Archivo `.env`: `cp .env.example .env`.

## Bucle de desarrollo (DevTools)

El proyecto incluye `spring-boot-devtools` ([`pom.xml`](../pom.xml)): tras un cambio en código Java, recompila (IDE al guardar o `./mvnw compile`) y la app **reinicia** sola en segundos.

```bash
docker compose -f docker-compose.dev.yml up -d            # solo Postgres
./mvnw spring-boot:run                                    # lee .env automáticamente (spring-dotenv)
```

Cuando la API corre **fuera** de Docker, JDBC va a `localhost:5432` ([`application.properties`](../src/main/resources/application.properties)). **No** exportes `SPRING_DATASOURCE_URL=jdbc:postgresql://sabore-db:5432/...` en el host: ese hostname solo existe dentro de la red Compose.

DevTools **no** entra al JAR de producción (`excludeDevtools` en el plugin Maven). No es hot swap byte a byte: cambios de firma, campos nuevos o dependencias en `pom.xml` siempre disparan reinicio completo.

### IntelliJ IDEA

- *Settings → Build, Execution, Deployment → Compiler → Build project automatically*.
- *Help → Find Action → Registry → `compiler.automake.allow.when.app.running=true`*.

Así, al guardar (`Ctrl+S`), IntelliJ recompila y DevTools reinicia.

## Imágenes subidas en local

Por defecto la app escribe en `/data/uploads/images` (ruta del contenedor). En el host usa un directorio escribible:

```bash
mkdir -p .local/uploads/images
export APP_STORAGE_IMAGES_DIRECTORY="$PWD/.local/uploads/images"
```

`.local/` está en [`.gitignore`](../.gitignore).

## Tests

```bash
./mvnw -B -ntp test
```

Mismo comando que CI ([`.github/workflows/ci.yml`](../.github/workflows/ci.yml)). Usan H2 en memoria ([`src/test/resources/application.properties`](../src/test/resources/application.properties)) y valores de app desde [`.env.test`](../.env.test) (spring-dotenv); **no** requieren Postgres ni variables en GitHub.

## Flujo de GitHub

- Trabaja en ramas cortas con prefijo por tipo, p. ej. `feat/clientes-foto`, `fix/login-403`.
- **Conventional Commits** en español. Plantilla activable con:

  ```bash
  git config commit.template .gitmessage
  ```

  Tipos válidos: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `chore`, `ci`, `build` (ver [`.gitmessage`](../.gitmessage)).

- **Antes de abrir PR:** `./mvnw -B -ntp test` debe pasar. Cualquier cambio de endpoint exige actualizar [`api.md`](api.md) en el mismo PR.
- CI corre `./mvnw -B -ntp package` en cada PR a `main` ([`ci.yml`](../.github/workflows/ci.yml); incluye tests y genera `target/app.jar`). PRs con CI rojo no se mergean.

## Variables de entorno

Catálogo oficial y **plantilla única** en [`.env.example`](../.env.example). La app carga `.env` al arrancar vía **spring-dotenv** (`./mvnw spring-boot:run` o Docker Compose `env_file`). Convención: un solo template del que se genera el `.env` activo (con secretos, siempre gitignored) ajustando los valores según el entorno. Los comentarios marcan con `[PROD]` qué cambiar para producción.

- **Desarrollo:** `cp .env.example .env` — sirve casi tal cual (HTTP local, mailpit, `validate`); ajustar `APP_JWT_SECRET`, mail, TomTom, etc.
- **Tests / CI:** [`.env.test`](../.env.test) (commiteado, valores fake); Maven Surefire apunta a ese archivo por nombre (no se copia a `.env`).
- **Producción (VPS):** `cp .env.example .env` y ajustar los valores `[PROD]`: URLs HTTPS, `validate`, secretos fuertes, CORS del front, SMTP real y `SPRINGDOC_*_ENABLED=false`.

`APP_JWT_SECRET` debe estar definido y no vacío. En prod: `openssl rand -hex 32`.

## Datos de prueba (seed vía endpoints)

Guía completa: **[seed/seed.md](seed/seed.md)** (qué se crea, uso, emails para copiar).

```bash
chmod +x seed.sh   # una vez
./seed.sh --email tu@gmail.com --env .env
```

En Windows, el modo rápido también está disponible como PowerShell nativo:

```powershell
.\seed.ps1 -Env .env -Quick -Email tu@gmail.com
```

Resumen: 4 clientes, 12 locales, 20 platos; contraseña común `Secret1!`; PostgreSQL solo vía `docker exec sabore-db` para códigos de verificación y bloqueo de cuentas.

## Más lectura

- [API y OpenAPI](api.md) — endpoints y JWT.
- [Docker](docker.md) — pila completa, variables y troubleshooting.
- [Convenciones](conventions.md) — arquitectura, naming, plantilla de módulo.
