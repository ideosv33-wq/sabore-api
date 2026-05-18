# Docker

Ejecuta la aplicación Spring Boot y PostgreSQL con Docker Compose.

## Requisitos

- Docker Engine y Docker Compose v2
- Copia de las variables de entorno (ver abajo)

## Configuración

1. Copia el archivo de entorno de ejemplo y ajusta valores:

   ```bash
   cp .env.example .env
   ```

2. **Secretos:** no subas nunca `.env`. En producción, define un `POSTGRES_PASSWORD` fuerte y un `JWT_SECRET` largo y aleatorio (por ejemplo `openssl rand -hex 32`). La app lo lee como `app.jwt.secret` y lo usa para firmar **tokens de acceso JWT** (HS256).

3. **CORS:** los orígenes permitidos por defecto son `http://localhost:5173` y `http://localhost:3000`. Sobrescribe con la variable de entorno `APP_CORS_ALLOWED_ORIGINS` (URLs separadas por comas) si tu SPA usa otro origen.

4. Compilar y levantar servicios:

   ```bash
   docker compose up --build
   ```

5. La API escucha en **8080** (mapeo del host al puerto 8080 del contenedor). PostgreSQL queda expuesto en **5432** en el host. Los servicios de Compose se llaman **`sabore-app`** (API) y **`sabore-db`** (PostgreSQL); los contenedores usan los mismos nombres, de modo que el host JDBC dentro de la red es `sabore-db` (véase `SPRING_DATASOURCE_URL` en `.env.example`). El proyecto Compose se llama **`sabore`** (`name` en `docker-compose.yml`), la red **`sabore-net`**, los volúmenes **`sabore-db-data`** y **`sabore-app-uploads`**, y la imagen construida queda etiquetada **`sabore-app:latest`** (sin prefijo del directorio del repo).

Para Swagger UI, JSON OpenAPI, uso del JWT y rutas (`/usuarios`, `/login`), ver [API y OpenAPI](api.md).

## Desarrollo sin reconstruir la imagen

Para iterar en código Java, levanta solo Postgres y ejecuta la API en el host con DevTools (reinicio automático al recompilar). No uses `docker compose up --build` en ese bucle.

```bash
docker compose -f docker-compose.dev.yml up -d
JWT_SECRET=dev-only-change-me-use-a-long-random-string ./mvnw spring-boot:run
```

Guía completa: [Desarrollo local](development.md).

## Parar y datos

- Parar contenedores: `Ctrl+C` o `docker compose down`
- Eliminar contenedores **y** el volumen de datos (borra los datos de PostgreSQL):

  ```bash
  docker compose down -v
  ```

### PostgreSQL 18 y el volumen `sabore-db-data`

Desde `postgres:18`, la imagen oficial guarda los datos bajo `/var/lib/postgresql/<major>/docker`, no en `/var/lib/postgresql/data`. El compose monta el volumen en `/var/lib/postgresql` ([issue docker-library/postgres#1259](https://github.com/docker-library/postgres/pull/1259)).

Si al arrancar ves un error sobre datos en `/var/lib/postgresql/data` con un volumen antiguo (p. ej. creado con PG 16/17 o un mount antiguo), en **desarrollo** lo habitual es recrear el volumen:

```bash
docker compose down -v
docker compose up --build
```

Eso borra la BD local del volumen nombrado `sabore-db-data`. En producción hay que migrar con `pg_upgrade` o restaurar desde backup; no uses `down -v` si necesitas conservar datos.

## Puertos

| Servicio    | Puerto host | Puerto contenedor |
|-----------|-----------|----------------|
| Spring app | 8080      | 8080           |
| PostgreSQL | 5432      | 5432           |

## Solo construir la imagen

```bash
docker build -t sabore-app:local .
```

El `Dockerfile` usa compilación multi-etapa: las dependencias Maven se resuelven en una capa aparte (cacheable cuando `pom.xml` no cambia) antes de compilar fuentes.

## Versiones de imagen

- **Aplicación:** `eclipse-temurin:25-jdk-alpine` (build) y `eclipse-temurin:25-jre-alpine` (runtime). Variante **Alpine** para reducir la superficie de ataque del SO frente a las imágenes Ubuntu. **JDK 25** es una versión **LTS** (GA septiembre 2025; véase la [hoja de ruta de soporte Java SE](https://www.oracle.com/java/technologies/java-se-support-roadmap.html)); las etiquetas sin pin siguen el último parche de esa línea.
- **Spring Boot (4.x):** Spring **no** etiqueta las versiones de Boot como “LTS” como el JDK. Las versiones mayores siguen la [política de soporte Spring](https://spring.io/support-policy) (ventana de soporte OSS por mayor; la **última minor** de una mayor puede tener soporte comercial extendido). Esta plantilla sigue la línea **4.x** actual.
- **Base de datos:** `postgres:18-alpine`. PostgreSQL no usa etiqueta “LTS”: cada versión mayor tiene soporte un tiempo fijo (típicamente cinco años); **18** es la línea mayor actual (véase [versionado PostgreSQL](https://www.postgresql.org/support/versioning/)).

## Imagen en ejecución

La etapa de runtime usa **Eclipse Temurin 25 JRE** y ejecuta la aplicación como usuario no root.
