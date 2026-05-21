# Inventario de producción (plantilla)

Copiá esta ficha a un wiki interno o ticket y reemplazá cada `__DO_*__` cuando el SysAdmin provisione DigitalOcean. **No** commitear secretos reales en el repositorio.

## Cuenta y proyecto DigitalOcean

| Campo | Valor |
|-------|--------|
| Cuenta / equipo DO | __DO_ACCOUNT_NAME__ |
| Proyecto DO | __DO_PROJECT_NAME__ |
| SysAdmin responsable | __DO_SYSADMIN_CONTACT__ |
| Contacto desarrollo | __DO_DEV_CONTACT__ |

## Droplet

| Campo | Valor |
|-------|--------|
| Nombre (`__DO_DROPLET_NAME__`) | __DO_DROPLET_NAME__ |
| Región (`__DO_REGION__`) | __DO_REGION__ |
| Plan / size slug (`__DO_DROPLET_SIZE__`) | __DO_DROPLET_SIZE__ |
| IPv4 pública (`__DO_DROPLET_IPV4__`) | __DO_DROPLET_IPV4__ |
| SO | Ubuntu 24.04 LTS (amd64) |
| Fecha de creación | __DO_DROPLET_CREATED_AT__ |
| Cloud Firewall asociado | __DO_CLOUD_FIREWALL_NAME__ |

## DNS y dominios

| Campo | Valor |
|-------|--------|
| Dominio API (`__DO_API_DOMAIN__`) | __DO_API_DOMAIN__ |
| Proveedor DNS | __DO_DNS_PROVIDER__ |
| Registro A → IP | Confirmado: [ ] sí / [ ] no |
| Origen CORS front (`__DO_FRONT_ORIGIN__`) | __DO_FRONT_ORIGIN__ |

## Servidor (bootstrap)

| Campo | Valor |
|-------|--------|
| Ruta del repo (`__DO_SERVER_PATH__`) | __DO_SERVER_PATH__ |
| Usuario SSH deploy (`__DO_SSH_USER__`) | __DO_SSH_USER__ |
| Clave SSH (nombre local) | __DO_SSH_KEY_NAME__ |
| Fingerprint host (`ssh-keyscan`) | __DO_SSH_HOST_FINGERPRINT__ |
| Rama desplegada | `prod` |
| Repositorio (`__DO_GITHUB_REPO__`) | __DO_GITHUB_REPO__ |

## Backups

| Campo | Valor |
|-------|--------|
| Ruta backups (`__DO_BACKUP_PATH__`) | __DO_BACKUP_PATH__ |
| Cron BD configurado | [ ] sí / [ ] no |
| Cron uploads configurado | [ ] sí / [ ] no |

## Despliegue actual

| Campo | Valor |
|-------|--------|
| Commit / tag en servidor | __DO_DEPLOYED_COMMIT__ |
| Fecha último deploy | __DO_LAST_DEPLOY_AT__ |
| Método (manual / GitHub Actions) | __DO_DEPLOY_METHOD__ |

## GitHub Actions (CI/CD SSH)

| Secret | Configurado |
|--------|-------------|
| `SSH_HOST` (= `__DO_DROPLET_IPV4__`) | [ ] |
| `SSH_USER` (= `__DO_SSH_USER__`) | [ ] |
| `SSH_PRIVATE_KEY` | [ ] |
| `SSH_KNOWN_HOSTS` (recomendado) | [ ] |

## Checklist post-provisión

- [ ] Droplet creado y accesible por SSH
- [ ] Cloud Firewall aplicado (22, 80, 443; sin 5432/8080)
- [ ] DNS de `__DO_API_DOMAIN__` apunta a `__DO_DROPLET_IPV4__`
- [ ] `.env.prod` en servidor (`chmod 600`), sin subir a git
- [ ] Pila Compose prod levantada (Caddy + API + Postgres)
- [ ] Smoke HTTPS OK ([`smoke-https.sh`](smoke-https.sh))
- [ ] Puertos 5432 y 8080 no accesibles desde Internet
- [ ] Secretos GitHub configurados para workflow `deploy-prod.yml`
