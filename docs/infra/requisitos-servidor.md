# Requisitos del servidor (MVP)

Un **VPS KVM Hostinger** con Docker Compose: `sabore-app` + `sabore-db` + `sabore-proxy` (Caddy). Guía: [hostinger-vps.md](hostinger-vps.md).

## Planes Hostinger KVM

Precios USD orientativos (promo con pago adelantado; ver hPanel para renovación).

| Plan | vCPU | RAM | Disco | Promo ≈/mes | Renovación ≈/mes | Prod Sabore |
|------|------|-----|-------|---------------|------------------|-------------|
| KVM 1 | 1 | 4 GB | 50 GB NVMe | $6.49 | $11.99 | Mínimo (heap JVM acotado) |
| KVM 2 | 2 | 8 GB | 100 GB NVMe | $8.99 | $14.99 | **Recomendado** |
| KVM 4+ | 4+ | 16+ GB | 200+ GB | — | — | Tráfico alto |

**No usar** planes con menos de 4 GB RAM para la pila completa.

Dominio `.com`: a menudo 1 año incluido con VPS anual; un dominio basta para `api.` y futuro `app.`. DNS en hPanel.

## Hardware (resumen)

| Recurso | Recomendado | Mínimo |
|---------|-------------|--------|
| vCPU | 2 | 1 |
| RAM | 8 GB | 4 GB |
| Disco | 80–100 GB NVMe | 50 GB |

### RAM en la práctica

- Postgres ~0,5–1 GB; JVM ~0,3–0,6 GB reposo, picos multipart hasta **310 MB**/request ([`application.properties`](../../src/main/resources/application.properties)).
- Límites Compose: app 2G, db 1G, proxy ~256M ([`docker-compose.prod.yml`](templates/docker-compose.prod.yml)).

En **KVM 1** (4 GB host), en `.env.prod`:

```bash
JAVA_TOOL_OPTIONS=-Xms256m -Xmx768m
```

## Software

- Ubuntu 24.04, Docker Engine 24+, Compose v2, `git`.
- Firewall hPanel + UFW ([`templates/hostinger-firewall.md`](templates/hostinger-firewall.md)).

## Disco

Reservar: imágenes Docker (~1 GB), `sabore-db-data`, `sabore-app-uploads` (hasta 10 MB/archivo), certificados Caddy.

## Escalado (post-MVP)

Ver [operaciones.md](operaciones.md#fase-2-post-mvp): imagen en registry, Flyway, BD en otro VPS, etc.
