# Seed de datos de prueba

[`seed.sh`](../../seed.sh) carga usuarios, menús, pedidos y postventa vía **REST**. Uso típico: desarrollo local y demos.

**No es destructivo:** si ya existen usuarios seed, aborta sin borrar nada.

## Prerrequisitos

Docker con `sabore-db`, API levantada, `.env` con `APP_TOMTOM_API_KEY` válida. Herramientas: `bash`, `curl`, `docker` y utilidades Unix habituales (Git Bash/WSL en Windows).

Imágenes en `docs/seed/` (avatares y `platos/plato1.jpg`–`plato5.jpg`, una al azar por plato).

## Uso

```bash
chmod +x seed.sh   # una sola vez
./seed.sh --env .env
./seed.sh --quick --env .env                    # mínimo: 1 cliente, 3 locales
./seed.sh --email tu@gmail.com --env .env       # plus-addressing: tu+<slug>@dominio
```

| Flag | Descripción |
|------|-------------|
| `--env` | Ruta al `.env` (**obligatorio**) |
| `--quick` | 1 cliente + 3 locales aprobados/disponibles |
| `--email` | Plus-addressing; sin flag: `<slug>@sabore.com` |
| `--base-url` | Default: `APP_BASE_URL` o `http://localhost:8080` |
| `--admin-email` | Default: `admin@sabore.com` |
| `--admin-initial-password` | Contraseña actual del admin (default: `sabore`) |

**Contraseña de todas las cuentas seed (y admin tras el script):** `Secret1!`

Al terminar imprime una tabla **Reporte** por usuario. La lógica completa está en el script; acá solo el mapa de cuentas.

## Qué crea (modo completo)

| Recurso | Cantidad | Notas |
|---------|----------|-------|
| Clientes | 64 | 4 fijos + `c-habilitado-2` … `c-habilitado-61` |
| Locales | 14 | Slug = estado (pendiente/rechazado/aprobado × hab/bloq × disp/nodisp) |
| Platos | 180 | 30 por local **APROBADO** (menús en `SEED_PLATOS_MENU_*` del script) |
| Promociones | 15 | 5 en cada local aprobado, habilitado y disponible |
| Pedidos | variable | Mapa de calor: más pedidos cuanto más cerca cliente–local (máx. 12 km) |
| Favoritos / reclamos / calificaciones | variable | Sobre clientes con pedidos; detalle en [`seed.sh`](../../seed.sh) |

Modo `--quick`: 1 cliente, 3 locales (`l-aprobado-hab-disp*`), misma lógica de pedidos/postventa acotada.

PostgreSQL (`docker exec sabore-db psql`) solo para lo que no tiene endpoint: verificar clientes, marcar pedidos ENTREGADO y ajustes temporales de locales durante pedidos.

## Emails

Patrón: `<slug>@sabore.com`. El slug describe el escenario (`c-habilitado`, `l-aprobado-bloq-disp`, etc.).

### Clientes fijos

| Email | Verificado | Cuenta |
|-------|------------|--------|
| `c-habilitado@sabore.com` | Sí | Habilitada |
| `c-noverificado@sabore.com` | No | Habilitada |
| `c-bloqueado@sabore.com` | Sí | Bloqueada |
| `c-bloqueado-noverificado@sabore.com` | No | Bloqueada |

Extra: `c-habilitado-2@sabore.com` … `c-habilitado-61@sabore.com` (habilitados, direcciones Montevideo).

### Locales (14)

| Slug | Nombre | Solicitud | Cuenta | Disp. | Platos |
|------|--------|-----------|--------|-------|--------|
| `l-pendiente-hab-nodisp` | El Fogón Criollo | PENDIENTE | Hab. | — | — |
| `l-pendiente-hab-disp` | La Pasiva del Prado | PENDIENTE | Hab. | — | — |
| `l-pendiente-bloq-nodisp` | Parrilla Don Horacio | PENDIENTE | Bloq. | — | — |
| `l-pendiente-bloq-disp` | Café Montevideo | PENDIENTE | Bloq. | — | — |
| `l-rechazado-hab-nodisp` | Sushi del Puerto | RECHAZADO | Hab. | — | — |
| `l-rechazado-hab-disp` | Pizzería Bella Vista | RECHAZADO | Hab. | — | — |
| `l-rechazado-bloq-nodisp` | Empanadas del Sur | RECHAZADO | Bloq. | — | — |
| `l-rechazado-bloq-disp` | Barrio Chino Express | RECHAZADO | Bloq. | — | — |
| `l-aprobado-hab-disp` | Chivito y Cía | APROBADO | Hab. | Sí | 30 |
| `l-aprobado-hab-nodisp` | La Cocina de Ana | APROBADO | Hab. | No | 30 |
| `l-aprobado-bloq-disp` | Parrilla El Tano | APROBADO | Bloq. | Sí | 30 |
| `l-aprobado-bloq-nodisp` | Rincón Vegano | APROBADO | Bloq. | No | 30 |
| `l-aprobado-hab-disp-2` | Don Bistró | APROBADO | Hab. | Sí | 30 |
| `l-aprobado-hab-disp-3` | Sabores del Río | APROBADO | Hab. | Sí | 30 |

Admin: `admin@sabore.com`.

### Bloque para copiar

```text
# Clientes — Secret1!
c-habilitado@sabore.com
c-noverificado@sabore.com
c-bloqueado@sabore.com
c-bloqueado-noverificado@sabore.com
# + c-habilitado-2 … c-habilitado-61

# Locales — Secret1!
l-pendiente-hab-nodisp@sabore.com
l-pendiente-hab-disp@sabore.com
l-pendiente-bloq-nodisp@sabore.com
l-pendiente-bloq-disp@sabore.com
l-rechazado-hab-nodisp@sabore.com
l-rechazado-hab-disp@sabore.com
l-rechazado-bloq-nodisp@sabore.com
l-rechazado-bloq-disp@sabore.com
l-aprobado-hab-disp@sabore.com
l-aprobado-hab-nodisp@sabore.com
l-aprobado-bloq-disp@sabore.com
l-aprobado-bloq-nodisp@sabore.com
l-aprobado-hab-disp-2@sabore.com
l-aprobado-hab-disp-3@sabore.com

# Admin — Secret1!
admin@sabore.com
```

## Errores frecuentes

| Mensaje | Qué hacer |
|---------|-----------|
| Dependencias faltantes | Instalar herramientas listadas; en Windows usar Git Bash/WSL |
| `sabore-db` no corre | `docker compose up` |
| Esquema inexistente | Levantar la API primero |
| Ya existen usuarios seed | Vaciar BD (`docker compose down -v`) o usar otro `--email` |
| Login admin fallido | `--admin-initial-password` con la contraseña actual |
| HTTP 400/422 en registro | Revisar `APP_TOMTOM_API_KEY` y que la API responda |

## Ver también

- [Desarrollo local](../development.md)
- [API](../api.md)
- [Docker](../docker.md)
