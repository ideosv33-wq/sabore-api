# Docker

Infraestructura para empaquetar y ejecutar Sabore API. Esta guía cubre **qué hace cada archivo** de Docker y **cómo operarlos**. Para el bucle diario sin reconstruir imagen, ver [`development.md`](development.md).

## Archivos involucrados

| Archivo                                                  | Rol                                                                                                  |
|----------------------------------------------------------|------------------------------------------------------------------------------------------------------|
| [`Dockerfile`](../Dockerfile)                            | Build multi-etapa: capa de dependencias Maven + capa JRE de runtime con usuario `spring` (no root).  |
| [`docker-entrypoint.sh`](../docker-entrypoint.sh)        | Crea `APP_STORAGE_IMAGES_DIRECTORY` (default `/data/uploads/images`), ajusta permisos y exec a `java`. |
| [`docker-compose.yml`](../docker-compose.yml)            | Pila completa: `sabore-app` + `sabore-db` (PG 18) + `caddy` (profile `prod`). Red `sabore-net`, volúmenes `sabore-db-data`, `sabore-app-uploads`, `sabore-caddy-data`, `sabore-caddy-config`. |
| [`Caddyfile`](../Caddyfile)                              | Config del reverse proxy Caddy: TLS automático (Let's Encrypt) + headers de seguridad + rate limiting de login + `reverse_proxy` a `sabore-app:8080`. Solo prod. |
| [`caddy.Dockerfile`](../caddy.Dockerfile)                | Imagen custom de Caddy (`xcaddy` + plugin `caddy-ratelimit`, que no viene en la oficial). Solo prod. |
| [`docker-compose.dev.yml`](../docker-compose.dev.yml)    | Solo `sabore-db` para correr la app desde el host con DevTools.                                       |
| [`.env.example`](../.env.example)                        | Plantilla **única** + catálogo de variables (`POSTGRES_*`, `SPRING_*`, `APP_*`). `cp .env.example .env` y ajustar por entorno (comentarios `[PROD]`). |
| [`.env.test`](../.env.test)                              | Valores fake para **tests/CI** (commiteado; spring-dotenv en Maven Surefire).                        |
| [`.dockerignore`](../.dockerignore)                      | Excluye `target/`, `.env`, etc. del contexto de build.                                                |

Proyecto Compose: `name: sabore`. Los servicios principales son `sabore-app`, `sabore-db` y `sabore-mailpit`; por lo que dentro de la red Compose el host JDBC es **`sabore-db`**, el SMTP de desarrollo es **`sabore-mailpit:1025`** y desde el host se accede por **`localhost`**.

## Pila completa

```bash
cp .env.example .env                  # APP_JWT_SECRET, credenciales BD, mailpit, integraciones
docker compose up --build             # construir + arrancar API, BD y Mailpit
docker compose up --build -d          # en segundo plano
docker compose logs -f sabore-app     # logs de la app
docker compose logs -f sabore-db      # logs de la BD
```

Parar:

```bash
docker compose down --remove-orphans      # conserva volúmenes (datos PG) y limpia servicios renombrados
docker compose down -v --remove-orphans   # borra volúmenes y limpia servicios renombrados (reset local)
```

Si se renombra un servicio en `docker-compose.yml`, por ejemplo de `mailpit` a `sabore-mailpit`, `--remove-orphans` evita que quede listado un contenedor viejo detenido del mismo proyecto Compose.

Verificar SMTP cargado en la app:

```bash
docker exec sabore-app sh -c "printenv | grep -E '^(SPRING_MAIL_HOST|SPRING_MAIL_PORT|SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH|SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE)='"
```

El valor esperado en desarrollo con la pila completa es `SPRING_MAIL_HOST=sabore-mailpit` y `SPRING_MAIL_PORT=1025`. Si aparece `SPRING_MAIL_HOST=mailpit`, el `.env` local quedó con un valor anterior; actualizarlo y recrear la pila.

Reconstruir solo la app sin tocar la BD:

```bash
docker compose build sabore-app
docker compose up -d sabore-app
```

## Build multi-etapa ([`Dockerfile`](../Dockerfile))

1. **builder** (`eclipse-temurin:25-jdk-alpine`): copia `mvnw`, `.mvn/`, `pom.xml`, resuelve dependencias en una capa cacheable, después copia `src/` y compila con `./mvnw -B -ntp package -DskipTests`. El artefacto final es `target/app.jar` (por `<finalName>app</finalName>` en [`pom.xml`](../pom.xml)).
2. **runtime** (`eclipse-temurin:25-jre-alpine`): crea usuario `spring` (uid 1001), copia `app.jar` y `docker-entrypoint.sh`. `ENTRYPOINT` corre el script.

Imagen final etiquetada `sabore-app:latest` (sin prefijo del repo). Para construir suelta:

```bash
docker build -t sabore-app:local .
```

### Entrypoint ([`docker-entrypoint.sh`](../docker-entrypoint.sh))

Antes de `exec java`, el script (como root) crea `APP_STORAGE_IMAGES_DIRECTORY` y se asegura de que sea escribible por `spring:spring`. Esto resuelve el caso típico de volúmenes nombrados que aparecen montados como root. Después salta a `spring` con `su-exec`.

## Variables de entorno

Todas vienen de [`.env`](../.env.example). Las que llegan al runtime de la app:

| Variable                          | Uso                                                                  |
|-----------------------------------|----------------------------------------------------------------------|
| `POSTGRES_USER` / `POSTGRES_PASSWORD` / `POSTGRES_DB` | Inicialización del contenedor `sabore-db`.       |
| `SPRING_DATASOURCE_URL`           | JDBC de la app. En Compose: `jdbc:postgresql://sabore-db:5432/sabore`. |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | Credenciales JDBC.                              |
| `SPRING_JPA_HIBERNATE_DDL_AUTO`   | Comportamiento del esquema Hibernate. **`validate`** (el esquema lo gestiona Flyway; ver [Migraciones](#migraciones-de-base-de-datos-flyway)). |
| `SPRINGDOC_API_DOCS_ENABLED` / `SPRINGDOC_SWAGGER_UI_ENABLED` | OpenAPI JSON y Swagger UI.                                    |
| `APP_BASE_URL`                    | URL pública de la API (URLs absolutas en respuestas de local).        |
| `APP_JWT_SECRET`                  | Secreto HS256 (no vacío). En deploy: `openssl rand -hex 32`.          |
| `APP_CORS_ALLOWED_ORIGINS`        | CSV de orígenes navegador para CORS.                                  |
| `APP_CORS_ALLOWED_ORIGIN_PATTERNS`| Patrones CORS con comodines.                                          |
| `APP_STORAGE_IMAGES_DIRECTORY`    | Ruta de uploads (`/data/uploads/images`; volumen `sabore-app-uploads`). |
| `APP_ADMIN_EMAIL` / `APP_ADMIN_INITIAL_PASSWORD` | Seed del administrador id=1 al arrancar con BD vacía.  |
| `APP_MAIL_USERNAME` / `APP_MAIL_PASSWORD` | Credenciales SMTP.                                            |
| `APP_TOMTOM_API_KEY`              | Clave TomTom Routing API.                                             |
| `APP_MERCADOPAGO_ACCESS_TOKEN`    | Token backend Mercado Pago (sandbox `TEST-...`).                      |
| `APP_MERCADOPAGO_BACK_URL_BASE`   | URL base para back_urls de Checkout Pro.                              |

Catálogo completo (Spring, JPA, mail, multipart, etc.) en [`.env.example`](../.env.example). [`application.properties`](../src/main/resources/application.properties) solo enlaza `${VAR}`; no hay perfiles Spring separados.

## Redes, puertos y volúmenes

| Recurso                | Nombre                  | Propósito                                          |
|------------------------|-------------------------|----------------------------------------------------|
| Red                    | `sabore-net`            | Bridge para `sabore-app` ↔ `sabore-db`.            |
| Volumen BD             | `sabore-db-data`        | Datos persistentes de PostgreSQL.                  |
| Volumen uploads        | `sabore-app-uploads`    | Fotos de clientes (`APP_STORAGE_IMAGES_DIRECTORY`). |
| Puerto API host        | `127.0.0.1:8080:8080`   | <http://localhost:8080> (solo loopback; en prod NO expuesto a internet — ver [Caddy](#reverse-proxy-tls-caddy)). |
| Puerto BD host         | `5432:5432`             | `psql -h localhost -p 5432 -U sabore_db sabore`    |
| Puertos Caddy host     | `80:80` / `443:443`     | Solo prod (profile `prod`): TLS público de `https://api.saborefood.com`. |
| Volumen Caddy datos    | `sabore-caddy-data`     | Certificados ACME (persisten entre reinicios).     |

## Migraciones de base de datos (Flyway)

El esquema se versiona con **Flyway** en [`src/main/resources/db/migration`](../src/main/resources/db/migration) (`V1__baseline.sql`, `V2__...`, etc.). Al arrancar, Spring Boot ejecuta Flyway **automáticamente antes que Hibernate**; luego Hibernate corre en modo `validate` y solo verifica que el esquema coincida con las entidades (no lo altera). Ya no se usa `ddl-auto=update`: el esquema no cambia solo en cada arranque, queda con historial versionado y es auditable.

- **BD vacía** (primer deploy): Flyway crea el esquema ejecutando `V1__baseline.sql` y las migraciones siguientes.
- **BD preexistente** creada antes con `ddl-auto=update`: `spring.flyway.baseline-on-migrate=true` marca el esquema en la versión 1 sin re-ejecutar `V1`, y aplica solo las migraciones posteriores.
- **Nuevos cambios de esquema**: agregar un archivo `Vn__descripcion.sql` (nunca editar una migración ya aplicada). El baseline se puede regenerar desde las entidades con `./mvnw -B -ntp test -Dtest=SchemaBaselineGenerator -Djacoco.skip=true` (revisar `target/baseline-generado.sql`).

**Si una migración falla al arrancar**, la app no levanta (falla rápido). El registro de migraciones vive en la tabla `flyway_schema_history`; una fila con `success = false` marca la migración fallida. Para recuperarse: corregir el SQL de la migración (o restaurar backup del volumen `sabore-db-data`), limpiar la fila fallida (`flyway repair` o borrando la fila) y reintentar el arranque. Los tests corren sobre H2 con `spring.flyway.enabled=false` (el esquema de test lo crea Hibernate con `create-drop`); las migraciones se validan contra PostgreSQL real.

## Health, monitoreo y memoria (Actuator)

La app expone **Spring Boot Actuator** con una superficie mínima (`management.endpoints.web.exposure.include=health,info`; overridable con `MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE`). No se exponen públicamente endpoints sensibles (`env`, `beans`, `metrics`, `mappings`, ...).

| Endpoint            | Acceso                     | Uso                                                              |
|---------------------|----------------------------|-----------------------------------------------------------------|
| `/actuator/health`  | **Público**                | Liveness. Responde `{"status":"UP"}` (sin detalles internos; `show-details=never`). Lo consume el healthcheck de Docker. |
| `/actuator/info`    | Sólo rol **ADMINISTRADOR** | Datos básicos (`info.app.name`). Requiere `Authorization: Bearer` de un admin. |

La restricción por rol la aplica `RolAdministradorAuthorizationManager` en [`SecurityConfig`](../src/main/java/com/sabore/config/security/SecurityConfig.java) (los endpoints de Actuator no pasan por `@AutorizadoPara`). El indicador de salud de **mail se excluye** (`management.health.mail.enabled=false`): un blip del SMTP no debe marcar el contenedor como unhealthy y reiniciarlo.

```bash
curl http://localhost:8080/actuator/health          # {"status":"UP"} (público)
curl http://localhost:8080/actuator/info            # 401 sin token
curl -H "Authorization: Bearer <token-admin>" http://localhost:8080/actuator/info
```

### Healthcheck y límites de memoria del contenedor

El servicio `sabore-app` en [`docker-compose.yml`](../docker-compose.yml) tiene:

- **Healthcheck** contra `/actuator/health` (`wget` de busybox, incluido en la imagen Alpine), con `start_period: 60s` para el warm-up de Spring Boot + Flyway.
- **`mem_limit: 2g` / `mem_reservation: 1g`**: acota la RAM del contenedor (VPS de 8 GB; deja margen para `sabore-db` y `mailpit`). Ajustar según el VPS de destino.
- El [`docker-entrypoint.sh`](../docker-entrypoint.sh) lanza la JVM con `-XX:MaxRAMPercentage=75.0` (heap ≈ 75% del `mem_limit`, ~1.5 GB), overridable con la variable `JAVA_MEM_OPTS`. Evita que la JVM sobreestime la RAM disponible y sea OOM-killed.

```bash
docker inspect --format '{{json .State.Health}}' sabore-app   # estado del healthcheck
docker stats sabore-app                                        # uso de memoria vs. mem_limit
```

## Reverse proxy TLS (Caddy)

En producción la API **no** se expone en HTTP plano. Delante de `sabore-app` corre **Caddy** ([`caddy:2-alpine`](../Caddyfile)) como reverse proxy: termina TLS, obtiene y **renueva automáticamente** el certificado de Let's Encrypt, agrega HSTS y proxea a `sabore-app:8080` por la red interna `sabore-net`.

- **Solo prod**: el servicio `caddy` está bajo el profile `prod`, así que `docker compose up` en dev **no** lo levanta (no intenta sacar certificado). La API en dev se sigue accediendo por `http://localhost:8080`.
- **App no expuesta**: `sabore-app` publica el puerto solo en loopback (`127.0.0.1:8080:8080`). Desde internet la API es alcanzable **únicamente** vía Caddy (`443`); el healthcheck de Docker sigue funcionando porque corre dentro del contenedor. Caddy llega a la app por DNS interno (`sabore-app:8080`), no por el puerto del host.
- **WebSocket**: `reverse_proxy` hace el upgrade de WebSocket automáticamente, por lo que el endpoint STOMP `/ws` funciona sin config extra.
- **Headers**: Caddy agrega `Strict-Transport-Security` (HSTS) — que Spring no emite al correr sobre HTTP detrás del proxy — y `Referrer-Policy`. `X-Content-Type-Options` y `X-Frame-Options` los sigue seteando la app ([`SecurityConfig`](../src/main/java/com/sabore/config/security/SecurityConfig.java)); no se duplican en Caddy.
- **`/actuator/**`**: la restricción por rol se deja **solo en la app** (`RolAdministradorAuthorizationManager`); no se replica en Caddy para no duplicar la regla en dos lugares. `/actuator/health` sigue público (lo necesita el healthcheck).
- **Rate limiting de login** (ALTO-8): Caddy limita por IP los intentos a `/login`, `/login-local`, `/login-admin` (ver [Rate limiting](#rate-limiting-de-login-alto-8)).

### Puesta en marcha en el VPS (una vez)

1. **DNS (Cloudflare)**: crear un registro `A` de `api.saborefood.com` → IP del VPS en modo **"DNS only" (nube gris)**, **no** "Proxied" (nube naranja). Si Cloudflare proxea el subdominio, termina el TLS él mismo y el challenge ACME de Caddy (HTTP-01 / TLS-ALPN) falla. Alternativa: dejarlo proxied y usar la TLS de Cloudflare, pero entonces Caddy no debe gestionar el certificado (config distinta a la de este `Caddyfile`).
2. **Firewall**: abrir los puertos `80` y `443` (Let's Encrypt valida por HTTP-01/TLS-ALPN y sirve el tráfico HTTPS).
3. **`.env`**: setear `CADDY_DOMAIN=api.saborefood.com` y `CADDY_ACME_EMAIL=<email>` (ver [`.env.example`](../.env.example)). Ajustar también al esquema HTTPS: `APP_BASE_URL=https://api.saborefood.com`, `APP_MERCADOPAGO_BACK_URL_BASE=https://api.saborefood.com` y `APP_CORS_ALLOWED_ORIGINS` con el/los origen(es) HTTPS del front.
4. **Construir y levantar Caddy** (imagen custom con el plugin de rate limiting; el deploy automatizado toca solo `sabore-app`, así que Caddy se construye y arranca a mano una vez):

   ```bash
   cd "$VPS_PATH"
   docker compose --profile prod build sabore-caddy   # xcaddy + plugin caddy-ratelimit (solo el servicio sabore-caddy)
   docker compose --profile prod up -d sabore-caddy    # o: COMPOSE_PROFILES=prod docker compose up -d
   docker compose logs -f sabore-caddy                 # ver la emisión del certificado ACME
   ```

El `deploy.yml` sincroniza `docker-compose.yml`, el `Caddyfile` y `caddy.Dockerfile` al VPS en cada push. **Ojo**: cambiar el `Caddyfile` o el `caddy.Dockerfile` en git los copia al VPS pero **no** recrea Caddy (el deploy solo recrea `sabore-app`). Aplicar los cambios a mano: `docker compose --profile prod up -d sabore-caddy` (o `docker exec sabore-caddy caddy reload --config /etc/caddy/Caddyfile` para recargar solo el Caddyfile sin downtime; si cambió el `caddy.Dockerfile`, `build sabore-caddy` antes).

### Rate limiting de login (ALTO-8)

Caddy limita **por IP de cliente** los intentos a `/login`, `/login-local` y `/login-admin` para frenar fuerza bruta y *password spraying*. Al superar el umbral, responde **HTTP 429** sin llegar a la app; es una ventana deslizante (bloqueo **temporal**, no permanente ni por cuenta, evitando un vector de DoS contra un usuario legítimo). Se implementa con el plugin [`caddy-ratelimit`](https://github.com/mholt/caddy-ratelimit) (por eso la imagen custom de [`caddy.Dockerfile`](../caddy.Dockerfile)).

| Variable                  | Default | Uso                                                      |
|---------------------------|---------|----------------------------------------------------------|
| `CADDY_LOGIN_RATE_EVENTS` | `60`    | Intentos permitidos por IP dentro de la ventana.         |
| `CADDY_LOGIN_RATE_WINDOW` | `1m`    | Tamaño de la ventana deslizante.                         |

El default de **60/min por IP** es deliberadamente generoso porque es un servicio abierto al público: muchos usuarios legítimos pueden compartir la misma IP (NAT de oficinas, carriers móviles, WiFi público) y un umbral bajo los bloquearía en falso. Aun así, un brute-force / *password spraying* necesita cientos o miles de intentos por minuto para ser útil, así que 60/min lo deja inviable (más con bcrypt y el flag `EstadoUsuario.BLOQUEADO`).

Se ajustan en el `.env` del VPS (tras cambiarlas: `docker compose --profile prod up -d sabore-caddy`). La `key` del límite es `{remote_host}` (la IP real del cliente), lo que **exige** que el subdominio esté en Cloudflare *"DNS only"*: si estuviera *proxied*, todas las requests llegarían con IP de Cloudflare y el límite se aplicaría de forma global en vez de por cliente.

> **Nota**: el límite cuenta *todas* las requests a esos paths (no distingue login exitoso de fallido, porque el proxy no ve el resultado). Es más coarse que un lockout por intentos fallidos, pero suficiente para cortar automatización abusiva antes de que toque la app.

## PostgreSQL 18 y montaje del volumen

Desde `postgres:18`, los datos viven bajo `/var/lib/postgresql/<major>/docker`, no en `/var/lib/postgresql/data`. Por eso el compose monta `sabore-db-data` en `/var/lib/postgresql` ([docker-library/postgres#1259](https://github.com/docker-library/postgres/pull/1259)).

Si arrancas con un volumen creado por PG 16/17 o un mount antiguo verás un error de inicialización. En **desarrollo** se recrea:

```bash
docker compose down -v
docker compose up --build
```

En **producción** usa `pg_upgrade` o restaura desde backup; nunca `down -v` con datos vivos.

## Versiones de imagen

- **App build / runtime:** `eclipse-temurin:25-jdk-alpine` / `eclipse-temurin:25-jre-alpine`. JDK 25 es LTS (GA septiembre 2025, [hoja de ruta Java SE](https://www.oracle.com/java/technologies/java-se-support-roadmap.html)). Variantes Alpine para menor superficie de SO.
- **Spring Boot:** línea **4.x**. La política de soporte sigue [spring.io/support-policy](https://spring.io/support-policy); Spring no etiqueta versiones como "LTS".
- **PostgreSQL:** `postgres:18-alpine`. Cada mayor de PG tiene soporte ~5 años ([versionado PostgreSQL](https://www.postgresql.org/support/versioning/)).

## CI/CD y deploy automatizado al VPS

Dos workflows de GitHub Actions:

| Workflow | Dispara | Hace |
|----------|---------|------|
| [`ci.yml`](../.github/workflows/ci.yml)         | Pull request a `main` (+ manual) | Tests y empaquetado (`./mvnw -B -ntp package`). Gate de los PRs. |
| [`deploy.yml`](../.github/workflows/deploy.yml) | Push a `prod` (+ manual)         | **verify** (tests) → **build-and-push** (imagen a GHCR) → **scan** (Trivy) → **deploy** (SSH al VPS). |

**Continuous deployment**: cada push a `prod` que pase los tests se despliega solo al VPS.

### Flujo de `deploy.yml`

1. **verify** — corre la suite de tests. Si falla, no se publica ni despliega nada.
2. **build-and-push** — construye la imagen con el [`Dockerfile`](../Dockerfile) y la publica en **GitHub Container Registry** (`ghcr.io/<owner>/<repo>`) con dos tags: `:<sha>` (inmutable, para rollback) y `:latest`. Auth con el `GITHUB_TOKEN` del propio workflow (sin secrets extra).
3. **scan** — escanea la imagen publicada con **Trivy** y **falla el pipeline ante CVEs `CRITICAL` con fix disponible** (`ignore-unfixed: true` evita bloquear por CVEs del SO sin parche). Trivy inspecciona tanto los paquetes del SO como las dependencias Java empaquetadas en `app.jar` (Mercado Pago SDK, Firebase Admin, iText, etc.), por lo que cubre el escaneo de dependencias sin necesitar el OWASP Dependency-Check Maven Plugin (evaluado y descartado: requiere descargar la NVD con API key y ralentiza mucho el build).
4. **deploy** — entra por SSH al VPS, sincroniza `docker-compose.yml`, el `Caddyfile` y `caddy.Dockerfile`, hace `docker compose pull` + `up -d` de `sabore-app` con `SABORE_IMAGE=ghcr.io/<owner>/<repo>:<sha>` y espera a que el healthcheck del contenedor marque `healthy` (si no, el job falla y quedan los logs). El deploy **no** recrea `caddy` (servicio de infra que se levanta una vez; ver [Reverse proxy TLS](#reverse-proxy-tls-caddy)).

### Secrets requeridos en GitHub

Cargar en **Settings → Environments → `sabore-ovh`** (el environment referenciado por `deploy.yml`, que además permite exigir reviewers antes de desplegar):

| Secret         | Descripción                                                        |
|----------------|--------------------------------------------------------------------|
| `VPS_HOST`     | Host/IP del VPS.                                                    |
| `VPS_USER`     | Usuario SSH con permiso para correr `docker compose`.              |
| `VPS_SSH_KEY`  | Clave **privada** SSH (la pública va en `~/.ssh/authorized_keys` del VPS). |
| `VPS_PORT`     | (Opcional) Puerto SSH; default `22`.                               |
| `VPS_PATH`     | Directorio del VPS donde viven `.env` y `docker-compose.yml`.      |

`GITHUB_TOKEN` es automático (no se crea a mano); da push/pull a GHCR dentro del mismo repo.

**Solo estos `VPS_*` van a GitHub.** Los secretos de la app (`APP_MAIL_*`, `APP_MERCADOPAGO_*`, `APP_TOMTOM_*`, etc.) **no** se guardan en GitHub: viven en el `.env` del VPS (el deploy no inyecta config de la app, solo hace `pull`/`up`). No cargar app-secrets como *Variables* de Actions (son texto plano, visibles para colaboradores).

### Requisitos del VPS

- Docker + Compose v2 instalados.
- En `VPS_PATH`: el `.env` de producción (valores reales; **nunca** en git) y el `docker-compose.yml` (lo sincroniza el deploy; en el primer deploy, copiarlo a mano o dejar que el workflow lo suba).
  - Generar ese `.env` desde la plantilla única: `cp .env.example .env` y ajustar los valores marcados `[PROD]` en los comentarios (secretos fuertes, dominio HTTPS, token productivo de MP, `validate`, CORS del front, SMTP real, `SPRINGDOC_*_ENABLED=false`).
- Si el paquete de GHCR es **privado**, el workflow hace `docker login ghcr.io` en el VPS con el `GITHUB_TOKEN` en cada deploy; si es **público**, no hace falta login para el `pull`.
- El `.env` debe tener `SPRING_JPA_HIBERNATE_DDL_AUTO=validate` (ver [Migraciones](#migraciones-de-base-de-datos-flyway)).
- **Reverse proxy TLS (Caddy):** DNS `A` de `api.saborefood.com` → IP del VPS, puertos `80`/`443` abiertos, `CADDY_*` en el `.env`, y construir+levantar Caddy una vez con `docker compose --profile prod build caddy && docker compose --profile prod up -d caddy` (imagen custom con rate limiting; ver [Reverse proxy TLS](#reverse-proxy-tls-caddy)). El `.env` prod debe usar el esquema HTTPS (`APP_BASE_URL`, `APP_MERCADOPAGO_BACK_URL_BASE`, `APP_CORS_ALLOWED_ORIGINS`).
- **Credencial de Firebase (push FCM):** el JSON de la cuenta de servicio (clave privada, server-side; **nunca** a git ni al frontend) no se hornea en la imagen. Dejarlo en el VPS en `VPS_PATH/secrets/firebase-service-account.json` (montado por `docker-compose.yml` como `/run/secrets`, solo lectura) y en el `.env` poner `APP_FIREBASE_ENABLED=true` + `APP_FIREBASE_CREDENTIALS_PATH=/run/secrets/firebase-service-account.json`. Con `APP_FIREBASE_ENABLED=true` y credencial faltante/inválida la app **falla al arrancar** (fail-fast). Para rotar: reemplazar el archivo y reiniciar `sabore-app`. En dev, `APP_FIREBASE_ENABLED=false` arranca sin push (ver `.env.example`).

### Rollback

Los tags `:<sha>` son inmutables, así que revertir es re-desplegar un SHA anterior:

- **Desde GitHub** (recomendado): Actions → *Deploy* → *Run workflow* seleccionando el commit anterior (el job re-publica/despliega ese SHA). O `git revert` del commit problemático y push a `prod` (dispara un deploy limpio).
- **Manual en el VPS** (más rápido ante incidente): apuntar al SHA previo y recrear el contenedor:

  ```bash
  cd "$VPS_PATH"
  SABORE_IMAGE=ghcr.io/<owner>/<repo>:<sha-anterior> docker compose up -d sabore-app
  docker inspect --format '{{.State.Health.Status}}' sabore-app
  ```

Las imágenes por SHA quedan en el VPS (el deploy solo hace `docker image prune -f` de capas colgantes); limpiarlas periódicamente con `docker image prune -a` si el disco aprieta, conservando algunos SHAs recientes para rollback.

## Producción (resumen)

El día a día en local **no cambia** (`docker compose up`, `docker-compose.dev.yml`, `./mvnw spring-boot:run`). En deploy: el pipeline de [CI/CD](#cicd-y-deploy-automatizado-al-vps) publica y despliega; el VPS mantiene su `.env` con valores de producción (URLs, CORS, secretos); imagen como usuario `spring` (uid 1001); secretos fuera de git; backups del volumen `sabore-db-data` antes de actualizar versión mayor de PG.
