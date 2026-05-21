# Inventario de producción (plantilla)

Copiá a wiki/ticket y reemplazá `__HST_*__` al provisionar Hostinger. **No** commitear secretos.

## Cuenta Hostinger

| Campo | Valor |
|-------|--------|
| Cuenta | __HST_ACCOUNT_NAME__ |
| SysAdmin | __HST_SYSADMIN_CONTACT__ |
| Desarrollo | __HST_DEV_CONTACT__ |

## VPS KVM

| Campo | Valor |
|-------|--------|
| Nombre (`__HST_VPS_NAME__`) | __HST_VPS_NAME__ |
| Datacenter (`__HST_DATACENTER__`) | __HST_DATACENTER__ |
| Plan (`__HST_VPS_PLAN__`) | __HST_VPS_PLAN__ |
| IPv4 (`__HST_VPS_IPV4__`) | __HST_VPS_IPV4__ |
| SO | Ubuntu 24.04 LTS |
| Creado | __HST_VPS_CREATED_AT__ |

## DNS

| Campo | Valor |
|-------|--------|
| `__HST_API_DOMAIN__` | __HST_API_DOMAIN__ |
| A → IP | [ ] confirmado |
| `__HST_FRONT_ORIGIN__` (CORS futuro) | __HST_FRONT_ORIGIN__ |

## Servidor

| Campo | Valor |
|-------|--------|
| Repo (`__HST_SERVER_PATH__`) | __HST_SERVER_PATH__ |
| SSH (`__HST_SSH_USER__`) | __HST_SSH_USER__ |
| Clave local | __HST_SSH_KEY_NAME__ |
| Fingerprint | __HST_SSH_HOST_FINGERPRINT__ |
| Rama | `prod` |
| Repo GitHub | __HST_GITHUB_REPO__ |

## Backups / deploy

| Campo | Valor |
|-------|--------|
| `__HST_BACKUP_PATH__` | __HST_BACKUP_PATH__ |
| Cron BD | [ ] |
| Último commit | __HST_DEPLOYED_COMMIT__ |
| Último deploy | __HST_LAST_DEPLOY_AT__ |
| Método | __HST_DEPLOY_METHOD__ |

## GitHub Actions

| Secret | OK |
|--------|-----|
| `SSH_HOST` | [ ] |
| `SSH_USER` | [ ] |
| `SSH_PRIVATE_KEY` | [ ] |
| `SSH_KNOWN_HOSTS` | [ ] |

## Checklist

- [ ] VPS + SSH + firewall (22, 80, 443)
- [ ] DNS `__HST_API_DOMAIN__` → `__HST_VPS_IPV4__`
- [ ] `.env.prod` (`chmod 600`)
- [ ] Compose prod arriba
- [ ] Smoke [`smoke-https.sh`](smoke-https.sh)
- [ ] 5432/8080 cerrados desde Internet
