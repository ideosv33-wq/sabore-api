# Arquitectura de despliegue MVP

## Vista general

```mermaid
flowchart TB
  Internet -->|:443 HTTPS| Proxy[sabore-proxy Caddy]
  Internet -->|:80 HTTP| Proxy
  Proxy -->|sabore-net| App[sabore-app :8080]
  App -->|JDBC interno| DB[sabore-db :5432]
  App --> VolU[sabore-app-uploads]
  DB --> VolD[sabore-db-data]
```

En producción **solo** `sabore-proxy` publica puertos en el host (`80`, `443`). La aplicación Spring Boot y PostgreSQL se comunican por la red bridge `sabore-net` sin exposición a Internet.

## Servicios

| Servicio | Imagen / build | Rol |
|----------|----------------|-----|
| `sabore-proxy` | `caddy:2-alpine` | Terminación TLS, reverse proxy a la API |
| `sabore-app` | Build [`Dockerfile`](../../Dockerfile) | API REST Java 25 / Spring Boot 4 |
| `sabore-db` | `postgres:18-alpine` | Persistencia relacional |

Definición base: [`docker-compose.yml`](../../docker-compose.yml). Ajustes de prod: [`docker-compose.prod.yml`](templates/docker-compose.prod.yml).

## Red

| Recurso | Nombre | Alcance |
|---------|--------|---------|
| Red Docker | `sabore-net` | Bridge; solo contenedores del proyecto |
| Hostname JDBC | `sabore-db` | Resolución DNS interna de Compose |
| Hostname API (desde proxy) | `sabore-app` | Puerto 8080 dentro de la red |

## Volúmenes nombrados

| Volumen | Montaje | Contenido |
|---------|---------|-----------|
| `sabore-db-data` | `/var/lib/postgresql` en `sabore-db` | Datos PostgreSQL 18 (ver [docker.md](../docker.md#postgresql-18-y-montaje-del-volumen)) |
| `sabore-app-uploads` | `/data/uploads/images` en `sabore-app` | Imágenes subidas por la API |
| `sabore-caddy-data` | `/data` en Caddy | Certificados ACME (Let's Encrypt) |
| `sabore-caddy-config` | `/config` en Caddy | Estado de configuración de Caddy |

## Qué no sale a Internet

- **PostgreSQL** (`5432`): sin mapeo de puertos en el override de prod.
- **API JVM directa** (`8080`): sin mapeo público; el tráfico externo entra por Caddy.
- **Swagger UI** (`/swagger-ui.html`) y contrato **OpenAPI JSON** (`/openapi.json`): habilitados con `SPRING_PROFILES_ACTIVE=prod`; SpringDoc genera el JSON en `/internal/openapi-spec` y [`OpenApiJsonController`](../../src/main/java/com/sabore/config/OpenApiJsonController.java) lo publica en `/openapi.json` ([`application-prod.properties`](../../src/main/resources/application-prod.properties)); accesibles por HTTPS vía Caddy en el mismo dominio que la API.

## Rutas HTTP relevantes

La seguridad de la aplicación está en [`SecurityConfig`](../../src/main/java/com/sabore/config/security/SecurityConfig.java). Endpoints típicos para comprobar disponibilidad:

| Método | Ruta | Acceso |
|--------|------|--------|
| `POST` | `/login` | Público |
| `POST` | `/registrar-cliente` | Público (vía `anyRequest().permitAll()` y controlador actual) |
| Resto | Según anotaciones `@AutorizadoPara` | JWT cuando aplique |

Consultá el catálogo actualizado en [`api.md`](../api.md).

## Desarrollo vs producción (red)

| Aspecto | Dev (`docker compose up`) | Prod (merge + `.env.prod`) |
|---------|---------------------------|----------------------------|
| Puerto 5432 en host | Publicado | No publicado |
| Puerto 8080 en host | Publicado | No publicado (solo red interna) |
| HTTPS | No | Sí (Caddy) |
| Perfil Spring | Por defecto / local | `prod` |

Detalle de comandos: [diferencias-dev-prod.md](diferencias-dev-prod.md).
