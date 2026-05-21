# Infraestructura y deploy MVP

Guías para desplegar Sabore API en un VPS con Docker Compose, exponiendo **solo la API por HTTPS** y manteniendo PostgreSQL y el puerto JVM fuera de Internet.

El flujo de desarrollo local **no cambia**: seguí usando [`development.md`](../development.md) y [`docker.md`](../docker.md) sin leer esta carpeta salvo que vayas a producción.

## ¿Qué guía leer?

| Situación | Guía |
|-----------|------|
| Desarrollo local | [`development.md`](../development.md), [`docker.md`](../docker.md) |
| VPS genérico (cualquier proveedor) | [Runbook de despliegue](runbook-despliegue.md) + [Operaciones](operaciones.md) |
| **DigitalOcean Droplet (recomendado prod)** | [digitalocean-droplet.md](digitalocean-droplet.md) + [sysadmin-guia-rapida.md](sysadmin-guia-rapida.md) |
| SysAdmin: ficha de inventario | [templates/inventario-produccion.md](templates/inventario-produccion.md) |

## Despliegue en DigitalOcean Droplet

Pila completa en un Droplet: **Caddy** + **API** (Docker) + **PostgreSQL**, con placeholders `__DO_*__` hasta completar el registro en DO, y CI/CD por GitHub Actions (SSH) en rama `prod`.

| Guía | Contenido |
|------|-----------|
| [DigitalOcean Droplet](digitalocean-droplet.md) | Provisionar DO, DNS, bootstrap, secretos GitHub |
| [Guía rápida SysAdmin](sysadmin-guia-rapida.md) | Comandos diarios, smoke, backups |
| [Cloud Firewall (plantilla)](templates/do-cloud-firewall.md) | Reglas en panel DO |
| [Inventario producción (plantilla)](templates/inventario-produccion.md) | Ficha con placeholders |
| [Smoke HTTPS (script)](templates/smoke-https.sh) | Comprobación post-deploy |

Workflow: [`.github/workflows/deploy-prod.yml`](../../.github/workflows/deploy-prod.yml).

## Índice

| Guía | Contenido |
|------|-----------|
| [Arquitectura](arquitectura.md) | Servicios, red, volúmenes y flujo de tráfico |
| [Requisitos del servidor](requisitos-servidor.md) | CPU, RAM, disco y límites de contenedores |
| [Seguridad de red](seguridad-red.md) | Firewall, TLS, CORS, secretos |
| [Variables de entorno](variables-entorno.md) | Tabla de variables obligatorias en prod |
| [Esquema de base de datos](esquema-bd.md) | Bootstrap sin Flyway/Liquibase |
| [Runbook de despliegue](runbook-despliegue.md) | Pasos ordenados en el VPS |
| [Operaciones](operaciones.md) | Backups, actualizaciones, rollback, CI/CD SSH |
| [Diferencias dev vs prod](diferencias-dev-prod.md) | Comandos y puertos lado a lado |

## Plantillas

Copiables o referenciadas desde el repo:

| Archivo | Descripción |
|---------|-------------|
| [`templates/Caddyfile`](templates/Caddyfile) | Reverse proxy HTTPS → `sabore-app` |
| [`templates/docker-compose.prod.yml`](templates/docker-compose.prod.yml) | Copia de referencia del override en la raíz |
| [`templates/.env.prod.example`](templates/.env.prod.example) | Variables de producción (sin secretos) |
| [`templates/ufw-rules.sh`](templates/ufw-rules.sh) | Reglas de firewall sugeridas |
| [`templates/do-cloud-firewall.md`](templates/do-cloud-firewall.md) | Cloud Firewall DigitalOcean |
| [`templates/inventario-produccion.md`](templates/inventario-produccion.md) | Inventario prod (`__DO_*__`) |
| [`templates/ssh-config.example`](templates/ssh-config.example) | Fragmento `~/.ssh/config` |
| [`templates/smoke-https.sh`](templates/smoke-https.sh) | Smoke tests HTTPS |

**Fuente de verdad del override Compose:** [`docker-compose.prod.yml`](../../docker-compose.prod.yml) en la raíz del repositorio.

## Checklist pre-producción

- [ ] VPS con Docker Engine y plugin Compose v2
- [ ] Registro DNS `A`/`AAAA` del dominio API → IP del servidor
- [ ] Archivo `.env.prod` creado desde [`.env.prod.example`](../../.env.prod.example) (permisos `600`)
- [ ] `JWT_SECRET` generado (`openssl rand -hex 32`)
- [ ] `SPRING_PROFILES_ACTIVE=prod`
- [ ] `APP_CORS_ALLOWED_ORIGINS` con dominios reales del front
- [ ] Esquema PostgreSQL listo (ver [esquema-bd.md](esquema-bd.md))
- [ ] Firewall: solo 22, 80, 443 abiertos al mundo
- [ ] Smoke test HTTPS tras el deploy (ver [runbook-despliegue.md](runbook-despliegue.md))

## Comando de arranque (producción)

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

No uses este comando para el día a día en tu máquina de desarrollo.
