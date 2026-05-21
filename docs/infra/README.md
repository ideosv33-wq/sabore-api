# Infraestructura y deploy MVP

Despliegue en **Hostinger VPS KVM**: API por HTTPS (Caddy), PostgreSQL y JVM sin exposición pública. Desarrollo local: [`development.md`](../development.md), [`docker.md`](../docker.md).

## ¿Qué guía leer?

| Situación | Guía |
|-----------|------|
| Desarrollo local | [`development.md`](../development.md), [`docker.md`](../docker.md) |
| **Prod (SysAdmin)** | [hostinger-vps.md](hostinger-vps.md) + [sysadmin-guia-rapida.md](sysadmin-guia-rapida.md) |
| Primer deploy en el VPS | [runbook-despliegue.md](runbook-despliegue.md) |
| Inventario | [templates/inventario-produccion.md](templates/inventario-produccion.md) |

CI/CD: [`.github/workflows/deploy-prod.yml`](../../.github/workflows/deploy-prod.yml) (push a `prod`).

## Índice

| Guía | Contenido |
|------|-----------|
| [Hostinger VPS](hostinger-vps.md) | Provisionar, DNS, bootstrap, GitHub Actions |
| [Guía rápida SysAdmin](sysadmin-guia-rapida.md) | Comandos diarios |
| [Arquitectura](arquitectura.md) | Servicios, red, volúmenes |
| [Requisitos](requisitos-servidor.md) | Planes KVM, RAM, disco |
| [Seguridad de red](seguridad-red.md) | Firewall, TLS, CORS |
| [Variables de entorno](variables-entorno.md) | `.env.prod` |
| [Esquema BD](esquema-bd.md) | Hibernate `update` |
| [Runbook](runbook-despliegue.md) | Docker, compose, smoke |
| [Operaciones](operaciones.md) | Backups, rollback, CI/CD |
| [Dev vs prod](diferencias-dev-prod.md) | Comandos lado a lado |

## Plantillas

| Archivo | Uso |
|---------|-----|
| [hostinger-firewall.md](templates/hostinger-firewall.md) | Reglas hPanel |
| [ufw-rules.sh](templates/ufw-rules.sh) | UFW en el host |
| [inventario-produccion.md](templates/inventario-produccion.md) | Ficha `__HST_*__` |
| [smoke-https.sh](templates/smoke-https.sh) | Post-deploy |
| [ssh-config.example](templates/ssh-config.example) | SSH local |
| [Caddyfile](templates/Caddyfile) | Proxy HTTPS |

Override Compose (raíz): [`docker-compose.prod.yml`](../../docker-compose.prod.yml).

## Checklist pre-producción

- [ ] VPS KVM 2 (o KVM 1 con `JAVA_TOOL_OPTIONS`)
- [ ] DNS **A** de `API_DOMAIN` → IP del VPS
- [ ] `.env.prod` desde [`.env.prod.example`](../../.env.prod.example) (`chmod 600`)
- [ ] `JWT_SECRET`, `SPRING_PROFILES_ACTIVE=prod`
- [ ] `APP_CORS_ALLOWED_ORIGINS` con dominio futuro del front; devs `:8081` vía perfil prod
- [ ] Firewall: 22, 80, 443; sin 5432/8080 públicos
- [ ] Secretos GitHub `SSH_*` para `deploy-prod.yml`
- [ ] Smoke HTTPS

## Arranque prod

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml --env-file .env.prod up -d --build
```
