# Hostinger VPS — despliegue de Sabore API

Guía SysAdmin: **Caddy** (HTTPS) + **Spring Boot** (Docker) + **PostgreSQL 18** en un VPS KVM Hostinger. Desarrollo local no cambia ([`development.md`](../development.md)).

Operación diaria: [sysadmin-guia-rapida.md](sysadmin-guia-rapida.md). Pasos técnicos Docker: [runbook-despliegue.md](runbook-despliegue.md).

## Placeholders

Completar en [inventario-produccion.md](templates/inventario-produccion.md). Buscar: `rg '__HST_' docs/infra`.

| Token | Uso |
|-------|-----|
| `__HST_VPS_NAME__` | Nombre en hPanel |
| `__HST_DATACENTER__` | Región (latencia hacia usuarios) |
| `__HST_VPS_PLAN__` | `KVM 1` o `KVM 2` (ver [requisitos-servidor.md](requisitos-servidor.md)) |
| `__HST_VPS_IPV4__` | IP pública |
| `__HST_SSH_USER__` | Usuario deploy (grupo `docker`) |
| `__HST_API_DOMAIN__` | `API_DOMAIN` en `.env.prod` |
| `__HST_FRONT_ORIGIN__` | Futuro valor en `APP_CORS_ALLOWED_ORIGINS` |
| `__HST_SERVER_PATH__` | `/opt/sabore/sabore-api` |
| `__HST_BACKUP_PATH__` | `/opt/sabore/backups` |
| `__HST_GITHUB_REPO__` | `mauricio-uy/sabore-api` |

## 1. Crear VPS (hPanel)

1. **VPS** → crear → **Ubuntu 24.04 LTS**
2. Plan: **KVM 2** (recomendado) o **KVM 1** (mínimo) — [requisitos-servidor.md](requisitos-servidor.md)
3. Datacenter: `__HST_DATACENTER__`
4. Autenticación: **clave SSH** (no password en prod)
5. Anotar IPv4 → `__HST_VPS_IPV4__`

## 2. Firewall

[hPanel firewall](templates/hostinger-firewall.md) + en el host: `sudo bash docs/infra/templates/ufw-rules.sh`

## 3. DNS

En hPanel (o donde esté el dominio):

- **A** `__HST_API_DOMAIN__` → `__HST_VPS_IPV4__`

```bash
dig +short __HST_API_DOMAIN__
```

## 4. Bootstrap

```bash
ssh __HST_SSH_USER__@__HST_VPS_IPV4__
```

Usuario deploy (si entrás como root):

```bash
adduser --disabled-password --gecos "" __HST_SSH_USER__
usermod -aG docker __HST_SSH_USER__
# Clave pública de deploy en ~/.ssh/authorized_keys
```

Docker: [runbook-despliegue.md §2](runbook-despliegue.md). Proyecto:

```bash
sudo mkdir -p /opt/sabore && sudo chown __HST_SSH_USER__:__HST_SSH_USER__ /opt/sabore
cd /opt/sabore
git clone https://github.com/__HST_GITHUB_REPO__.git sabore-api
cd sabore-api && git checkout prod 2>/dev/null || git checkout -b prod origin/prod
cp docs/infra/templates/.env.prod.example .env.prod && chmod 600 .env.prod
```

| Variable | Valor |
|----------|--------|
| `API_DOMAIN` | `__HST_API_DOMAIN__` |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `APP_CORS_ALLOWED_ORIGINS` | `__HST_FRONT_ORIGIN__` (cuando exista el front) |
| `JWT_SECRET` | `openssl rand -hex 32` |

**CORS devs:** `localhost:8081` y LAN `:8081` ya cubiertos por patrones en [`application-prod.properties`](../../src/main/resources/application-prod.properties); no hace falta listar cada IP.

Detalle: [variables-entorno.md](variables-entorno.md).

## 5. Primer deploy

```bash
cd __HST_SERVER_PATH__
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod up -d --build
```

Smoke (laptop, tras DNS):

```bash
export API_DOMAIN=__HST_API_DOMAIN__
bash docs/infra/templates/smoke-https.sh
```

## 6. CI/CD (GitHub Actions)

Deploy automático **no está habilitado** en el repositorio. Plantilla: [`templates/deploy-prod.yml`](templates/deploy-prod.yml) — copiar a `.github/workflows/deploy-prod.yml` cuando el VPS y los secretos estén listos.

| Evento (con workflow activo) | Acción |
|--------|--------|
| Push a `prod` | Tests + SSH + `git pull` + `compose up -d --build` |
| `workflow_dispatch` | Igual, manual |

Hasta entonces, deploy manual en el VPS (ver [sysadmin-guia-rapida.md](sysadmin-guia-rapida.md)).

Secretos (Settings → Actions), antes de activar el workflow:

| Secret | Valor |
|--------|--------|
| `SSH_HOST` | `__HST_VPS_IPV4__` |
| `SSH_USER` | `__HST_SSH_USER__` |
| `SSH_PRIVATE_KEY` | PEM clave deploy |
| `SSH_KNOWN_HOSTS` | `ssh-keyscan -H __HST_VPS_IPV4__` (recomendado) |

`.env.prod` solo en el servidor; el workflow no lo crea.

Rama `prod`:

```bash
git checkout -b prod && git push -u origin prod
```

## Arquitectura

[arquitectura.md](arquitectura.md): solo Caddy expone 80/443; volúmenes `sabore-db-data` y `sabore-app-uploads` en el VPS.

## Troubleshooting

| Síntoma | Acción |
|---------|--------|
| Sin certificado TLS | DNS, puerto 80, logs `sabore-proxy` |
| 502 HTTPS | `docker compose ... logs sabore-app` |
| CORS | `APP_CORS_ALLOWED_ORIGINS`; devs en :8081 vía patrones prod |
| OOM | Plan KVM 2 o `JAVA_TOOL_OPTIONS=-Xms256m -Xmx768m` |
| SSH Actions falla | Secretos `SSH_*`, usuario en grupo `docker` |

## Índice

- [README infra](README.md) · [operaciones.md](operaciones.md) · [seguridad-red.md](seguridad-red.md)
