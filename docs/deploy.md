# Deploy — Manual de puesta en marcha

Manual para poner **Sabore API** (Java 25 / Spring Boot 4 / PostgreSQL 18, en contenedores) a andar
en el VPS. Está pensado para seguirse **de arriba hacia abajo, una sola vez**. Cuando termines, cada
vez que publiques cambios en la rama `prod` el sistema **se despliega solo**.

---

## Cómo funciona (en una frase)

Preparás unos archivos en tu computadora, los copiás al VPS una sola vez y cargás unas claves en
GitHub. A partir de ahí, **cada `git push` a la rama `prod`** dispara automáticamente:

> tests → construir la imagen → publicarla en el registro de imágenes (GHCR) → escaneo de seguridad
> (Trivy) → copiarla al VPS por SSH y reiniciar la app.

Todo esto lo hace un flujo automático de **GitHub Actions**; no tenés que ejecutar nada a mano en
cada deploy.

## Qué necesitás antes de empezar

- Un **VPS** (OVH) con **Docker** y **Docker Compose v2** ya instalados, y acceso por **SSH**.
- El **dominio** `saborefood.com` administrado en **Cloudflare**.
- El proyecto **clonado en tu computadora** (vas a correr comandos desde la carpeta del repo).
- A mano: la **credencial de Firebase** (un archivo `.json`) y los **tokens de producción** de
  Mercado Pago, TomTom y del correo (SMTP).

## Convención: ¿dónde corro cada comando?

Cada bloque de comandos está marcado con **dónde** ejecutarlo:

- 🖥️ **En tu máquina** — en una terminal, parado en la carpeta del repo.
- ☁️ **En el VPS** — después de haber entrado por SSH.

> ⚠️ **Regla de oro:** todo lo que sean secretos y configuración (`.env`, credencial de Firebase) se
> prepara **en tu máquina primero** y recién después se copia al VPS. Nunca se editan directamente en
> el servidor.

---

# Parte 1 — Preparar los archivos (en tu máquina)

## Paso 1. Armar el archivo `.env`

El `.env` guarda todos los secretos y la configuración de producción. **Se prepara ahora, antes de
copiar nada al VPS.** El proyecto ya trae una plantilla comentada (`.env.example`).

🖥️ En tu máquina, desde la raíz del repo:

```bash
cp .env.example prod/.env     # partir de la plantilla; el archivo real va en prod/.env
openssl rand -hex 32          # genera un valor seguro para APP_JWT_SECRET (copialo al .env)
```

Abrí `prod/.env` con un editor de texto y completá **como mínimo** estos valores:

| Variable | Valor en producción |
|----------|---------------------|
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `validate` (el esquema lo maneja Flyway) |
| `POSTGRES_PASSWORD` / `SPRING_DATASOURCE_PASSWORD` | una contraseña fuerte y única (deben coincidir) |
| `APP_JWT_SECRET` | el valor que generó `openssl rand -hex 32` (no vacío, único) |
| `APP_BASE_URL` | `https://api.saborefood.com` |
| `APP_ADMIN_EMAIL` / `APP_ADMIN_INITIAL_PASSWORD` | admin real + contraseña fuerte (no `sabore`) |
| `APP_CORS_ALLOWED_ORIGINS` | dirección HTTPS del front (`https://sabore-web-mobile.vercel.app`) |
| `APP_CORS_ALLOWED_ORIGIN_PATTERNS` | vacío (sin localhost/LAN) |
| `SPRINGDOC_API_DOCS_ENABLED` / `SPRINGDOC_SWAGGER_UI_ENABLED` | `false` (no exponer la documentación) |
| `SPRING_MAIL_HOST` / `SPRING_MAIL_PORT` | `smtp.gmail.com` / `587` |
| `SPRING_MAIL_..._SMTP_AUTH` / `..._STARTTLS_ENABLE` | `true` / `true` |
| `APP_MAIL_USERNAME` / `APP_MAIL_PASSWORD` | casilla real + app-password |
| `APP_MERCADOPAGO_ACCESS_TOKEN` | token de producción (`APP_USR-...`) |
| `APP_MERCADOPAGO_BACK_URL_BASE` | `https://api.saborefood.com` (Mercado Pago exige HTTPS) |
| `APP_TOMTOM_API_KEY` | clave real |
| `CADDY_DOMAIN` / `CADDY_ACME_EMAIL` | `api.saborefood.com` / tu email (para avisos del certificado) |
| `APP_FIREBASE_ENABLED` | `true` |
| `APP_FIREBASE_CREDENTIALS_PATH` | `/run/secrets/firebase-service-account.json` |

El archivo trae muchas más variables, ya con valores por defecto razonables y un comentario que
explica cada una; con completar las de la tabla de arriba alcanza para producción.

## Paso 2. Preparar la credencial de Firebase

Firebase es lo que permite enviar notificaciones push. Necesita un archivo `.json` que descargás
desde la consola de Firebase.

🖥️ En tu máquina, guardá ese archivo como:

```
prod/firebase-service-account.json
```

> Este archivo **nunca** se sube a git ni queda dentro de la imagen. Si en el Paso 1 pusiste
> `APP_FIREBASE_ENABLED=true` y el archivo falta o es inválido, **la app no arranca** (es a propósito,
> para no quedar sin notificaciones sin darte cuenta).

## Paso 3. Apuntar el dominio (Cloudflare)

En el panel de **Cloudflare**, creá un registro de tipo **`A`**:

- **Nombre:** `api.saborefood.com`
- **Destino:** la **IP del VPS**
- **Modo:** **"DNS only" (nube gris)** — **NO** "Proxied" (nube naranja).

> Tiene que ser "DNS only". Si Cloudflare proxea el subdominio: (a) el certificado HTTPS no se puede
> emitir, y (b) el bloqueo de intentos de login por IP deja de funcionar (todo llegaría con IP de
> Cloudflare).

## Paso 4. Abrir los puertos del VPS (firewall)

En el firewall del VPS, abrí los puertos **`80`** y **`443`** (los usa el certificado HTTPS para
validarse y para servir el tráfico). El resto no se expone a internet:

| Servicio | Puerto | Quién puede entrar |
|----------|--------|--------------------|
| API (`sabore-app`) | `127.0.0.1:8080` | Solo el propio VPS — **no** internet |
| Caddy (HTTPS) | `80` / `443` | Público — única puerta de entrada |
| PostgreSQL (`sabore-db`) | `5432` | Solo la red interna de Docker |

---

# Parte 2 — Instalar en el VPS (una sola vez)

## Paso 5. Setear las variables del VPS

Estas variables se usan en todos los comandos que siguen. **Se pierden al cerrar la terminal**: si
abrís una nueva, volvé a pegarlas.

🖥️ En tu máquina:

```bash
export VPS_USER=ubuntu          # usuario del VPS
export VPS_HOST=1.2.3.4         # IP del VPS
export VPS_PORT=22              # puerto SSH (normalmente 22)
export VPS_PATH=/opt/sabore     # carpeta donde va a vivir todo en el VPS
```

## Paso 6. Crear las carpetas en el VPS

☁️ En el VPS (entrás, creás las carpetas y salís):

```bash
ssh -p "$VPS_PORT" "$VPS_USER@$VPS_HOST"     # entrar al VPS
sudo mkdir -p /opt/sabore/secrets            # carpeta principal + carpeta de secretos
sudo chown -R "$USER":"$USER" /opt/sabore    # darle permiso a tu usuario para escribir ahí
exit                                         # volver a tu máquina
```

Al final, la carpeta del VPS va a quedar así:

```
/opt/sabore/
├── .env                                    # secretos (lo copiás en el Paso 7)
├── docker-compose.yml                      # infraestructura
├── Caddyfile                               # infraestructura
├── caddy.Dockerfile                        # infraestructura
└── secrets/
    └── firebase-service-account.json       # credencial de Firebase
```

## Paso 7. Copiar los archivos al VPS

🖥️ En tu máquina, desde la raíz del repo:

```bash
# 1) Infraestructura (compose + Caddy):
scp -P "$VPS_PORT" docker-compose.yml Caddyfile caddy.Dockerfile "$VPS_USER@$VPS_HOST:$VPS_PATH/"

# 2) El .env con los secretos (el que preparaste en el Paso 1):
scp -P "$VPS_PORT" prod/.env "$VPS_USER@$VPS_HOST:$VPS_PATH/.env"

# 3) La credencial de Firebase (la del Paso 2):
scp -P "$VPS_PORT" prod/firebase-service-account.json "$VPS_USER@$VPS_HOST:$VPS_PATH/secrets/"
```

> Los tres archivos de infraestructura (compose + Caddy) el deploy los reenvía solo en cada push;
> esta primera vez van a mano porque hacen falta para levantar Caddy en el Paso 9.

## Paso 8. Dar permiso al archivo de Firebase

Dentro del contenedor, la app corre como un usuario llamado `spring`, que tiene el **id `1001`**. Como
el archivo de Firebase se monta de solo lectura, tiene que **pertenecer a ese id** o la app no lo
puede leer y no arranca.

☁️ En el VPS:

```bash
ssh -p "$VPS_PORT" "$VPS_USER@$VPS_HOST"
cd /opt/sabore
sudo chown 1001:1001 secrets/firebase-service-account.json
sudo chmod 600 secrets/firebase-service-account.json
```

(Para **rotar** la credencial más adelante: reemplazás el archivo, repetís estos permisos y reiniciás
`sabore-app`.)

## Paso 9. Levantar Caddy (una sola vez)

**Caddy** es lo que sirve el HTTPS y saca/renueva el certificado solo. El deploy automático **no lo
toca**, por eso se levanta a mano esta única vez. Se usa una imagen propia porque incluye el plugin de
bloqueo de logins que la oficial no trae.

☁️ En el VPS (seguís dentro de la sesión del Paso 8):

```bash
cd /opt/sabore
docker compose --profile prod build sabore-caddy    # construye la imagen (con rate limiting)
docker compose --profile prod up -d sabore-caddy    # la levanta
docker compose logs -f sabore-caddy                 # mirá cómo saca el certificado (Ctrl+C para salir)
```

Caddy limita por IP los intentos de login (`/login`, `/login-local`, `/login-admin`) — por defecto
**60 por minuto**, ajustable con `CADDY_LOGIN_RATE_EVENTS` / `CADDY_LOGIN_RATE_WINDOW` en el `.env`.
Si más adelante cambiás el `Caddyfile`, reaplicás con
`docker compose --profile prod up -d sabore-caddy`.

## Paso 10. Cargar las claves en GitHub

Para que GitHub pueda entrar al VPS y desplegar, hay que cargarle las credenciales de acceso.

En GitHub: **Settings → Environments → `sabore-ovh`**, y agregá:

| Clave | Qué es |
|-------|--------|
| `VPS_HOST` | IP del VPS |
| `VPS_USER` | usuario SSH (el que puede correr `docker compose`) |
| `VPS_SSH_KEY` | la clave SSH **privada** (la pública va en `~/.ssh/authorized_keys` del VPS) |
| `VPS_PORT` | puerto SSH (opcional; por defecto `22`) |
| `VPS_PATH` | la carpeta del VPS (`/opt/sabore`) |

> `GITHUB_TOKEN` se genera solo, no lo cargás. Y **los secretos de la app** (`APP_MAIL_*`,
> `APP_MERCADOPAGO_*`, `APP_TOMTOM_*`, etc.) **NO van a GitHub**: viven únicamente en el `.env` del VPS.

Con esto el VPS queda listo. ✅

---

# Parte 3 — Desplegar (cada vez que haya cambios)

## Paso 11. Publicar en la rama `prod`

🖥️ En tu máquina:

```bash
git push origin prod
```

Eso dispara el flujo automático de GitHub Actions, que hace todo solo:

1. **verify** — corre los tests. Si fallan, **no despliega nada**.
2. **build-and-push** — construye la imagen y la publica en GHCR con dos etiquetas: `:<sha>` (fija,
   sirve para volver atrás) y `:latest`.
3. **scan** — Trivy revisa vulnerabilidades; frena si hay CVEs `CRITICAL` con solución disponible.
4. **deploy** — entra al VPS por SSH, actualiza la app y espera a que el healthcheck la dé por sana.

Las **migraciones de base de datos (Flyway) corren solas** al arrancar la app. Para re-desplegar un
commit a mano: **Actions → Deploy → Run workflow**.

## Paso 12. Verificar que quedó bien

- En GitHub, el run de **Actions** tiene que quedar en **verde**.
- Desde cualquier lado:
  ```bash
  curl https://api.saborefood.com/actuator/health      # tiene que responder {"status":"UP"}
  ```
- ☁️ En el VPS (opcional):
  ```bash
  docker inspect --format '{{.State.Health.Status}}' sabore-app     # tiene que decir: healthy
  ```

## Paso 13. Volver atrás (rollback) si algo falla

Como cada versión queda guardada con su etiqueta `:<sha>`, volver atrás es simplemente re-desplegar
una versión anterior:

- **Desde GitHub (recomendado):** Actions → *Deploy* → *Run workflow* sobre el commit anterior; o
  hacer `git revert` y `git push origin prod`.
- **A mano en el VPS (más rápido ante una urgencia):**
  ```bash
  cd "$VPS_PATH"
  SABORE_IMAGE=ghcr.io/<owner>/<repo>:<sha-anterior> docker compose up -d sabore-app
  docker inspect --format '{{.State.Health.Status}}' sabore-app
  ```

> Cada versión desplegada queda guardada en el VPS, así que siempre podés volver a una anterior. Con
> el tiempo se van acumulando y ocupan disco: si el VPS empieza a quedarse sin espacio, limpiá las
> viejas con `docker image prune -a` (dejá algunas recientes por si necesitás volver atrás).
