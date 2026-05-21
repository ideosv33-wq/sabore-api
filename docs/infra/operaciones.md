# Operaciones (MVP)

Tareas recurrentes en el servidor de producción. Comandos asumen directorio del repo y `.env.prod` en la raíz.

Prefijo Compose usado en esta guía:

```bash
DC="docker compose -f docker-compose.yml -f docker-compose.prod.yml --env-file .env.prod"
```

## Logs

```bash
$DC logs -f sabore-app
$DC logs -f sabore-db
$DC logs -f sabore-proxy
$DC logs --tail=200 sabore-app
```

## Reiniciar un servicio

```bash
$DC restart sabore-app
$DC restart sabore-proxy
```

## Backup de PostgreSQL

Script manual (ajustá usuario/BD según `.env.prod`):

```bash
mkdir -p /opt/sabore/backups
$DC exec -T sabore-db pg_dump -U sabore_db sabore | gzip > "/opt/sabore/backups/sabore-$(date +%Y%m%d-%H%M).sql.gz"
```

Cron diario (ejemplo, como root o usuario con acceso a Docker):

```cron
0 3 * * * cd /opt/sabore/sabore-api && docker compose -f docker-compose.yml -f docker-compose.prod.yml --env-file .env.prod exec -T sabore-db pg_dump -U sabore_db sabore | gzip > /opt/sabore/backups/sabore-$(date +\%Y\%m\%d).sql.gz
```

Retención: borrar archivos más viejos de 30 días con `find`.

## Backup de imágenes (uploads)

El volumen se llama `sabore-app-uploads`:

```bash
docker run --rm -v sabore-app-uploads:/data -v /opt/sabore/backups:/backup alpine \
  tar czf "/backup/uploads-$(date +%Y%m%d).tar.gz" -C /data .
```

## Restaurar PostgreSQL

```bash
gunzip -c /opt/sabore/backups/sabore-YYYYMMDD.sql.gz | \
  $DC exec -T sabore-db psql -U sabore_db -d sabore
```

Pará la app antes de restaurar en bases con conexiones activas.

## Actualizar imagen de la aplicación

```bash
cd /opt/sabore/sabore-api
git pull
$DC build sabore-app
$DC up -d sabore-app
```

O rebuild completo:

```bash
$DC up -d --build
```

**Nunca** ejecutes `down -v` en producción (elimina `sabore-db-data`).

## Upgrade de PostgreSQL mayor

Si cambia la imagen mayor (p. ej. 18 → 19 en el futuro), seguí la guía de volúmenes en [docker.md](../docker.md#postgresql-18-y-montaje-del-volumen): backup, `pg_upgrade` o restore; no reutilizar un volumen montado con convención antigua `/var/lib/postgresql/data`.

## Rollback de aplicación

1. `git checkout <tag-o-commit>`
2. `$DC up -d --build`

La BD y los uploads no se revierten solos; coordiná con backup si el release alteró el esquema.

## Espacio en disco

```bash
docker system df
docker volume inspect sabore-db-data sabore-app-uploads
df -h /var/lib/docker
```

## Certificados TLS

Caddy renueva automáticamente. Si el certificado falla:

- Comprobá que `API_DOMAIN` resuelve al VPS.
- Puertos 80/443 abiertos.
- Logs: `$DC logs sabore-proxy`

## Deploy vía GitHub Actions (SSH)

Workflow: [`.github/workflows/deploy-prod.yml`](../../.github/workflows/deploy-prod.yml). Se dispara con **push a `prod`** o **workflow_dispatch**.

| Paso | Qué hace |
|------|----------|
| `test` | `./mvnw test` (JDK 25) |
| `deploy` | SSH al Droplet: `git pull` en rama `prod` + `docker compose ... up -d --build` |

Ruta en el servidor (ajustar si cambió `__DO_SERVER_PATH__`): `/opt/sabore/sabore-api`.

### Secretos en GitHub (Settings → Secrets → Actions)

| Secret | Contenido |
|--------|-----------|
| `SSH_HOST` | IPv4 del Droplet (`__DO_DROPLET_IPV4__`) |
| `SSH_USER` | Usuario deploy (`__DO_SSH_USER__`) |
| `SSH_PRIVATE_KEY` | Clave privada PEM (usuario con grupo `docker`) |
| `SSH_KNOWN_HOSTS` | Opcional; fingerprint SHA256 del host para `appleboy/ssh-action` |

Fingerprint (ejemplo):

```bash
ssh-keygen -lf <(ssh-keyscan -H __DO_DROPLET_IPV4__ 2>/dev/null) | awk '{print $2}'
```

El workflow **no** crea `.env.prod` en el servidor; debe existir antes del primer deploy automático.

Guía completa: [digitalocean-droplet.md](digitalocean-droplet.md) · inventario: [templates/inventario-produccion.md](templates/inventario-produccion.md).

## Fase 2 (post-MVP)

Mejoras planificadas fuera del alcance actual del repo:

1. **CI/CD (imagen):** publicar la imagen en GHCR; el Droplet hace `pull` en lugar de `build` en cada deploy (hoy: build en el host vía SSH).
2. **Flyway/Liquibase:** migraciones versionadas; eliminar bootstrap con `update`.
3. **Actuator:** `/actuator/health` solo en red interna o detrás de auth.
4. **Monitoreo:** Uptime Kuma, alertas de disco, agregación de logs.
5. **BD gestionada:** RDS/Neon/etc. y Compose solo con `sabore-app` + proxy.

## Incidentes frecuentes

| Síntoma | Causa probable | Acción |
|---------|----------------|--------|
| App no arranca, error schema | BD vacía con `prod` | [esquema-bd.md](esquema-bd.md) |
| 502 desde HTTPS | `sabore-app` caída o aún iniciando | `$DC logs sabore-app` |
| CORS en navegador | Origen no listado en `APP_CORS_ALLOWED_ORIGINS` | Editar `.env.prod` y `$DC up -d sabore-app` |
| Certificado no emitido | DNS o puerto 80 bloqueado | Revisar DNS y firewall |
