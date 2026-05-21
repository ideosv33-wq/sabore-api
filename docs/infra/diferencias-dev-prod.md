# Diferencias desarrollo vs producción

Esta tabla evita mezclar comandos del día a día con el despliegue MVP.

## Comandos

| Acción | Desarrollo (sin cambios) | Producción MVP |
|--------|--------------------------|----------------|
| Solo Postgres para `./mvnw spring-boot:run` | `docker compose -f docker-compose.dev.yml up -d` | No usar en el VPS |
| Pila API + BD local | `docker compose up --build` | No usar en el VPS |
| API en host + BD en Docker | `.env` + `export JWT_SECRET=...` + `./mvnw spring-boot:run` | No usar en el VPS |
| Pila prod con HTTPS | — | `docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod up -d --build` |
| Parar prod | — | `docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod down` |
| Logs prod | — | `docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod logs -f sabore-app` |

## Archivos de entorno

| Archivo | Uso |
|---------|-----|
| `.env` | Desarrollo; copiado de [`.env.example`](../../.env.example) |
| `.env.prod` | Servidor; copiado de [`.env.prod.example`](templates/.env.prod.example) |

Ambos están en `.gitignore`.

## Puertos en el host

| Puerto | Dev (`docker-compose.yml`) | Prod (merge prod) |
|--------|----------------------------|-------------------|
| 8080 | Publicado (`0.0.0.0:8080`) | No publicado |
| 5432 | Publicado | No publicado |
| 80 / 443 | No | Publicados (Caddy) |

## Spring y API docs

| Aspecto | Dev | Prod |
|---------|-----|------|
| Perfil | Por defecto (o local) | `SPRING_PROFILES_ACTIVE=prod` |
| DDL Hibernate | `update` por defecto | `update` (perfil `prod`) |
| Swagger UI / `/openapi.json` | Habilitado | Habilitado (mismas rutas; en prod vía HTTPS y `API_DOMAIN`) |
| CORS | localhost / LAN en properties | `APP_CORS_ALLOWED_ORIGINS` del dominio real |

## Proxy y TLS

| | Dev | Prod |
|---|-----|------|
| HTTPS | No (HTTP directo a 8080) | Sí, Caddy |
| Certificados | — | Let's Encrypt (volumen Caddy) |

## Documentación a leer

| Rol | Guías |
|-----|--------|
| Desarrollador diario | [`development.md`](../development.md), [`docker.md`](../docker.md) |
| Operador / deploy | [`infra/README.md`](README.md) y [runbook-despliegue.md](runbook-despliegue.md) |

No es necesario que quien solo desarrolla local lea `docs/infra/`.
