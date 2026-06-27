# Seed de datos de prueba

Guía de los scripts [`seed.sh`](../../seed.sh) y [`seed.ps1`](../../seed.ps1): cargan clientes, locales y platos en la API usando **endpoints REST**. Pensados para desarrollo local, pruebas manuales y demos.

## Qué hace el script

1. **Admin** — login y, si hace falta, cambio de contraseña a `Secret1!` con `PUT /administradores/yo`.
2. **Clientes (4)** — registro, verificación de correo y bloqueo de cuenta vía `PUT /administradores/usuarios/{id}/bloquear` según el caso.
3. **Locales (14)** — registro, aprobación o rechazo de solicitud por admin, disponibilidad operativa y bloqueo de cuenta vía el mismo endpoint. Cada local tiene un **nombre comercial inventado** (el email conserva el slug descriptivo del estado).
4. **Platos (180)** — 30 por cada local con solicitud **APROBADO** (18 disponibles, 12 no disponibles), con nombres y categorías reales del catálogo inicial. Cada plato recibe una imagen aleatoria del pool `docs/seed/platos/`.
5. **Promociones** — en cada local **APROBADO + HABILITADO + DISPONIBLE** (`l-aprobado-hab-disp`, `l-aprobado-hab-disp-2`, `l-aprobado-hab-disp-3` en `--quick`; mismos tres en modo completo), el script crea **5 promociones** vía `POST /locales/yo/promociones` y las asocia cada una a un plato disponible (`PUT /locales/yo/platos/{id}` con `promocionIds`). Fecha de inicio aleatoria en junio/2026; fecha de fin aleatoria en agosto/2026; porcentaje y día de la semana (`diaAplica`) variados.
6. **Pedidos** — escenarios con varios estados en los locales operativos principales; luego `asegurar_pedidos_minimos` garantiza **al menos 5 pedidos por cada usuario seed** (clientes como compradores, locales como destino). Detalle en la sección [Pedidos](#pedidos).
7. **Calificaciones y reclamos** — calificaciones bidireccionales entre `c-habilitado` y los locales APROBADO+HABILITADO, y 2 reclamos (uno PROCESADO, uno EN_ESPERA). En `--quick`: 6 calificaciones (3 locales); en modo completo: 8 calificaciones (4 locales). Detalle en la sección [Calificaciones y reclamos](#calificaciones-y-reclamos).

La mayoría de las operaciones van por HTTP (`curl` en Bash; `HttpClient` en PowerShell). PostgreSQL se usa dentro de Docker (`docker exec sabore-db psql`) para sembrar códigos de verificación de clientes (sin depender de SMTP), y para actualizar estados y fechas de pedidos (acciones sin endpoint disponible).

Para bloquear cuentas, el script obtiene el `id` con `GET /administradores/clientes` o `GET /administradores/locales` (filtro `email`) y llama a `PUT /administradores/usuarios/{id}/bloquear?incluirFoto=false` con JWT de administrador. Detalle en [API — listados y bloqueo](../api.md#gestion-de-clientes-y-locales-listados-y-bloqueo-de-cuenta).

El script **no es destructivo**: si ya existen usuarios seed (`<slug>@sabore.com` o el prefijo plus-addressing de `--email`), aborta sin borrar nada.

## Imágenes placeholder

El directorio `docs/seed/` contiene las imágenes que el script sube al crear entidades:

| Archivo | Usado en |
|---------|----------|
| `avatares/avatar-cliente.jpg` | Avatar de cada cliente registrado (`imagen` en `/registrar-cliente`) |
| `avatares/avatar-local.jpg` | Avatar de cada local registrado (`imagen` en `/registrar-local`) |
| `platos/plato1.jpg` … `platos/plato5.jpg` | Imagen de cada plato creado (`imagen` en `/locales/yo/platos`); se elige **una al azar** por plato |

Las imágenes se pasan como `Content-Type: image/jpeg`. El API valida extensión y tipo MIME, no el contenido binario.

## Prerrequisitos

| Requisito | Detalle |
|-----------|---------|
| Docker | Daemon corriendo (`docker info`) |
| Contenedor `sabore-db` | `docker compose up` o `docker compose -f docker-compose.dev.yml up -d` |
| API | `./mvnw spring-boot:run` o pila Compose completa |
| Herramientas Bash | `bash`, `curl`, `docker`, `awk`, `sed`, `grep`, `tr`, `find`, `mktemp`, `cksum` (todas estándar en Linux/macOS/Git Bash) |
| Herramientas PowerShell | `powershell.exe` o `pwsh`, `docker`. Por ahora [`seed.ps1`](../../seed.ps1) cubre el modo rápido (`-Quick`). |
| `.env` | Con `APP_TOMTOM_API_KEY` válida (geocodificación en registro) |

El script verifica todas las herramientas al inicio y reporta en un solo mensaje las que falten antes de hacer cualquier cambio.

## Uso

```bash
chmod +x seed.sh   # una sola vez

./seed.sh --env .env

# Seed mínimo para desarrollo rápido:
./seed.sh --quick --env .env

# Plus-addressing con tu email real (ej. Gmail):
./seed.sh --email tu@gmail.com --env .env
./seed.sh --quick --email tu@gmail.com --env .env

# Windows PowerShell / PowerShell 7 (modo rápido):
.\seed.ps1 -Env .env -Quick
.\seed.ps1 -Env .env -Quick -Email tu@gmail.com
```

### Opciones

| Flag | Obligatorio | Descripción |
|------|-------------|-------------|
| `--env` | Sí | Ruta al `.env` del repo |
| `--quick` | No | Seed mínimo: `c-habilitado`, 3 locales APROBADO+HABILITADO+DISPONIBLE (30 platos c/u), 4 pedidos en `l-aprobado-hab-disp`, 2 calificaciones y 2 reclamos. Mucho más rápido para desarrollo. Compatible con `--email`. |
| `--email` | No | Activa plus-addressing: `tu+<slug>@dominio`. Sin flag: `<slug>@sabore.com` |
| `--base-url` | No | URL de la API (default: `APP_BASE_URL` o `http://localhost:8080`) |
| `--admin-email` | No | Admin (default: `APP_ADMIN_EMAIL` o `admin@sabore.com`) |
| `--admin-initial-password` | No | Contraseña **actual** del admin para el primer login (default: `sabore`). Alias: `--admin-password` |
| `--db-container` | No | Contenedor Postgres (default: `sabore-db`) |

En PowerShell los flags equivalentes usan formato PowerShell: `-Env`, `-Quick`, `-Email`, `-BaseUrl`, `-AdminEmail`, `-AdminInitialPassword` y `-DbContainer`.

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
l-aprobado-hab-disp-2@sabore.com
l-aprobado-hab-disp-3@sabore.com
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

### Locales (14)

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
l-aprobado-hab-disp-2@sabore.com
l-aprobado-hab-disp-3@sabore.com
```

| Slug | Nombre comercial | Solicitud | Cuenta | Operativo* | Platos |
|------|------------------|-----------|--------|------------|--------|
| `l-pendiente-hab-nodisp` | El Fogón Criollo | PENDIENTE | Habilitada | — | — |
| `l-pendiente-hab-disp` | La Pasiva del Prado | PENDIENTE | Habilitada | — | — |
| `l-pendiente-bloq-nodisp` | Parrilla Don Horacio | PENDIENTE | Bloqueada | — | — |
| `l-pendiente-bloq-disp` | Café Montevideo | PENDIENTE | Bloqueada | — | — |
| `l-rechazado-hab-nodisp` | Sushi del Puerto | RECHAZADO | Habilitada | — | — |
| `l-rechazado-hab-disp` | Pizzería Bella Vista | RECHAZADO | Habilitada | — | — |
| `l-rechazado-bloq-nodisp` | Empanadas del Sur | RECHAZADO | Bloqueada | — | — |
| `l-rechazado-bloq-disp` | Barrio Chino Express | RECHAZADO | Bloqueada | — | — |
| `l-aprobado-hab-disp` | Chivito y Cía | APROBADO | Habilitada | Disponible | 30 |
| `l-aprobado-hab-nodisp` | La Cocina de Ana | APROBADO | Habilitada | No disponible | 30 |
| `l-aprobado-bloq-disp` | Parrilla El Tano | APROBADO | Bloqueada | Disponible | 30 |
| `l-aprobado-bloq-nodisp` | Rincón Vegano | APROBADO | Bloqueada | No disponible | 30 |
| `l-aprobado-hab-disp-2` | Don Bistró | APROBADO | Habilitada | Disponible | 30 |
| `l-aprobado-hab-disp-3` | Sabores del Río | APROBADO | Habilitada | Disponible | 30 |

\*Disponibilidad operativa (`estaDisponible`) solo aplica vía API en locales **APROBADO**.

### Administrador

No usa plus-addressing. Por defecto:

```text
admin@sabore.com
```

Contraseña tras el seed: `Secret1!`.

### Locales aprobados — platos

Cada local aprobado recibe **30 platos propios** con nombres únicos (**180 platos distintos** en total), repartidos en las categorías globales que carga la API al arrancar (ids 1–6):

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
| `l-aprobado-hab-disp-2` | Cordero al horno, Tortellini de queso, Stromboli italiano, Hawaiana tropical, Kale con granada, Crème brûlée |
| `l-aprobado-hab-disp-3` | Brochetas mixtas, Ravioles de calabaza, Diavola picante, Gaucho criolla, Thai con pollo, Volcán chocolate |

El listado completo está en [`seed.sh`](../../seed.sh) (`SEED_PLATOS_MENU_A` … `SEED_PLATOS_MENU_F`).

Todos los locales seed aceptan **DEBITO**, **CREDITO**, **EFECTIVO** y **MERCADO_PAGO**.

---

## Promociones

Solo en locales con solicitud **APROBADO**, cuenta **HABILITADO** (no bloqueado) y operativo **DISPONIBLE**. Por cada uno:

- **5 promociones** creadas con fechas `fechaInicio` aleatoria (`01/06/2026`–`30/06/2026`) y `fechaFin` aleatoria (`01/08/2026`–`31/08/2026`).
- Cada promoción se vincula a un plato **disponible** distinto del menú del local.
- `porcentajeDescuento` y `diaAplica` (día concreto o `null` = todos los días) se eligen al azar.

El resumen final del script indica cuántas promociones tiene cada local en la columna **Detalle**.

---

## Pedidos

Al finalizar la carga, `asegurar_pedidos_minimos` revisa cada cliente y local del seed: si tiene menos de **5 pedidos** asociados (como `cliente_id` o `local_id`), crea los faltantes vía API. Para locales que aún no pueden recibir pedidos (solicitud PENDIENTE/RECHAZADO, cuenta bloqueada o NO_DISPONIBLE), el script **habilita temporalmente** lo necesario (aprobar solicitud, desbloquear cuenta, activar disponibilidad, menú mínimo de 5 platos), genera los pedidos con `c-habilitado` como comprador y **restaura** el estado operativo original (solicitud, bloqueo, disponibilidad).

El resumen final del script incluye una columna **Pedidos** por usuario y el total de filas en la tabla `pedidos`.

### Modo `--quick`

Tras los 4 pedidos de prueba en `l-aprobado-hab-disp` (EN_ESPERA, ENTREGADO, RECHAZADO, CANCELADO), el paso de mínimos completa hasta 5 pedidos en `c-habilitado` y en los tres locales.

| Estado | Método de pago |
|--------|---------------|
| EN_ESPERA | EFECTIVO |
| ENTREGADO | CREDITO |
| RECHAZADO | EFECTIVO |
| CANCELADO | DEBITO |

El CANCELADO lo genera el propio cliente vía `PATCH /clientes/yo/pedidos/{id}/cancelar`. ENTREGADO y RECHAZADO se fijan en BD.

### Modo completo

Pedidos de escenario entre los 4 clientes y los locales `l-aprobado-hab-disp` / `l-aprobado-hab-nodisp` (varios estados). Luego el paso de mínimos reparte pedidos adicionales en el resto de locales seed que aún no tenían ninguno.

#### Distribución principal por cliente

| Cliente | Local | Pedidos | Estados |
|---------|-------|---------|---------|
| `c-habilitado` | `l-aprobado-hab-disp` | 4+ | EN_ESPERA, ENTREGADO, RECHAZADO, CANCELADO (+ relleno si &lt; 5) |
| `c-habilitado` | `l-aprobado-hab-nodisp` | 5 | ENTREGADO ×2, RECHAZADO, CANCELADO, EN_ESPERA |
| `c-noverificado` | `l-aprobado-hab-disp` | 5 | ENTREGADO ×2, RECHAZADO, CANCELADO, EN_ESPERA |
| `c-noverificado` | `l-aprobado-hab-nodisp` | 5 | ENTREGADO ×2, RECHAZADO, CANCELADO, EN_ESPERA |
| `c-bloqueado` | `l-aprobado-hab-disp` | 5 | ENTREGADO ×2, RECHAZADO ×2, CANCELADO |
| `c-bloqueado` | `l-aprobado-hab-nodisp` | 5 | ENTREGADO, RECHAZADO ×2, CANCELADO, EN_ESPERA |
| `c-bloqueado-noverificado` | `l-aprobado-hab-disp` | 5 | ENTREGADO ×3, RECHAZADO, CANCELADO |
| `c-bloqueado-noverificado` | `l-aprobado-hab-nodisp` | 5 | ENTREGADO, RECHAZADO, CANCELADO ×2, EN_ESPERA |

#### Cómo se generan los pedidos

- **Clientes verificados temporalmente:** Antes del bloqueo/desverificación final, `c-noverificado` y `c-bloqueado-noverificado` se verifican para poder autenticarse y crear pedidos vía API.
- **c-habilitado en `l-aprobado-hab-nodisp`:** El script activa temporalmente la disponibilidad (`PUT /locales/yo/disponibilidad/activar`), crea los pedidos y la desactiva de nuevo (`/cerrar`).
- **Locales pendientes/rechazados/bloqueados sin pedidos:** Habilitación temporal descrita arriba; los pedidos quedan en BD aunque la solicitud vuelva a PENDIENTE o RECHAZADO.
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
l-aprobado-hab-disp-2@sabore.com
l-aprobado-hab-disp-3@sabore.com

# Admin — contraseña Secret1!
admin@sabore.com
```

## Calificaciones y reclamos

Se ejecuta en ambos modos después de `asegurar_pedidos_minimos`. En modo completo usa 4 locales (APROBADO+HABILITADO, incluye `l-aprobado-hab-nodisp`); en `--quick` usa los 3 locales del seed rápido.

### Calificaciones (6)

Para cada par cliente-local se crean dos calificaciones (una en cada dirección). Las calificaciones requieren un pedido ENTREGADO entre el par:

- `l-aprobado-hab-disp` ya tiene su pedido ENTREGADO desde `seed_pedidos_quick`.
- `l-aprobado-hab-disp-2` y `l-aprobado-hab-disp-3` reciben un pedido marcado ENTREGADO vía SQL dentro de esta función.

| Quién califica | Quién recibe | Puntaje | Endpoint |
|---------------|-------------|---------|----------|
| `c-habilitado` | `l-aprobado-hab-disp` | 5 | `POST /calificacion/local/{id}` |
| `l-aprobado-hab-disp` | `c-habilitado` | 4 | `POST /calificacion/cliente/{id}` |
| `c-habilitado` | `l-aprobado-hab-disp-2` | 4 | `POST /calificacion/local/{id}` |
| `l-aprobado-hab-disp-2` | `c-habilitado` | 5 | `POST /calificacion/cliente/{id}` |
| `c-habilitado` | `l-aprobado-hab-disp-3` | 3 | `POST /calificacion/local/{id}` |
| `l-aprobado-hab-disp-3` | `c-habilitado` | 4 | `POST /calificacion/cliente/{id}` |

La columna **Calificaciones** de la tabla final muestra cuántas calificaciones **hizo** cada usuario (no recibidas).

### Reclamos (2)

| Cliente | Local | Estado reclamo | Motivo | Respuesta local |
|---------|-------|---------------|--------|-----------------|
| `c-habilitado` | `l-aprobado-hab-disp` | PROCESADO | "El pedido demora mas de lo indicado" | "Pedido en camino, disculpe la demora" |
| `c-habilitado` | `l-aprobado-hab-disp-2` | EN_ESPERA | "Recibi el pedido equivocado" | — |

El primer reclamo recae sobre el pedido EN_ESPERA de `l-aprobado-hab-disp` (creado en `seed_pedidos_quick`); el segundo usa un pedido EN_ESPERA de `l-aprobado-hab-disp-2` generado por `asegurar_pedidos_minimos`.

---

## Errores frecuentes

| Mensaje | Causa probable |
|---------|----------------|
| `Dependencias faltantes: <lista>` | Instalá las herramientas indicadas; en Windows usá Git Bash o WSL |
| `Docker no está corriendo` | Iniciá Docker Desktop o el daemon |
| `El contenedor sabore-db no está corriendo` | Levantá Postgres con Compose |
| `El esquema de la base de datos aún no existe` | La API no está levantada o no respondió en `BASE_URL`; ejecutá `./mvnw spring-boot:run` (o `docker compose up`) |
| `Ya existen usuarios seed` | Limpiá los usuarios seed en BD o usá otro `--email` |
| `Login fallido para admin@…` | Pasá la contraseña actual con `--admin-initial-password` |
| HTTP 400/422 en registro | Revisá `APP_TOMTOM_API_KEY` y que la API esté arriba |

## Ver también

- [Desarrollo local](development.md) — bucle dev y variables de entorno
- [API y OpenAPI](../api.md) — endpoints usados por el seed
- [Docker](docker.md) — Compose y contenedor `sabore-db`
