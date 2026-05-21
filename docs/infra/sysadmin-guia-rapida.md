# Guía rápida SysAdmin (producción)

Sabore API en **Hostinger VPS**. Detalle: [hostinger-vps.md](hostinger-vps.md).

## Rutas

| Concepto | Valor |
|----------|--------|
| Repo | `__HST_SERVER_PATH__` → `/opt/sabore/sabore-api` |
| Dominio API | `__HST_API_DOMAIN__` |
| IP | `__HST_VPS_IPV4__` |
| SSH | `__HST_SSH_USER__` |

## Compose

```bash
cd __HST_SERVER_PATH__
DC="docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod"
```

```bash
$DC ps
$DC logs -f sabore-app
$DC logs -f sabore-proxy
git fetch origin && git checkout prod && git pull && $DC up -d --build
```

## Deploy GitHub (opcional)

El workflow de deploy **no corre** hasta copiar [templates/deploy-prod.yml](templates/deploy-prod.yml) a `.github/workflows/`. Entonces: push a `prod` o **Actions → Deploy API (prod)** con secretos `SSH_*`. Ver [operaciones.md](operaciones.md#deploy-vía-github-actions-ssh).

## Smoke

```bash
export API_DOMAIN=__HST_API_DOMAIN__
bash docs/infra/templates/smoke-https.sh
```

## Backup BD

```bash
mkdir -p __HST_BACKUP_PATH__
$DC exec -T sabore-db pg_dump -U sabore_db sabore | gzip > "__HST_BACKUP_PATH__/sabore-$(date +%Y%m%d).sql.gz"
```

## Enlaces

| Doc | Uso |
|-----|-----|
| [hostinger-vps.md](hostinger-vps.md) | Provisionar, CI/CD |
| [operaciones.md](operaciones.md) | Backups, incidentes |
| [inventario-produccion.md](templates/inventario-produccion.md) | Ficha |
| [hostinger-firewall.md](templates/hostinger-firewall.md) | Firewall |
