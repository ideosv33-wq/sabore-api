# DigitalOcean Droplet — despliegue de Sabore API

Guía para el **SysAdmin** que provisiona y opera la API en un Droplet de DigitalOcean con la pila completa del repositorio: **Caddy** (HTTPS), **Spring Boot** (Docker) y **PostgreSQL 18** (contenedor), vía Docker Compose.

El flujo de desarrollo local **no cambia**. Para comandos genéricos de VPS (instalar Docker, smoke tests, rollback), usá también [runbook-despliegue.md](runbook-despliegue.md) y [operaciones.md](operaciones.md).

## Rol del SysAdmin

| Área | Responsabilidad |
|------|-----------------|
| DigitalOcean | Droplet, región, plan, Cloud Firewall, facturación |
| DNS | Registro **A** de `__DO_API_DOMAIN__` → `__DO_DROPLET_IPV4__` |
| Servidor | Docker, UFW, clon del repo en `__DO_SERVER_PATH__`, archivo `.env.prod` |
| Secretos | `JWT_SECRET`, contraseñas Postgres, admin inicial; **nunca** en git |
| CI/CD | Secretos GitHub para SSH; rama `prod` |
| Operación | Backups, logs, actualizaciones, coordinación con desarrollo |

Plantilla de inventario rellenable: [`templates/inventario-produccion.md`](templates/inventario-produccion.md).

## Placeholders

Hasta completar el registro en DO, el repositorio usa tokens `__DO_*__`. Buscar en docs: `rg '__DO_' docs/infra`.

| Token | Uso |
|-------|-----|
| `__DO_DROPLET_NAME__` | Nombre del Droplet en el panel |
| `__DO_REGION__` | Región (ej. `nyc3`, `sfo3`) |
| `__DO_DROPLET_SIZE__` | Plan (ej. `s-2vcpu-4gb`, `s-2vcpu-8gb`) |
| `__DO_DROPLET_IPV4__` | IP pública |
| `__DO_SSH_USER__` | Usuario SSH para deploy |
| `__DO_API_DOMAIN__` | Hostname público de la API (`API_DOMAIN` en `.env.prod`) |
| `__DO_FRONT_ORIGIN__` | Origen HTTPS del front (CORS) |
| `__DO_GITHUB_REPO__` | `mauricio-uy/sabore-api` |
| `__DO_SERVER_PATH__` | `/opt/sabore/sabore-api` |
| `__DO_BACKUP_PATH__` | `/opt/sabore/backups` |

## 1. Crear el Droplet (panel DigitalOcean)

1. **Create → Droplets**
2. **Imagen:** Ubuntu 24.04 LTS (x64)
3. **Plan:** ver [requisitos-servidor.md](requisitos-servidor.md)
   - Mínimo ajustado: `__DO_DROPLET_SIZE__` = `s-2vcpu-4gb` (4 GB RAM)
   - Recomendado: `s-2vcpu-8gb` (8 GB RAM)
4. **Región:** `__DO_REGION__` (elegir según latencia hacia Uruguay / usuarios)
5. **Autenticación:** SSH key (no contraseña root en prod)
6. **Hostname:** `__DO_DROPLET_NAME__`
7. Anotar **IPv4** → `__DO_DROPLET_IPV4__`

## 2. Cloud Firewall (DigitalOcean)

Seguí [`templates/do-cloud-firewall.md`](templates/do-cloud-firewall.md): inbound 22 (solo IPs admin), 80, 443; **sin** 5432 ni 8080. Asignar el firewall al Droplet.

En el host, además, ejecutá UFW: [`templates/ufw-rules.sh`](templates/ufw-rules.sh).

## 3. DNS

En el proveedor DNS (`__DO_DNS_PROVIDER__`):

- Tipo **A**: `__DO_API_DOMAIN__` → `__DO_DROPLET_IPV4__`

Comprobación:

```bash
dig +short __DO_API_DOMAIN__
```

## 4. Bootstrap del servidor

Conectá por SSH (ej. [`templates/ssh-config.example`](templates/ssh-config.example)):

```bash
ssh __DO_SSH_USER__@__DO_DROPLET_IPV4__
```

### Usuario deploy (recomendado)

Si arrancás como `root`, creá un usuario sin privilegios elevados para el día a día y para GitHub Actions:

```bash
adduser --disabled-password --gecos "" __DO_SSH_USER__
usermod -aG docker __DO_SSH_USER__
mkdir -p /home/__DO_SSH_USER__/.ssh
# Pegar clave pública de deploy en authorized_keys
chown -R __DO_SSH_USER__:__DO_SSH_USER__ /home/__DO_SSH_USER__/.ssh
chmod 700 /home/__DO_SSH_USER__/.ssh
chmod 600 /home/__DO_SSH_USER__/.ssh/authorized_keys
```

### Docker y directorio del proyecto

Seguí [runbook-despliegue.md §2](runbook-despliegue.md#2-instalar-docker) (instalación Docker Engine + Compose v2).

```bash
sudo mkdir -p /opt/sabore
sudo chown __DO_SSH_USER__:__DO_SSH_USER__ /opt/sabore
cd /opt/sabore
git clone https://github.com/__DO_GITHUB_REPO__.git sabore-api
cd sabore-api
git checkout -b prod origin/prod 2>/dev/null || git checkout prod
```

Si la rama `prod` aún no existe en GitHub, creala desde `main` en el remoto antes de clonar en el servidor.

### Archivo `.env.prod`

```bash
cp .env.prod.example .env.prod
chmod 600 .env.prod
nano .env.prod
```

Valores mínimos (sustituir placeholders):

| Variable | Valor en DO |
|----------|-------------|
| `API_DOMAIN` | `__DO_API_DOMAIN__` |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://sabore-db:5432/sabore` (hostname interno Compose) |
| `APP_CORS_ALLOWED_ORIGINS` | `__DO_FRONT_ORIGIN__` |
| `JWT_SECRET` | `openssl rand -hex 32` |
| `POSTGRES_*` / `SPRING_DATASOURCE_*` | Contraseñas fuertes, coherentes entre sí |

Detalle: [variables-entorno.md](variables-entorno.md), [esquema-bd.md](esquema-bd.md).

## 5. Primer despliegue (pila completa)

Desde `__DO_SERVER_PATH__`:

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

Pasos detallados, firewall UFW y verificación de contenedores: [runbook-despliegue.md §6–8](runbook-despliegue.md).

Smoke desde tu laptop (tras DNS propagado):

```bash
export API_DOMAIN=__DO_API_DOMAIN__
bash docs/infra/templates/smoke-https.sh
```

Comprobar que **5432** y **8080** no son públicos: [runbook-despliegue.md §10](runbook-despliegue.md#10-comprobar-que-la-bd-no-es-pública).

## 6. CI/CD con GitHub Actions (SSH)

Workflow: [`.github/workflows/deploy-prod.yml`](../../.github/workflows/deploy-prod.yml).

| Evento | Acción |
|--------|--------|
| Push a `prod` | Tests Maven + SSH al Droplet + `git pull` + `compose up -d --build` |
| `workflow_dispatch` | Mismo flujo manual |

### Secretos en el repositorio GitHub

Settings → Secrets and variables → Actions:

| Secret | Valor |
|--------|--------|
| `SSH_HOST` | `__DO_DROPLET_IPV4__` |
| `SSH_USER` | `__DO_SSH_USER__` |
| `SSH_PRIVATE_KEY` | Clave privada del usuario deploy (PEM completo) |
| `SSH_KNOWN_HOSTS` | Salida de `ssh-keyscan -H __DO_DROPLET_IPV4__` (recomendado) |

El workflow **no** crea ni sube `.env.prod`; debe existir solo en el servidor.

Opcional: environment `production` con reglas de aprobación para la rama `prod`.

### Rama `prod` en GitHub

```bash
git checkout main
git pull
git checkout -b prod
git push -u origin prod
```

Flujo habitual: merge o PR `main` → `prod` cuando se quiera liberar a producción.

## 7. Operación continua

- Logs, backups, actualización, rollback: [operaciones.md](operaciones.md)
- Referencia rápida diaria: [sysadmin-guia-rapida.md](sysadmin-guia-rapida.md)
- Deploy automático vía Actions: [operaciones.md § Deploy vía GitHub Actions](operaciones.md#deploy-vía-github-actions-ssh)

## Arquitectura en el Droplet

Igual que [arquitectura.md](arquitectura.md): solo Caddy expone 80/443; API y Postgres en red interna `sabore-net`; volúmenes `sabore-db-data` y `sabore-app-uploads` persisten en el Droplet (a diferencia de PaaS sin disco).

## Limitaciones y escalado

| Tema | Notas |
|------|--------|
| Uploads | Persisten en volumen Docker en el Droplet |
| Build en deploy | Cada `up --build` compila en el servidor (lento); fase 2: imagen en GHCR + `pull` ([operaciones.md](operaciones.md#fase-2-post-mvp)) |
| HA | Un solo Droplet en MVP; sin balanceador |

## Troubleshooting

| Síntoma | Causa probable | Acción |
|---------|----------------|--------|
| Certificado TLS no emitido | DNS o puerto 80 bloqueado | `dig`, Cloud Firewall, logs `sabore-proxy` |
| 502 en HTTPS | App caída o arrancando | `docker compose ... logs sabore-app` |
| CORS en navegador | Origen no listado | `APP_CORS_ALLOWED_ORIGINS` en `.env.prod` |
| OOM / reinicios JVM | RAM insuficiente | Plan 8 GB o `JAVA_TOOL_OPTIONS` en `.env.prod` |
| SSH Actions falla | Secretos o `known_hosts` | Verificar `SSH_*`, usuario en grupo `docker` |
| `git pull` en servidor falla | Rama o permisos | Deploy key o HTTPS con token; rama `prod` |

## Índice relacionado

- [README infra](README.md)
- [Runbook genérico](runbook-despliegue.md)
- [Requisitos hardware](requisitos-servidor.md)
- [Seguridad de red](seguridad-red.md)
