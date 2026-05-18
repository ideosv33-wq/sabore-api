# Desarrollo local

Flujo recomendado para iterar en código **sin** reconstruir la imagen Docker en cada cambio: PostgreSQL en Compose y la API en el host con **Spring Boot DevTools** (reinicio automático al recompilar).

## Requisitos

- **Java 25** y el Maven Wrapper: `./mvnw`.
- **Docker** (opcional pero habitual): solo para `sabore-db`, o Postgres instalado en el host con las mismas credenciales que [`.env.example`](../.env.example).

## Recarga rápida (hot reload)

El proyecto incluye **spring-boot-devtools**. Tras un cambio en código Java, recompila (el IDE al guardar, o `./mvnw compile`) y DevTools **reinicia** la aplicación en unos segundos si la ejecutas con:

```bash
export JWT_SECRET=dev-only-change-me-use-a-long-random-string
./mvnw spring-boot:run
```

No es hot swap byte a byte de la JVM: cambios en firmas de métodos, campos nuevos o dependencias en `pom.xml` suelen requerir un reinicio completo (DevTools lo hace solo cuando detecta cambios en el classpath).

**IntelliJ IDEA:** *Settings → Build, Execution, Deployment → Compiler → Build project automatically* y, en el registro avanzado, `compiler.automake.allow.when.app.running=true`, para que al guardar se recompile y DevTools reinicie.

DevTools **no** se empaqueta en el JAR de Docker (`excludeDevtools` en el plugin Maven).

## Base de datos con Docker (sin la app en contenedor)

1. Copia el entorno si aún no lo tienes: `cp .env.example .env`
2. Levanta solo Postgres:

   ```bash
   docker compose -f docker-compose.dev.yml up -d
   ```

   Equivalente con el compose principal: `docker compose up sabore-db -d`.

3. La app en el host usa por defecto `jdbc:postgresql://localhost:5432/sabore` ([`application.properties`](../src/main/resources/application.properties)). **No** exportes `SPRING_DATASOURCE_URL` con host `sabore-db` al correr fuera de Docker; ese hostname solo existe dentro de la red Compose.

4. Arranca la API (véase sección anterior).

Para parar solo la base: `docker compose -f docker-compose.dev.yml down` (añade `-v` solo si quieres borrar el volumen `sabore-db-data`).

## Imágenes subidas en local

En Docker la ruta por defecto es `/data/uploads/images`. En el host conviene un directorio escribible, por ejemplo:

```bash
mkdir -p .local/uploads/images
export APP_STORAGE_IMAGES_DIRECTORY="$PWD/.local/uploads/images"
```

El directorio `.local/` está en `.gitignore`.

## Secreto JWT

La aplicación exige un secreto de firma JWT no vacío:

```bash
export JWT_SECRET=dev-only-change-me-use-a-long-random-string
```

También puedes cargar valores desde un `.env` si tu herramienta lo permite (no uses `SPRING_DATASOURCE_URL=sabore-db` para ejecución en host).

## Comandos

Tests (H2 en memoria, sin Postgres):

```bash
./mvnw test
```

Aplicación con recarga:

```bash
JWT_SECRET=dev-only-change-me-use-a-long-random-string ./mvnw spring-boot:run
```

## Pila completa en Docker

Para validar el JAR empaquetado y el `Dockerfile`, usa el compose principal: [Docker](docker.md) (`docker compose up --build`). Resérvalo para smoke tests de imagen, no para el bucle diario de código.

## Más lectura

- [API y OpenAPI](api.md) — Swagger, JWT, usuarios.
- [Docker](docker.md) — variables, puertos, volúmenes.
