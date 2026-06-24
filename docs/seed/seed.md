# Seed de datos de prueba

Guía del script [`seed.sh`](../seed.sh): carga clientes, locales y platos en la API usando **endpoints REST**. Pensado para desarrollo local, pruebas manuales y demos.

## Qué hace el script

1. **Admin** — login y, si hace falta, cambio de contraseña a `Secret1!` con `PUT /administradores/yo`.
2. **Clientes (4)** — registro, verificación de correo y bloqueo de cuenta vía `PUT /administradores/usuarios/{id}/bloquear` según el caso.
3. **Locales (12)** — registro, aprobación o rechazo de solicitud por admin, disponibilidad operativa y bloqueo de cuenta vía el mismo endpoint.
4. **Platos (120)** — 30 por cada local con solicitud **APROBADO** (18 disponibles, 12 no disponibles), con nombres y categorías reales del catálogo inicial.
5. **Pedidos (40)** — cubriendo los 5 estados posibles en los 2 locales APROBADO + HABILITADO, con la fecha real de ejecución del script. Detalle en la sección [Pedidos](#pedidos-40).

La mayoría de las operaciones van por HTTP (`curl`). PostgreSQL se usa dentro de Docker (`docker exec sabore-db psql`) para leer el código de verificación y para actualizar estados y fechas de pedidos (acciones sin endpoint disponible).

Para bloquear cuentas, el script obtiene el `id` con `GET /administradores/clientes` o `GET /administradores/locales` (filtro `email`) y llama a `PUT /administradores/usuarios/{id}/bloquear?incluirFoto=false` con JWT de administrador. Detalle en [API — listados y bloqueo](api.md#gestión-de-clientes-y-locales-listados-y-bloqueo-de-cuenta).

El script **no es destructivo**: si ya existen usuarios seed (`<slug>@sabore.com` o el prefijo plus-addressing de `--email`), aborta sin borrar nada.

## Imágenes placeholder

El directorio `docs/seed/` contiene tres imágenes que el script sube automáticamente al crear cada entidad:

| Archivo | Usado en |
|---------|----------|
| `avatar-cliente.jpg` | Avatar de cada cliente registrado (`imagen` en `/registrar-cliente`) |
| `avatar-local.jpg` | Avatar de cada local registrado (`imagen` en `/registrar-local`) |
| `plato.jpg` | Imagen de cada plato creado (`imagen` en `/locales/yo/platos`) |

Las imágenes se pasan como `Content-Type: image/jpeg`. El API valida extensión y tipo MIME, no el contenido binario.

## Prerrequisitos

| Requisito | Detalle |
|-----------|---------|
| Docker | Daemon corriendo (`docker info`) |
| Contenedor `sabore-db` | `docker compose up` o `docker compose -f docker-compose.dev.yml up -d` |
| API | `./mvnw spring-boot:run` o pila Compose completa |
| Herramientas | `bash`, `curl` |
| `.env` | Con `APP_TOMTOM_API_KEY` válida (geocodificación en registro) |

## Uso

```bash
chmod +x seed.sh   # una sola vez

./seed.sh --env .env

# Seed mínimo para desarrollo rápido:
./seed.sh --quick --env .envcodigo_verificacion

# Plus-addressing con tu email real (ej. Gmail):
./seed.sh --email tu@gmail.com --env .env
./seed.sh --quick --email tu@gmail.com --env .env
```

### Opciones

| Flag | Obligatorio | Descripción |
|------|-------------|-------------|
| `--env` | Sí | Ruta al `.env` del repo |
| `--quick` | No | Seed mínimo: solo `c-habilitado` y `l-aprobado-hab-disp` con 5 pedidos (uno por estado). Mucho más rápido para desarrollo. Compatible con `--email`. |
| `--email` | No | Activa plus-addressing: `tu+<slug>@dominio`. Sin flag: `<slug>@sabore.com` |
| `--base-url` | No | URL de la API (default: `APP_BASE_URL` o `http://localhost:8080`) |
| `--admin-email` | No | Admin (default: `APP_ADMIN_EMAIL` o `admin@sabore.com`) |
| `--admin-initial-password` | No | Contraseña **actual** del admin para el primer login (default: `sabore`). Alias: `--admin-password` |
| `--db-container` | No | Contenedor Postgres (default: `sabore-db`) |

### Contraseñas tras el seed

| Cuenta | Contraseña |
|--------|------------|
| Todos los clientes y locales seed | `Secret1!` |
| Administrador | `Secret1!` (el script la fija vía API si aún no lo estaba) |

## Cómo se arman los emails

**Sin `--email`** (default): cada usuario usa su slug como local-part:

```text
<slug>@sabore.com
```

Ejemplo: slug `c-habilitado` → `c-habilitado@sabore.com`.

**Con `--email`**: plus-addressing sobre el email que pasaste:

```text
tu+<slug>@dominio
```

Ejemplo con `--email fulano@gmail.com` y slug `c-habilitado` → `fulano+c-habilitado@gmail.com`.

---

## Emails para copiar

### Default (`./seed.sh --env .env`)

```text
c-habilitado@sabore.com
c-noverificado@sabore.com
c-bloqueado@sabore.com
c-bloqueado-noverificado@sabore.com
l-pendiente-hab-nodisp@sabore.com
…
l-aprobado-bloq-nodisp@sabore.com
```

### Clientes (4)

```text
c-habilitado@sabore.com
c-noverificado@sabore.com
c-bloqueado@sabore.com
c-bloqueado-noverificado@sabore.com
```

| Email | Verificado | Cuenta |
|-------|------------|--------|
| `c-habilitado@sabore.com` | Sí | Habilitada |
| `c-noverificado@sabore.com` | No | Habilitada |
| `c-bloqueado@sabore.com` | Sí | Bloqueada |
| `c-bloqueado-noverificado@sabore.com` | No | Bloqueada |

### Locales (12)

```text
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
```

| Slug | Solicitud | Cuenta | Operativo* | Platos |
|------|-----------|--------|------------|--------|
| `l-pendiente-hab-nodisp` | PENDIENTE | Habilitada | — | — |
| `l-pendiente-hab-disp` | PENDIENTE | Habilitada | — | — |
| `l-pendiente-bloq-nodisp` | PENDIENTE | Bloqueada | — | — |
| `l-pendiente-bloq-disp` | PENDIENTE | Bloqueada | — | — |
| `l-rechazado-hab-nodisp` | RECHAZADO | Habilitada | — | — |
| `l-rechazado-hab-disp` | RECHAZADO | Habilitada | — | — |
| `l-rechazado-bloq-nodisp` | RECHAZADO | Bloqueada | — | — |
| `l-rechazado-bloq-disp` | RECHAZADO | Bloqueada | — | — |
| `l-aprobado-hab-disp` | APROBADO | Habilitada | Disponible | 30 |
| `l-aprobado-hab-nodisp` | APROBADO | Habilitada | No disponible | 30 |
| `l-aprobado-bloq-disp` | APROBADO | Bloqueada | Disponible | 30 |
| `l-aprobado-bloq-nodisp` | APROBADO | Bloqueada | No disponible | 30 |

\*Disponibilidad operativa (`estaDisponible`) solo aplica vía API en locales **APROBADO**.

### Administrador

No usa plus-addressing. Por defecto:

```text
admin@sabore.com
```

Contraseña tras el seed: `Secret1!`.

### Locales aprobados — platos

Cada local aprobado recibe **30 platos propios** con nombres únicos (**120 platos distintos** en total), repartidos en las categorías globales que carga la API al arrancar (ids 1–6):

| Id | Categoría |
|----|-----------|
| 1 | Carnes |
| 2 | Pastas |
| 3 | Pizzas |
| 4 | Hamburguesas |
| 5 | Ensaladas |
| 6 | Postres |

En todos los menús: 5 platos por categoría; **18** con `estaDisponible: true` y **12** con `false` (los dos últimos de cada categoría).

| Local (slug) | Ejemplos de platos |
|--------------|-------------------|
| `l-aprobado-hab-disp` | Chivito al plato, Ravioles de ricota, Margherita clásica, Clásica Sabore, César con pollo, Chocotorta casera |
| `l-aprobado-hab-nodisp` | Picanha con chimichurri, Sorrentinos de jamón, Romana con anchoas, Uruguaya con frita, Griega con feta, Alfajor de maicena |
| `l-aprobado-bloq-disp` | Osobuco braseado, Gnocchi gorgonzola, Muzza con orégano, Manhattan cebolla crujiente, César de camarones, Lemon pie |
| `l-aprobado-bloq-nodisp` | Pamplona de pollo, Malfatti de espinaca, Pizza Detroiter, Onion smash, Niçoise clásica, Selva negra |

El listado completo está en [`seed.sh`](../seed.sh) (`SEED_PLATOS_MENU_A` … `SEED_PLATOS_MENU_D`).

Todos los locales seed aceptan **DEBITO**, **CREDITO**, **EFECTIVO** y **MERCADO_PAGO**.

---

## Pedidos

### Modo `--quick` (5 pedidos)

Solo `c-habilitado` contra `l-aprobado-hab-disp`, uno por cada estado:

| Estado | Método de pago |
|--------|---------------|
| EN_ESPERA | EFECTIVO |
| ENTREGADO (accept) | DEBITO |
| ENTREGADO | CREDITO |
| RECHAZADO | EFECTIVO |
| CANCELADO | DEBITO |

El CANCELADO lo genera el propio cliente vía `PATCH /clientes/yo/pedidos/{id}/cancelar`. El segundo ENTREGADO lo produce el local con `POST /locales/yo/pedidos/{id}/accept`; ENTREGADO y RECHAZADO restantes se fijan en BD.

### Modo completo (40 pedidos)

**40 pedidos** entre los 4 clientes y los 2 locales APROBADO + HABILITADO (`l-aprobado-hab-disp` y `l-aprobado-hab-nodisp`). Las fechas reflejan el momento real de ejecución del script.

#### Distribución por cliente

| Cliente | Local | Pedidos | Estados |
|---------|-------|---------|---------|
| `c-habilitado` | `l-aprobado-hab-disp` | 5 | EN_ESPERA, ENTREGADO (accept), ENTREGADO, RECHAZADO, CANCELADO |
| `c-habilitado` | `l-aprobado-hab-nodisp` | 5 | ENTREGADO ×2, RECHAZADO, CANCELADO, EN_ESPERA |
| `c-noverificado` | `l-aprobado-hab-disp` | 5 | ENTREGADO ×2, RECHAZADO, CANCELADO, EN_ESPERA |
| `c-noverificado` | `l-aprobado-hab-nodisp` | 5 | ENTREGADO ×2, RECHAZADO, CANCELADO, EN_ESPERA |
| `c-bloqueado` | `l-aprobado-hab-disp` | 5 | ENTREGADO ×2, RECHAZADO ×2, CANCELADO |
| `c-bloqueado` | `l-aprobado-hab-nodisp` | 5 | ENTREGADO, RECHAZADO ×2, CANCELADO, EN_ESPERA |
| `c-bloqueado-noverificado` | `l-aprobado-hab-disp` | 5 | ENTREGADO ×3, RECHAZADO, CANCELADO |
| `c-bloqueado-noverificado` | `l-aprobado-hab-nodisp` | 5 | ENTREGADO, RECHAZADO, CANCELADO ×2, EN_ESPERA |

#### Cómo se generan los pedidos

- **c-habilitado en `l-aprobado-hab-disp` (5 pedidos, API):** Los pedidos test se crean vía `POST /clientes/yo/pedidos`. El CANCELADO lo produce el cliente con `PATCH /clientes/yo/pedidos/{id}/cancelar`; un ENTREGADO lo produce el local con `POST /locales/yo/pedidos/{id}/accept`; el otro ENTREGADO y RECHAZADO se fijan en BD.
- **c-habilitado en `l-aprobado-hab-nodisp` (5 pedidos, API):** El script activa temporalmente la disponibilidad de ese local (`PUT /locales/yo/disponibilidad/activar`), crea los 5 pedidos y la desactiva de nuevo (`/cerrar`). El local vuelve a su estado NO_DISPONIBLE al finalizar.
- **Otros 3 clientes (30 pedidos, BD):** Los clientes bloqueados o no verificados no pueden autenticarse, por lo que sus pedidos se insertan directamente con `INSERT INTO pedidos` + `items_pedido`. Los precios se calculan desde los platos reales en BD para mantener consistencia de datos.
- **Fechas:** Todos los pedidos conservan la fecha real del momento de ejecución del script.

---

## Bloque listo para pegar

Default (`./seed.sh --env .env`):

```text
# Clientes — contraseña Secret1!
c-habilitado@sabore.com
c-noverificado@sabore.com
c-bloqueado@sabore.com
c-bloqueado-noverificado@sabore.com

# Locales — contraseña Secret1!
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

# Admin — contraseña Secret1!
admin@sabore.com
```

## Errores frecuentes

| Mensaje | Causa probable |
|---------|----------------|
| `Docker no está corriendo` | Iniciá Docker Desktop o el daemon |
| `El contenedor sabore-db no está corriendo` | Levantá Postgres con Compose |
| `Ya existen usuarios seed` | Limpiá los usuarios seed en BD o usá otro `--email` |
| `Login fallido para admin@…` | Pasá la contraseña actual con `--admin-initial-password` |
| HTTP 400/422 en registro | Revisá `APP_TOMTOM_API_KEY` y que la API esté arriba |

## Ver también

- [Desarrollo local](development.md) — bucle dev y variables de entorno
- [API y OpenAPI](api.md) — endpoints usados por el seed
- [Docker](docker.md) — Compose y contenedor `sabore-db`
