# Seed de datos de prueba

[`seed.ps1`](../../seed.ps1) carga usuarios, menús, pedidos y postventa vía REST desde Windows. Contraseña de todas las cuentas seed: `Secret1!`

## Modo de uso

BD vacía + API levantada + seed completo:

```powershell
docker compose down -v --remove-orphans
docker compose up -d
.\seed.ps1 -Env .env
```

Seed mínimo (desarrollo rápido):

```powershell
.\seed.ps1 -Env .env -Quick
```

## Windows (PowerShell)

Desde la raíz del repo, con Docker Desktop corriendo:

```powershell
docker compose down -v --remove-orphans
docker compose up -d
.\seed.ps1 -Env .env
.\seed.ps1 -Env .env -Quick
```

Requisitos: PowerShell 7 o Windows PowerShell 5.1 y `docker` en el `PATH`. Si la política de ejecución bloquea scripts, usar `powershell -NoProfile -ExecutionPolicy Bypass -File .\seed.ps1 -Env .env`.

## Flags

| Flag | Descripción |
|------|-------------|
| `-Env RUTA` | Ruta al `.env` (**obligatorio**) |
| `-Quick` | 1 cliente + locales mínimos para desarrollo |
| `-BaseUrl URL` | API (default: `APP_BASE_URL` o `http://localhost:8080`) |
| `-AdminEmail EMAIL` | Admin (default: `APP_ADMIN_EMAIL` o `admin@saborefood.com`) |
| `-AdminInitialPassword P` | Contraseña actual del admin (default: `APP_ADMIN_INITIAL_PASSWORD` o `sabore`) |
| `-DbContainer NAME` | Contenedor Postgres (default: `sabore-db`) |
| `-Help` | Ayuda |

Ejemplos:

```powershell
.\seed.ps1 -Env .env
.\seed.ps1 -Env .env -Quick
.\seed.ps1 -Env .env -BaseUrl http://localhost:8080
.\seed.ps1 -Env .env -AdminEmail admin@saborefood.com -AdminInitialPassword sabore
```

Si la base conserva un administrador cuya contraseña ya fue cambiada, pasar sus credenciales actuales mediante `-AdminEmail` y `-AdminInitialPassword`, o reiniciar el volumen sólo si se puede descartar la información local.
