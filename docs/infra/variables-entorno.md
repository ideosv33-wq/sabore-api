# Variables de entorno (producción)

Referencia para el archivo **`.env.prod`** usado con:

```bash
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod up -d
```

Plantilla versionada: [`.env.prod.example`](templates/.env.prod.example) (copiar a `.env.prod` en la raíz del repo en el servidor).

## Obligatorias en producción

| Variable | Ejemplo / notas |
|----------|-----------------|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `JWT_SECRET` | Salida de `openssl rand -hex 32`; nunca el valor de ejemplo |
| `POSTGRES_USER` | Identificador SQL válido (sin guiones) |
| `POSTGRES_PASSWORD` | Cadena fuerte, distinta de dev |
| `POSTGRES_DB` | p. ej. `sabore` |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://sabore-db:5432/sabore` |
| `SPRING_DATASOURCE_USERNAME` | Igual que `POSTGRES_USER` si compartís rol |
| `SPRING_DATASOURCE_PASSWORD` | Igual que `POSTGRES_PASSWORD` |
| `APP_CORS_ALLOWED_ORIGINS` | CSV del front en prod cuando exista (p. ej. `https://app.tudominio.com` → `__HST_FRONT_ORIGIN__`) |
| `APP_CORS_ALLOWED_ORIGIN_PATTERNS` | Opcional; en prod los patrones por defecto ya cubren devs en `:8081` (ver abajo) |
| `API_DOMAIN` | Hostname público sin esquema, p. ej. `api.tudominio.com` (Caddy) |

## Recomendadas

| Variable | Uso |
|----------|-----|
| `APP_ADMIN_EMAIL` | Email del admin inicial (solo BD vacía) |
| `APP_ADMIN_INITIAL_PASSWORD` | Contraseña inicial; rotar tras primer login |
| `APP_STORAGE_IMAGES_DIRECTORY` | Default `/data/uploads/images` (volumen Compose) |
| `JAVA_TOOL_OPTIONS` | p. ej. `-Xms256m -Xmx1536m` en VPS de 8 GB |

## No sobrescribir en prod (salvo excepción)

| Variable | Comportamiento con `prod` |
|----------|---------------------------|
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | El perfil `prod` fija `update` vía [`application-prod.properties`](../../src/main/resources/application-prod.properties). No hace falta definirla en `.env.prod` salvo que quieras otro valor explícito. |

## Variables que no deben filtrarse

- Nunca commitear `.env.prod`.
- No pegar secretos en tickets, logs ni capturas de pantalla de `docker compose config` en canales públicos.

## CORS en producción

| Origen | Configuración |
|--------|----------------|
| Devs (Expo Web, `http://localhost:8081`, LAN `:8081`) | Patrones en [`application-prod.properties`](../../src/main/resources/application-prod.properties); no listar cada IP en `.env.prod` |
| Front prod (futuro) | `APP_CORS_ALLOWED_ORIGINS` en `.env.prod` |

No usar `exp://` en CORS. Detalle: [seguridad-red.md](seguridad-red.md).

## Interpolación en Compose

`API_DOMAIN` y credenciales `POSTGRES_*` se usan en [`docker-compose.prod.yml`](templates/docker-compose.prod.yml) y en el [`Caddyfile`](templates/Caddyfile) (`{$API_DOMAIN}`). Compose sustituye variables del `--env-file` al generar la configuración.

## Desarrollo vs producción

| Archivo | Entorno |
|---------|---------|
| `.env` (gitignored) | Local / `docker compose up` sin override prod |
| `.env.prod` (gitignored) | Servidor MVP |

Ver tabla completa de comandos en [diferencias-dev-prod.md](diferencias-dev-prod.md).
