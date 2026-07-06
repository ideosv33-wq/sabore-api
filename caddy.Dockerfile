# Imagen de Caddy con el plugin de rate limiting (github.com/mholt/caddy-ratelimit),
# que NO viene en la imagen oficial caddy:2-alpine. Se usa para limitar por IP los
# endpoints de login (ALTO-8). Ver Caddyfile y docs/docker.md.
#
# Solo se construye en el VPS (servicio `caddy`, profile `prod`):
#   docker compose --profile prod build caddy
FROM caddy:2-builder-alpine AS builder
RUN xcaddy build \
    --with github.com/mholt/caddy-ratelimit

FROM caddy:2-alpine
COPY --from=builder /usr/bin/caddy /usr/bin/caddy
