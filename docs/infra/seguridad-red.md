# Seguridad de red (MVP)

Objetivo: **solo la API es alcanzable desde Internet**, con HTTPS. PostgreSQL y el puerto HTTP interno de la JVM no están expuestos.

## Capas de defensa

```mermaid
flowchart LR
  subgraph public [Internet]
    Client[Cliente / SPA]
  end
  subgraph host [VPS]
    FW[Firewall UFW]
    Caddy[sabore-proxy :443]
    App[sabore-app :8080 red interna]
    DB[sabore-db :5432 red interna]
  end
  Client --> FW
  FW -->|allow 443 80| Caddy
  Caddy --> App
  App --> DB
```

## Firewall del host

Firewall **hPanel** ([`templates/hostinger-firewall.md`](templates/hostinger-firewall.md)) y en el host [`templates/ufw-rules.sh`](templates/ufw-rules.sh):

| Puerto | Protocolo | Origen | Uso |
|--------|-----------|--------|-----|
| 22 | TCP | Tu IP / bastión | SSH (restringir si es posible) |
| 80 | TCP | `0.0.0.0/0` | HTTP → redirect ACME / HTTPS |
| 443 | TCP | `0.0.0.0/0` | API HTTPS |
| 5432 | — | **Denegado** | PostgreSQL |
| 8080 | — | **Denegado** | API directa |

Comprobación desde fuera del VPS:

```bash
nc -zv TU_IP_PUBLICA 5432   # debe fallar / timeout
nc -zv TU_IP_PUBLICA 8080   # debe fallar / timeout
curl -sI "https://api.tudominio.com/login" -X OPTIONS  # debe responder vía Caddy
```

## Docker Compose en prod

El override [`docker-compose.prod.yml`](templates/docker-compose.prod.yml):

- Quita `ports` de `sabore-db` y `sabore-app` (`!reset []`).
- Publica solo `80` y `443` en `sabore-proxy`.

Así, aunque el firewall falle parcialmente, la BD no queda mapeada al host.

## TLS

- Caddy obtiene certificados Let's Encrypt automáticamente si `API_DOMAIN` apunta al servidor y el puerto 80 está accesible.
- Renovación gestionada por Caddy (volumen `sabore-caddy-data`).

## Secretos

| Secreto | Regla |
|---------|--------|
| `.env.prod` | Solo en el servidor; permisos `chmod 600`; **no** en git |
| `JWT_SECRET` | Aleatorio largo; rotación planificada implica invalidar tokens activos |
| `POSTGRES_PASSWORD` | Fuerte; distinta de desarrollo |
| `APP_ADMIN_INITIAL_PASSWORD` | Cambiar tras el primer acceso; no reutilizar en otros entornos |

Generación:

```bash
openssl rand -hex 32
```

## CORS

En prod:

- `APP_CORS_ALLOWED_ORIGINS`: front desplegado (p. ej. `https://app.tudominio.com`).
- Patrones en [`application-prod.properties`](../../src/main/resources/application-prod.properties) (`app.cors.allowed-origin-patterns`): permiten a devs usar **Expo Web** en `http://localhost:8081` y `http://<IP-LAN>:8081` sin listar cada IP. El comodín `http://*:8081` cubre orígenes en puerto 8081 cuando la IP cambia.

No uses el esquema `exp://` en CORS (no es un origen navegador válido).

## Perfil Spring `prod`

Con `SPRING_PROFILES_ACTIVE=prod`:

- `spring.jpa.hibernate.ddl-auto=update` — alinea tablas/columnas con las entidades en cada arranque (no borra datos).
- SpringDoc / Swagger UI **habilitados** (`/openapi.json`, `/swagger-ui.html`) — documentación y contrato OpenAPI públicos en el mismo host que la API. Aceptable en proyecto estudiantil; en prod estricta conviene desactivarlos o protegerlos con Basic auth en Caddy.

URLs tras el deploy (sustituí el dominio):

- `https://api.tudominio.com/swagger-ui.html`
- `https://api.tudominio.com/openapi.json`

## SSH

- Acceso por clave pública; desactivar login por contraseña si el proveedor lo permite.
- Usuario no root para operar Compose; `sudo` solo cuando haga falta.

## Rutas públicas de la API

Definidas en [`SecurityConfig`](../../src/main/java/com/sabore/config/security/SecurityConfig.java). Cualquier otra ruta puede requerir JWT. Revisá [`api.md`](../api.md) tras cada release.

No confundas “público en la app” con “debe estar sin WAF”: en el futuro podés añadir rate limiting en Caddy o un CDN.

## Administrador inicial

Si `APP_ADMIN_EMAIL` / `APP_ADMIN_INITIAL_PASSWORD` crean el usuario id=1 en BD vacía, **rotá la contraseña** tras el primer login y documentá el procedimiento para desactivar el seed en releases futuros.
