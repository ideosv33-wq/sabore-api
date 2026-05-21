# Guía rápida SysAdmin (producción)

Referencia de una página para operar Sabore API en el Droplet de DigitalOcean. Detalle completo: [digitalocean-droplet.md](digitalocean-droplet.md).

## Rutas y placeholders

| Concepto | Valor por defecto en docs |
|----------|---------------------------|
| Repo en servidor | `__DO_SERVER_PATH__` → `/opt/sabore/sabore-api` |
| Dominio API | `__DO_API_DOMAIN__` |
| IP Droplet | `__DO_DROPLET_IPV4__` |
| Usuario SSH | `__DO_SSH_USER__` |

## Prefijo Compose (usar en el servidor)

```bash
cd __DO_SERVER_PATH__
DC="docker compose -f docker-compose.yml -f docker-compose.prod.yml --env-file .env.prod"
```

## Comandos frecuentes

```bash
# Estado
$DC ps

# Logs (seguir)
$DC logs -f sabore-app
$DC logs -f sabore-proxy
$DC logs --tail=100 sabore-db

# Reiniciar servicio
$DC restart sabore-app
$DC restart sabore-proxy

# Actualizar tras git pull (manual)
git fetch origin && git checkout prod && git pull
$DC up -d --build

# Espacio disco
docker system df
df -h /var/lib/docker
```

## Deploy vía GitHub

Push a rama `prod` (o **Actions → Deploy API (prod) → Run workflow**). Requiere secretos `SSH_HOST`, `SSH_USER`, `SSH_PRIVATE_KEY`, opcional `SSH_KNOWN_HOSTS`.

Ver [operaciones.md § Deploy vía GitHub Actions](operaciones.md#deploy-vía-github-actions-ssh).

## Smoke test HTTPS (desde laptop)

```bash
export API_DOMAIN=__DO_API_DOMAIN__
bash docs/infra/templates/smoke-https.sh
```

## Backups (resumen)

```bash
mkdir -p __DO_BACKUP_PATH__
$DC exec -T sabore-db pg_dump -U sabore_db sabore | gzip > "__DO_BACKUP_PATH__/sabore-$(date +%Y%m%d).sql.gz"
```

Cron y restauración: [operaciones.md](operaciones.md).

## Cuándo escalar a desarrollo

- Cambios de contrato API / OpenAPI
- Errores 5xx persistentes tras revisar logs
- Migraciones de esquema que excedan `ddl-auto=update`
- Nuevo origen CORS del front (`__DO_FRONT_ORIGIN__`)

## Enlaces

| Documento | Uso |
|-----------|-----|
| [digitalocean-droplet.md](digitalocean-droplet.md) | Provisionar DO, DNS, bootstrap, CI/CD |
| [runbook-despliegue.md](runbook-despliegue.md) | Primer despliegue paso a paso |
| [operaciones.md](operaciones.md) | Backups, rollback, incidentes |
| [templates/inventario-produccion.md](templates/inventario-produccion.md) | Ficha de inventario |
| [templates/do-cloud-firewall.md](templates/do-cloud-firewall.md) | Reglas firewall DO |
