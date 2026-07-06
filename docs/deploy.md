# Deploy

Guía paso a paso para desplegar **Sabore API** (Java 25 / Spring Boot 4 / PostgreSQL 18,
contenerizado) en el VPS. Una vez configurado, **cada push/merge a `main` despliega solo**
(workflow [`deploy.yml`](../.github/workflows/deploy.yml)): verify → build-and-push a GHCR →
scan Trivy → deploy por SSH.

Esta guía es un runbook accionable; para el detalle de cada archivo e infra ver
[`docker.md`](docker.md).

## Requisitos previos

- **VPS** (OVH) con **Docker** + **Docker Compose v2** instalados y acceso SSH.
- Dominio `saborefood.com` gestionado en **Cloudflare**.
- Credencial de la cuenta de servicio de **Firebase** (JSON) y tokens productivos de **Mercado
  Pago** / **TomTom** / SMTP.

Los pasos 1–8 se hacen **una sola vez** para dejar el VPS listo. A partir del paso 9 el deploy es
automático.

---

## 1. Estructura de carpetas en el VPS

Elegir un directorio de despliegue (será el secret `VPS_PATH`, p. ej. `/opt/sabore`). Ahí viven el
`.env`, los archivos de infra y la credencial de Firebase:

```
$VPS_PATH/
├── .env                                    # secretos reales (NUNCA en git)
├── docker-compose.yml                      # lo sincroniza el deploy
├── Caddyfile                               # lo sincroniza el deploy
├── caddy.Dockerfile                        # lo sincroniza el deploy
└── secrets/
    └── firebase-service-account.json       # credencial Firebase (montada :ro)
```

`docker-compose.yml`, `Caddyfile` y `caddy.Dockerfile` los sincroniza el deploy por `scp` en cada
push. En el **primer deploy** copiarlos a mano desde el repo (o dejar que el workflow los suba antes
de levantar Caddy).

## 2. Configurar `.env`

Copiar la plantilla y ajustar los valores marcados `[PROD]`:

```bash
cd "$VPS_PATH"
cp .env.example .env      # catálogo completo comentado en .env.example
openssl rand -hex 32      # generar APP_JWT_SECRET
```

Variables **críticas** en producción:

| Variable | Valor en producción |
|----------|---------------------|
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `validate` (el esquema lo gestiona Flyway) |
| `POSTGRES_PASSWORD` / `SPRING_DATASOURCE_PASSWORD` | contraseña fuerte y única (deben coincidir) |
| `APP_JWT_SECRET` | `openssl rand -hex 32` (no vacío, único) |
| `APP_BASE_URL` | `https://api.saborefood.com` |
| `APP_ADMIN_EMAIL` / `APP_ADMIN_INITIAL_PASSWORD` | admin real + password fuerte (no `sabore`) |
| `APP_CORS_ALLOWED_ORIGINS` | origen HTTPS del front (`https://sabore-web-mobile.vercel.app`) |
| `APP_CORS_ALLOWED_ORIGIN_PATTERNS` | vacío (sin localhost/LAN) |
| `SPRINGDOC_API_DOCS_ENABLED` / `SPRINGDOC_SWAGGER_UI_ENABLED` | `false` (no exponer OpenAPI) |
| `SPRING_MAIL_HOST` / `SPRING_MAIL_PORT` | `smtp.gmail.com` / `587` |
| `SPRING_MAIL_..._SMTP_AUTH` / `..._STARTTLS_ENABLE` | `true` / `true` |
| `APP_MAIL_USERNAME` / `APP_MAIL_PASSWORD` | casilla real + app-password |
| `APP_MERCADOPAGO_ACCESS_TOKEN` | token productivo (`APP_USR-...`) |
| `APP_MERCADOPAGO_BACK_URL_BASE` | `https://api.saborefood.com` (MP exige HTTPS) |
| `APP_TOMTOM_API_KEY` | clave real |
| `CADDY_DOMAIN` / `CADDY_ACME_EMAIL` | `api.saborefood.com` / email de avisos |

Firebase y Caddy se detallan en los pasos 3 y 6.

## 3. Firebase (push FCM)

1. Dejar el JSON de la cuenta de servicio en `$VPS_PATH/secrets/firebase-service-account.json`
   (se monta como `/run/secrets`, solo lectura). **Nunca** va a git ni a la imagen.
2. En `.env`:
   ```dotenv
   APP_FIREBASE_ENABLED=true
   APP_FIREBASE_CREDENTIALS_PATH=/run/secrets/firebase-service-account.json
   ```

Con `APP_FIREBASE_ENABLED=true` y credencial faltante/inválida la app **falla al arrancar**
(fail-fast). Para **rotar**: reemplazar el archivo y reiniciar `sabore-app`.

## 4. Cloudflare, DNS y dominio

Crear un registro **`A`** de `api.saborefood.com` → **IP del VPS**, en modo **"DNS only" (nube
gris)**, **NO "Proxied" (nube naranja)**.

> Si Cloudflare proxea el subdominio, (a) el challenge ACME de Caddy falla (Cloudflare termina el
> TLS) y (b) el rate limiting por IP deja de funcionar (todas las requests llegan con IP de
> Cloudflare). Ver [Reverse proxy TLS (Caddy)](docker.md#reverse-proxy-tls-caddy).

## 5. Firewall y puertos

Abrir en el VPS los puertos **`80`** y **`443`** (Let's Encrypt valida por HTTP-01/TLS-ALPN y sirve
el tráfico HTTPS).

| Servicio | Puerto | Exposición |
|----------|--------|------------|
| API (`sabore-app`) | `127.0.0.1:8080` | Solo loopback — **no** expuesta a internet |
| Caddy | `80` / `443` | Público (TLS) — única entrada desde internet |
| PostgreSQL (`sabore-db`) | `5432` | Red interna `sabore-net` |

## 6. Levantar Caddy (una sola vez)

El deploy automatizado toca **solo `sabore-app`**; Caddy es infra que se levanta a mano una vez
(imagen custom con el plugin `caddy-ratelimit`, que no viene en la oficial):

```bash
cd "$VPS_PATH"
docker compose --profile prod build sabore-caddy    # xcaddy + plugin de rate limiting
docker compose --profile prod up -d sabore-caddy
docker compose logs -f sabore-caddy                  # ver la emisión del certificado ACME
```

Caddy termina TLS, renueva el certificado solo y proxea a `sabore-app:8080`. Limita por IP los
intentos de login (`/login`, `/login-local`, `/login-admin`) — default **60/min**, configurable con
`CADDY_LOGIN_RATE_EVENTS` / `CADDY_LOGIN_RATE_WINDOW`. Tras cambiar el `Caddyfile` reaplicar con
`docker compose --profile prod up -d sabore-caddy` (o `docker exec sabore-caddy caddy reload --config
/etc/caddy/Caddyfile`).

## 7. Secrets de GitHub

En **Settings → Environments → `sabore-ovh`** cargar:

| Secret | Descripción |
|--------|-------------|
| `VPS_HOST` | Host/IP del VPS |
| `VPS_USER` | Usuario SSH con permiso para `docker compose` |
| `VPS_SSH_KEY` | Clave **privada** SSH (la pública va en `~/.ssh/authorized_keys` del VPS) |
| `VPS_PORT` | (Opcional) puerto SSH; default `22` |
| `VPS_PATH` | Directorio del VPS del paso 1 |

`GITHUB_TOKEN` es automático (login/push a GHCR dentro del repo). **Los secretos de la app**
(`APP_MAIL_*`, `APP_MERCADOPAGO_*`, `APP_TOMTOM_*`, etc.) **NO van a GitHub**: viven solo en el
`.env` del VPS.

## 8. Verificar la SSH (opcional)

Confirmar que `VPS_USER@VPS_HOST` entra por SSH con la clave y puede correr `docker compose` en
`VPS_PATH`. Con esto el VPS queda listo.

---

## 9. Desplegar (automático con merge a `main`)

Cada **push/merge a `main`** dispara [`deploy.yml`](../.github/workflows/deploy.yml):

1. **verify** — corre los tests (`./mvnw -B -ntp package`). Si fallan, no se despliega nada.
2. **build-and-push** — construye la imagen y la publica en GHCR (`ghcr.io/<owner>/<repo>`) con tags
   `:<sha>` (inmutable, para rollback) y `:latest`.
3. **scan** — Trivy; falla ante CVEs `CRITICAL` con fix.
4. **deploy** — SSH al VPS, sincroniza los archivos de infra, `docker compose pull` + `up -d
   sabore-app` con el SHA, y espera a que el healthcheck marque `healthy`.

Las **migraciones Flyway corren solas** al arrancar la app (antes que Hibernate, que va en
`validate`). Re-deploy manual de un commit: **Actions → Deploy → Run workflow**.

## 10. Verificar el deploy

```bash
curl https://api.saborefood.com/actuator/health          # {"status":"UP"}
```

- El run de **Actions** debe quedar en verde.
- En el VPS: `docker inspect --format '{{.State.Health.Status}}' sabore-app` → `healthy`.

## 11. Rollback

Los tags `:<sha>` son inmutables, así que revertir es re-desplegar un SHA anterior:

- **Desde GitHub** (recomendado): Actions → *Deploy* → *Run workflow* sobre el commit anterior, o
  `git revert` + push a `main`.
- **Manual en el VPS** (más rápido ante incidente):
  ```bash
  cd "$VPS_PATH"
  SABORE_IMAGE=ghcr.io/<owner>/<repo>:<sha-anterior> docker compose up -d sabore-app
  docker inspect --format '{{.State.Health.Status}}' sabore-app
  ```

Detalle en [Rollback](docker.md#rollback).
