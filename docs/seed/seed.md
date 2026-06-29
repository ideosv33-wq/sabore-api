# Seed de datos de prueba

[`seed.sh`](../../seed.sh) carga usuarios, menús, pedidos y postventa vía REST. Contraseña de todas las cuentas seed: `Secret1!`

## Modo de uso

BD vacía + API levantada + seed completo:

```bash
docker compose down -v
docker compose up -d
./seed.sh --env .env
```

Seed mínimo (desarrollo rápido):

```bash
./seed.sh --env .env --quick
```

## Windows (Git Bash)

Desde la raíz del repo, con Docker Desktop corriendo:

```bash
docker compose down -v
docker compose up -d
chmod +x seed.sh    # solo la primera vez
./seed.sh --env .env
./seed.sh --env .env --quick
```

Requisitos: Git Bash, `curl` y `docker` en el PATH. No usar CMD ni PowerShell nativo.

## Flags

| Flag | Descripción |
|------|-------------|
| `--env RUTA` | Ruta al `.env` (**obligatorio**) |
| `--quick` | 1 cliente + 3 locales aprobados/disponibles |
| `--base-url URL` | API (default: `APP_BASE_URL` o `http://localhost:8080`) |
| `--admin-email EMAIL` | Admin (default: `APP_ADMIN_EMAIL` o `admin@sabore.com`) |
| `--admin-initial-password P` | Contraseña actual del admin (default: `sabore`) |
| `--db-container NAME` | Contenedor Postgres (default: `sabore-db`) |
| `-h`, `--help` | Ayuda |

Ejemplos:

```bash
./seed.sh --env .env
./seed.sh --env .env --quick
./seed.sh --env .env --base-url http://localhost:8080
./seed.sh --env .env --admin-email admin@sabore.com --admin-initial-password sabore
```
