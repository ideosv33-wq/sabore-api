# Requisitos del servidor (MVP)

Despliegue pensado para **un solo VPS** con Docker Compose (app + BD + proxy en el mismo host). Proveedor agnóstico (Hetzner, DigitalOcean, Linode, AWS EC2, etc.).

### DigitalOcean Droplet

En DO, planes típicos (placeholders en [digitalocean-droplet.md](digitalocean-droplet.md)):

| Uso | Size slug sugerido | RAM |
|-----|-------------------|-----|
| Mínimo ajustado | `__DO_DROPLET_SIZE__` → `s-2vcpu-4gb` | 4 GB |
| Recomendado MVP | `s-2vcpu-8gb` | 8 GB |

Guía SysAdmin: [digitalocean-droplet.md](digitalocean-droplet.md).

## Hardware recomendado

| Recurso | Recomendado (MVP) | Mínimo ajustado |
|---------|-------------------|-----------------|
| vCPU | 2–4 | 2 |
| RAM | **8 GB** | 4 GB (con límites estrictos abajo) |
| Disco | **40–80 GB SSD** | 20 GB SSD |
| Red | 100 Mbps o más | Suficiente para API REST + uploads |

### Por qué 8 GB RAM

- **PostgreSQL:** ~512 MB–1 GB en reposo; más con conexiones y caché.
- **JVM (Spring Boot):** ~300–600 MB en reposo; picos bajo carga o uploads multipart grandes (hasta **310 MB** por petición según [`application.properties`](../../src/main/resources/application.properties)).
- **Caddy:** impacto bajo.
- **SO + Docker:** ~1 GB de margen.

En **4 GB**, definí límites en Compose y heap JVM explícito (ver abajo).

## Software en el host

- Linux amd64 o arm64 (imágenes Alpine compatibles).
- **Docker Engine** 24+ y **Compose plugin** v2.
- `git` para clonar el repositorio en el servidor (MVP con build en el host).
- Opcional: `ufw` o firewall del proveedor.

## Límites sugeridos en contenedores

Valores documentados en [`docker-compose.prod.yml`](../../docker-compose.prod.yml) (sección `deploy.resources`):

| Servicio | Límite memoria sugerido |
|----------|-------------------------|
| `sabore-app` | 2 GB |
| `sabore-db` | 1 GB |
| `sabore-proxy` | 256 MB |

### JVM en host de 4 GB

Añadí en `.env.prod` (opcional, documentado en [variables-entorno.md](variables-entorno.md)):

```bash
JAVA_TOOL_OPTIONS=-Xms256m -Xmx768m
```

Ajustá según monitoreo; evita OOM del kernel cuando lleguen requests multipart grandes.

## Disco

Reservá espacio para:

- Imágenes Docker (~1 GB tras build).
- Volumen `sabore-db-data` (crece con usuarios y datos).
- Volumen `sabore-app-uploads` (fotos; hasta 10 MB por archivo en reglas actuales).
- Certificados y logs de Caddy.

## Cuándo escalar (fuera del MVP)

- Separar PostgreSQL a un servicio gestionado o segundo VPS.
- Registry de imágenes + despliegue sin `docker build` en producción.
- Almacenamiento compartido (S3/NFS) si hay varias réplicas de `sabore-app`.

Roadmap en [operaciones.md](operaciones.md#fase-2-post-mvp).
