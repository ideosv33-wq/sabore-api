# API y OpenAPI

> **Mantener sincronizado.** Esta guía es la fuente única de ejemplos `curl` y del catálogo de endpoints. Verifica cualquier cambio contra Swagger UI (`/swagger-ui.html`) y actualiza este archivo en el mismo commit en que añadas, modifiques o elimines un endpoint.

La aplicación escucha por defecto en `localhost:8080`.

## OpenAPI / Swagger UI

- **Swagger UI:** <http://localhost:8080/swagger-ui.html> (desarrollo) · `https://<API_DOMAIN>/swagger-ui.html` (deploy)
- **OpenAPI JSON (contrato público):** <http://localhost:8080/openapi.json> · `https://<API_DOMAIN>/openapi.json` en deploy
- **Ruta interna SpringDoc** (Swagger UI): `/internal/openapi-spec` — no es la URL del contrato; ver [`OpenApiJsonController`](../src/main/java/com/sabore/config/OpenApiJsonController.java)
- Habilitación vía `.env`: `SPRINGDOC_API_DOCS_ENABLED` y `SPRINGDOC_SWAGGER_UI_ENABLED` (defaults en [`.env.example`](../.env.example)); en prod estricta pueden pasarse a `false`.

En Swagger UI, cada operación muestra al inicio de la descripción la línea **Roles autorizados** (p. ej. `CLIENTE`, `ADMINISTRADOR` o `Público (sin JWT)`). El JSON OpenAPI incluye la misma información en la extensión `x-roles` por operación. Los controladores declaran el rol con `@AutorizadoPara` ([convención](conventions.md#openapi-roles)).

## Modelo de seguridad

- JWT **HS256** firmado con `APP_JWT_SECRET` / `app.jwt.secret`. Subject = email.
- Header obligatorio en rutas protegidas: `Authorization: Bearer <accessToken>`.
- Rutas públicas: ver tabla [Endpoints públicos](#endpoints-publicos). `OPTIONS /**` (CORS) también es público.
- Rutas protegidas (JWT): `/clientes/**`, `/locales/**`, `/administradores/**`, `/categorias`, `/categorias/**` ([`SecurityConfig`](../src/main/java/com/sabore/config/security/SecurityConfig.java)).
- Cuentas con `EstadoUsuario=BLOQUEADO`: [`UsuarioBloqueadoFilter`](../src/main/java/com/sabore/config/security/UsuarioBloqueadoFilter.java) devuelve `403` (`Cuenta bloqueada`) en **cualquier** petición autenticada con JWT válido, además del rechazo en login. El estado en BD es la fuente de verdad; no hay blacklist de tokens.
- Locales con `EstadoLocal=BLOQUEADO`: [`LocalBloqueadoFilter`](../src/main/java/com/sabore/config/security/LocalBloqueadoFilter.java) devuelve `403` en cualquier petición autenticada del local, **excepto** `GET /locales/yo/solicitud`. El login (`POST /login-local`) no pasa por este filtro. Se evalúa **después** de `UsuarioBloqueadoFilter`.
- Cada rol usa solo su prefijo `/{rol}/yo` para cuenta y avatar; la autorización fina es en servicio (email del JWT + tipo de cuenta).
- CORS configurable con `APP_CORS_ALLOWED_ORIGINS` y `APP_CORS_ALLOWED_ORIGIN_PATTERNS` (`.env`). Sin cookies de sesión: el front envía el JWT en `Authorization`; no usar `credentials: 'include'` / `withCredentials: true`.

Para emitir tokens fuera del flujo HTTP (p. ej. tests): [`JwtService.generateToken`](../src/main/java/com/sabore/auth/JwtService.java) con el mismo secreto.

## Catálogo de endpoints

Las tablas listan **todos los endpoints que cada actor puede usar con éxito**. Los prefijos `/clientes`, `/locales` y `/administradores` están separados para que cada app de rol no dependa de rutas ajenas.

<a id="endpoints-publicos"></a>

### Endpoints públicos

Sin header `Authorization`. Cada rol usa su propio login: cliente `POST /login`, local `POST /login-local`, administrador `POST /login-admin` ([`AuthController`](../src/main/java/com/sabore/auth/AuthController.java)).

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/login` | Login **cliente** (`ClienteRepository`). `200 OK` + [`LoginResponseCliente`](../src/main/java/com/sabore/auth/LoginResponseCliente.java). Requiere cuenta verificada. |
| `POST` | `/login-local` | Login **local** (`LocalRepository`). `200 OK` + [`LoginResponseLocal`](../src/main/java/com/sabore/auth/LoginResponseLocal.java). |
| `POST` | `/login-admin` | Login **administrador** (`AdministradorRepository`). `200 OK` + [`LoginResponseAdministrador`](../src/main/java/com/sabore/auth/LoginResponseAdministrador.java) con perfil [`AdministradorResponse`](../src/main/java/com/sabore/usuario/administrador/AdministradorResponse.java) (incluye `debeCambiarContrasena`). |
| `POST` | `/registrar-cliente` | Registro de cliente ([`RegistrarUsuarioController`](../src/main/java/com/sabore/usuario/RegistrarUsuarioController.java)): `multipart` con part `datos` (JSON, [`NewClienteDTO`](../src/main/java/com/sabore/usuario/cliente/NewClienteDTO.java)) e `imagen` opcional (avatar). `200 OK` + JWT en [`RegistroResponse`](../src/main/java/com/sabore/usuario/RegistroResponse.java). |
| `POST` | `/registrar-local` | Registro de local y solicitud de habilitación ([`RegistrarUsuarioController`](../src/main/java/com/sabore/usuario/RegistrarUsuarioController.java)): `multipart` con part `datos` (JSON, [`NewLocalDTO`](../src/main/java/com/sabore/usuario/local/NewLocalDTO.java)), `imagen` opcional (avatar) e `imagenes` opcional (fotos de producto). `200 OK` + [`RegistroResponse`](../src/main/java/com/sabore/usuario/RegistroResponse.java). Crea cuenta `LOCAL` con `EstadoLocal=BLOQUEADO` y solicitud `PENDIENTE`. |
| `POST` | `/mail-verificacion` | Envía código de verificación al email de un cliente registrado. |
| `POST` | `/verificar-usuario` | Activa cuenta cliente con código de verificación; devuelve JWT. |

Body común de login (`POST /login`, `/login-local`, `/login-admin`): [`LoginRequest`](../src/main/java/com/sabore/auth/LoginRequest.java) — `email`, `password`.

Errores de login: credenciales inválidas → `401`; cuenta `BLOQUEADO` → `403`; cliente no verificado en `/login` → excepción de dominio correspondiente.

**Primer login del administrador:** el seed ([`AdministradorInitializer`](../src/main/java/com/sabore/usuario/administrador/AdministradorInitializer.java)) crea la cuenta con `debeCambiarContrasena=true`. La respuesta de `/login-admin` expone ese flag; el front debe solicitar cambio de contraseña. Tras `PUT /administradores/yo` el flag pasa a `false`. El JWT sigue siendo válido para CU-A1 aunque el flag sea `true` (sin bloqueo backend).

Validaciones en `POST /registrar-cliente` (part JSON `datos`, [`NewClienteDTO`](../src/main/java/com/sabore/usuario/cliente/NewClienteDTO.java)):

- `email`: `@Email`, único.
- `password`: 8–32 caracteres con número, mayúscula y símbolo (`@PasswordSegura`).
- `nombre` / `apellido`: alfabéticos (`@NombreAlfabetico`).
- `ci`: cédula uruguaya válida y única (`@CiUruguaya`).
- `fechaNacimiento`: `dd/MM/yyyy`.
- Part `imagen` (avatar): opcional; JPG/JPEG/PNG; máx. 10 MB.

Validaciones en `POST /registrar-local` (part JSON `datos`, [`NewLocalDTO`](../src/main/java/com/sabore/usuario/local/NewLocalDTO.java)):

- `email`: único; `nombre` / `nombreBanco`: alfanumérico 3–20; `razonSocial`: 3–150; `rut`: 12 dígitos, único; `cuentaBancaria`: 6–20 dígitos; `metodosDePago`: lista no vacía (`DEBITO`, `CREDITO`, `EFECTIVO`, `MERCADO_PAGO`); `direccion`: mismo esquema que clientes; `rangoKM` / `precioKM`: ≥ 0; `descripcion`: obligatoria, máx. 500 caracteres (descripción gastronómica).
- Parts `imagen` (avatar) e `imagenes` (fotos de producto): opcionales; JPG/JPEG/PNG; máx. 10 MB c/u.

### Rol CLIENTE

JWT de una cuenta con rol `CLIENTE`. Cuenta y avatar solo bajo `/clientes/yo`.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/clientes/yo` | Perfil del cliente autenticado ([`ClienteYoController`](../src/main/java/com/sabore/usuario/cliente/ClienteYoController.java)). `200 OK` + [`ClienteResponse`](../src/main/java/com/sabore/usuario/cliente/ClienteResponse.java); el campo `cupon` es el **saldo disponible** (se descuenta al realizar pedidos). No exige cuenta verificada. |
| `PUT` | `/clientes/yo` | Actualización parcial (`multipart/form-data`). Parts: `datos` (JSON [`UpdateClienteRequest`](../src/main/java/com/sabore/usuario/cliente/UpdateClienteRequest.java), campos opcionales) e `imagen` (avatar opcional; JPG/JPEG/PNG; máx. 10 MB). Campos editables: `password`, `nombre`, `apellido`, `ci`, `direccion`, `fechaNacimiento`, foto. **No** modifica `email`, `cupon` ni `verificado`. Si se envía `direccion`, se valida con TomTom y se actualizan `lat`/`lon`. `200 OK` + [`ClienteResponse`](../src/main/java/com/sabore/usuario/cliente/ClienteResponse.java). Errores: `400` (sin campos / imagen inválida), `409` (CI duplicada), `422` (dirección inválida). |
| `GET` | `/clientes/yo/foto` | Descargar avatar propio. *(No implementado; usar `GET /clientes/{id}/foto`.)* |
| `DELETE` | `/clientes/yo` | Baja lógica: `estado = BLOQUEADO`. `204 No Content`. |
| `GET` | `/clientes/{id}` | Lectura por id solo si el JWT es el propietario. |

#### Notificaciones push (token FCM)

JWT de rol `CLIENTE`. Controlador: [`FcmController`](../src/main/java/com/sabore/socket/FcmController.java). El cliente se resuelve **desde el JWT** (no hay `{id}` en la ruta). El token se guarda en `Cliente.fcmToken` y se usa para las push de aceptación/rechazo de pedido, que incluyen `pedidoId` y `estadoPedido` en el `data` payload.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/clientes/yo/registrar-token` | Registra/actualiza el token FCM del dispositivo. Body JSON [`RegistrarTokenFcmRequest`](../src/main/java/com/sabore/socket/RegistrarTokenFcmRequest.java): `{ "token": "<fcm_token>" }` (`@NotBlank`). `200 OK`. Errores: `400` (token vacío/faltante), `401` (sin JWT), `403` (rol no `CLIENTE`). |
| `DELETE` | `/clientes/yo/registrar-token` | Logout: limpia el token FCM del cliente autenticado (`fcmToken = null`). Idempotente. `200 OK`. Errores: `401`, `403`. |

#### Platos del cliente (catálogo)

JWT de rol `CLIENTE` para detalle e imagen. Controlador: [`PlatoClienteController`](../src/main/java/com/sabore/plato/PlatoClienteController.java).

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/cliente/platos` | Listado paginado con filtros query ([`FilterPlatoClienteDTO`](../src/main/java/com/sabore/plato/FilterPlatoClienteDTO.java)); solo platos `estaDisponible=true` de locales `estaHabilitado=HABILITADO` y `estaDisponible=DISPONIBLE` dentro del alcance del cliente. |
| `GET` | `/cliente/platos/{id}` | Detalle de un plato **disponible** de un local **habilitado** y **operativamente disponible**. `200 OK` + [`PlatoResponse`](../src/main/java/com/sabore/plato/PlatoResponse.java). `imagenUrl` apunta a `/cliente/platos/{id}/imagen`. |
| `GET` | `/cliente/platos/{id}/imagen` | Imagen del plato (JPG/PNG). `404` si el plato no es visible para el cliente o no tiene imagen. |
| `POST` | `/cliente/plato` | Detalle por id (legacy, público). Preferir `GET /cliente/platos/{id}` con JWT de cliente. |

Errores habituales:

- Plato inexistente, no disponible, local no habilitado o local no disponible operativamente → `404` (`Plato no encontrado`).
- JWT de `LOCAL` u otro rol → `403` (`Prohibido`).
- Cliente inexistente en el JWT → `404` (`Cliente no encontrado`).

#### Pedidos del cliente (CU-C4 Realizar pedido)

JWT de rol `CLIENTE` con cuenta **verificada**. Controlador: [`PedidoController`](../src/main/java/com/sabore/pedido/PedidoController.java). El backend recalcula subtotal, costo de envío (distancia lineal haversine sobre coordenadas ya geocodificadas del cliente y del local), propina, cupón y total (`total = subtotal + costoEnvio + propina − cuponAplicado`). Dos estados separados: [`EstadoPedido`](../src/main/java/com/sabore/enums/EstadoPedido.java) (ciclo de vida: `EN_ESPERA`, `ENVIADO`, `ENTREGADO`, `RECHAZADO`, `CANCELADO`) y [`EstadoPago`](../src/main/java/com/sabore/enums/EstadoPago.java) (`PENDIENTE`, `APROBADO`, `RECHAZADO`). El local acepta con `POST /locales/yo/pedidos/{id}/accept` (query `demoraEstimada`): pasa el pedido a `ENVIADO` y notifica al cliente.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/clientes/yo/pedidos` | Realizar pedido a un local. `201 Created` + [`PedidoPagoResponse`](../src/main/java/com/sabore/pedido/PedidoPagoResponse.java). Si `metodoPago=MERCADO_PAGO` devuelve `initPoint` (Checkout Pro) y `estadoPago=PENDIENTE`; otros métodos nacen `estadoPago=APROBADO` y se notifica al local. |
| `GET` | `/clientes/yo/pedidos/{id}/confirmar-pago?payment_id=` | Confirma pago de Mercado Pago tras el checkout. Query `payment_id` obligatorio. `200 OK` + [`PedidoResponse`](../src/main/java/com/sabore/pedido/PedidoResponse.java). Si MP aprueba → `estadoPago=APROBADO`, `estadoPedido=EN_ESPERA` y notifica al local. |
| `GET` | `/clientes/yo/pedidos/{id}` | Detalle de un pedido propio. |
| `GET` | `/clientes/yo/pedidos` | Historial paginado del cliente. `200 OK` + `Page` de [`PedidoResponse`](../src/main/java/com/sabore/pedido/PedidoResponse.java). Filtros y paginación en query string (ver abajo). Orden fijo: `fecha DESC`. |

**`GET /clientes/yo/pedidos`** — historial paginado ([`PedidoController`](../src/main/java/com/sabore/pedido/PedidoController.java), [`FilterPedidoDTO`](../src/main/java/com/sabore/pedido/FilterPedidoDTO.java)):

> **Breaking change:** la respuesta ya no es un array plano de pedidos; es un objeto paginado Spring (`content`, `totalElements`, `totalPages`, `number`, `size`, …). Los ítems siguen siendo [`PedidoResponse`](../src/main/java/com/sabore/pedido/PedidoResponse.java) dentro de `content`.

| Query param | Default | Criterio |
|-------------|---------|----------|
| `estadoPedido` | — | [`EstadoPedido`](../src/main/java/com/sabore/enums/EstadoPedido.java) exacto (`EN_ESPERA`, `ENVIADO`, `ENTREGADO`, `RECHAZADO`, `CANCELADO`). |
| `periodo` | — | Ventana relativa [`PeriodoHistorialPedido`](../src/main/java/com/sabore/enums/PeriodoHistorialPedido.java): `ULTIMA_SEMANA` (7 días), `ULTIMOS_15_DIAS`, `ULTIMO_MES` (30 días), `ULTIMOS_3_MESES` (90 días). Acota `fecha >= now − N días`. |
| `nombreLocal` | `""` | Subcadena del nombre comercial del local (case-insensitive en Postgres). |
| `page` | `0` | Índice de página (0-based). |
| `size` | `20` | Tamaño de página. |

- Si se envían varios filtros, se combinan con **AND**.
- Sin `periodo` no se acota por fecha (todo el historial del cliente).
- `nombreLocal` vacío u omitido no filtra por local.

Validaciones en `POST /clientes/yo/pedidos` (body JSON, [`NewPedidoDTO`](../src/main/java/com/sabore/pedido/NewPedidoDTO.java)):

- `localId`: obligatorio; el local debe existir, estar `EstadoLocal=HABILITADO` y `estaDisponible=DISPONIBLE`.
- `items`: lista no vacía de [`NewItemPedidoDTO`](../src/main/java/com/sabore/pedido/NewItemPedidoDTO.java) (`platoId`, `cantidad` > 0); cada plato debe pertenecer al menú del local y estar disponible.
- `metodoPago`: obligatorio; debe estar entre los aceptados por el local (`MetodoPago`).
- `propina`: opcional, ≥ 0; se suma al total y entra en la base sobre la que se aplica el cupón.
- `instrucciones`: opcional, máximo 100 caracteres; solo se persiste, sin lógica adicional.

Mercado Pago (Checkout Pro, sandbox):

- Token de backend: `APP_MERCADOPAGO_ACCESS_TOKEN` → `app.mercadopago.access-token` ([`.env.example`](../.env.example)). Nunca commitear el token real.
- Opcional: `APP_MERCADOPAGO_BACK_URL_BASE` para las `back_urls` de retorno tras el pago.
- La preferencia se crea en el mismo `POST` con `externalReference = idPedido` y monto = `total` recalculado en backend.
- Tras pagar en MP, el front redirige a `confirmar-pago` con `payment_id`; la API consulta MP y actualiza `estadoPago`.

Errores habituales del flujo de pedido:

- Cliente no verificado → `409` (`El cliente no está verificado`).
- Local no habilitado o no disponible → `403` (`Local no habilitado`).
- Método de pago no aceptado por el local → `422` (`Método de pago no soportado`).
- Plato inexistente en el menú → `404` (`Plato no encontrado`); plato no disponible → `409` (`Plato no disponible`).
- Dirección sin coordenadas geocodificadas → `422` (`Dirección sin coordenadas`).
- Fallo de Mercado Pago (token ausente, preferencia rechazada, `payment_id` inválido, etc.) → `502` (`Error al realizar pago`; sin detalles internos de MP).
- Pedido inexistente o de otro cliente → `404` (`Pedido no encontrado`).

#### Reclamos del cliente

JWT de rol `CLIENTE`. Controlador: [`ClienteReclamoController`](../src/main/java/com/sabore/postventa/ClienteReclamoController.java). Estados: [`EstadoReclamo`](../src/main/java/com/sabore/enums/EstadoReclamo.java) (`EN_ESPERA`, `PROCESADO`).

> **Breaking change:** los endpoints de reclamo del cliente ya no están en `/reclamos`; usen `/clientes/yo/reclamos`.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/clientes/yo/reclamos` | Registrar reclamo. Body [`NewReclamoDTO`](../src/main/java/com/sabore/postventa/NewReclamoDTO.java): `idPedido`, `motivo`. Pedido propio en `estadoPedido` `EN_ESPERA`, `ENVIADO` o `ENTREGADO`. `200 OK` + [`ReclamoSimpleResponse`](../src/main/java/com/sabore/postventa/ReclamoSimpleResponse.java). Estado inicial `EN_ESPERA`. |
| `GET` | `/clientes/yo/reclamos` | Listado paginado del cliente. `200 OK` + `Page<ReclamoSimpleResponse>`. Query: `estado`, `page`, `size`. |
| `GET` | `/clientes/yo/reclamos/{id}` | Detalle propio. `200 OK` + [`ReclamoResponse`](../src/main/java/com/sabore/postventa/ReclamoResponse.java) (incluye items del pedido). |

Errores habituales:

- JWT de otro rol (p. ej. `LOCAL`) → `403` (`Solo un cliente puede acceder a este recurso`).
- Pedido ajeno o inexistente → `404` (`Pedido no encontrado`).
- Pedido `RECHAZADO` o `CANCELADO` → `400` (`No se puede añadir a un reclamo a un pedido no completado`).
- Reclamo duplicado (mismo cliente y pedido) → `409`.
- Reclamo inexistente o ajeno → `400` (`El reclamo no existe`).

### Rol LOCAL

JWT de una cuenta con rol `LOCAL`. Perfil y disponibilidad operativa bajo `/locales/yo` ([`LocalController`](../src/main/java/com/sabore/usuario/local/LocalController.java)); menú y promociones en subrutas `/locales/yo/platos` y `/locales/yo/promociones`.

Mientras `estaHabilitado=BLOQUEADO` (pendiente de aprobación o solicitud rechazada), el backend bloquea **todos** los endpoints autenticados del local con `403` (`Local no habilitado`), **excepto** `GET /locales/yo/solicitud`. El login (`POST /login-local`) sigue permitido.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/locales/yo/solicitud` | Estado de la solicitud de habilitación del local autenticado. `200 OK` + [`EstadoSolicitudLocalResponse`](../src/main/java/com/sabore/solicitud/EstadoSolicitudLocalResponse.java) (`estado`: `PENDIENTE`, `APROBADO` o `RECHAZADO`). Accesible también con local habilitado. |
| `GET` | `/locales/yo` | Perfil del local autenticado. `200 OK` + [`LocalResponse`](../src/main/java/com/sabore/usuario/local/LocalResponse.java) (incluye `estaDisponible`). Requiere `EstadoLocal=HABILITADO`. |
| `PUT` | `/locales/yo/disponibilidad/activar` | Marca el local como disponible para pedidos (`estaDisponible=DISPONIBLE`). Sin body. Requiere `EstadoLocal=HABILITADO`. **Idempotente** si ya estaba disponible. |
| `PUT` | `/locales/yo/disponibilidad/cerrar` | Marca el local como no disponible (`estaDisponible=NO_DISPONIBLE`). Mismas reglas e idempotencia que activar. |
| `GET` | `/categorias` | Catálogo global de categorías **activas** ordenado por nombre ([`CategoriaController`](../src/main/java/com/sabore/categoria/CategoriaController.java)). `200 OK` + lista de [`CategoriaResponse`](../src/main/java/com/sabore/categoria/CategoriaResponse.java) (`id`, `nombre`, `activa`). Requiere `EstadoLocal=HABILITADO`. Al arrancar, [`CategoriaInitializer`](../src/main/java/com/sabore/categoria/CategoriaInitializer.java) crea las categorías base si la tabla está vacía. |

#### Reclamos del local

Controlador: [`ReclamoController`](../src/main/java/com/sabore/postventa/ReclamoController.java).

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/reclamos` | Listado paginado de reclamos del local. Query: `estado`, `page`, `size`. `200 OK` + `Page<ReclamoSimpleResponse>`. |
| `PUT` | `/reclamos/{reclamoId}/estado` | Actualiza estado del reclamo. Body [`UpdateReclamoDTO`](../src/main/java/com/sabore/postventa/UpdateReclamoDTO.java) (`estadoReclamo`). |
| `GET` | `/reclamos/local/{reclamoId}` | Detalle de un reclamo del local. `200 OK` + `ReclamoResponse`. |

- Reclamo de otro local → `403` (`El local no tiene acceso a este reclamo`).

#### Métricas del local

JWT de rol `LOCAL` con `EstadoLocal=HABILITADO`. Controlador: [`MetricasController`](../src/main/java/com/sabore/postventa/MetricasController.java).

Todos los endpoints aceptan el query param **opcional** `mes` (`yyyy-MM`); si se omite, la métrica es **all-time** (histórico completo). Estados de venta = `ENVIADO` + `ENTREGADO`.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/locales/yo/metricas/mapa-pedidos` | Mapa de calor de pedidos **ENTREGADOS**. `200 OK` + lista de [`MapaPedidosPuntoResponse`](../src/main/java/com/sabore/postventa/MapaPedidosPuntoResponse.java). |
| `GET` | `/locales/yo/metricas/platos-top-volumen` | Ranking de platos por unidades vendidas (venta) + % aproximado bajo promoción. `200 OK` + lista de [`PlatoVolumenResponse`](../src/main/java/com/sabore/postventa/PlatoVolumenResponse.java). Query extra `limit` (def. 5). |
| `GET` | `/locales/yo/metricas/platos-top-facturacion` | Ranking de platos por facturación (venta) + totales del período. `200 OK` + [`FacturacionMenuResponse`](../src/main/java/com/sabore/postventa/FacturacionMenuResponse.java). Query extra `limit` (def. 5). |
| `GET` | `/locales/yo/metricas/densidad-distancia` | Pedidos (venta) agrupados por rango de distancia cliente-local (km). `200 OK` + lista de [`DensidadDistanciaResponse`](../src/main/java/com/sabore/postventa/DensidadDistanciaResponse.java). |
| `GET` | `/locales/yo/metricas/friccion` | Rechazos y reclamos sobre el total de pedidos no `CANCELADO`. `200 OK` + [`FriccionResponse`](../src/main/java/com/sabore/postventa/FriccionResponse.java). |
| `GET` | `/locales/yo/metricas/friccion/reclamos` | Drill-down del indicador de reclamos: listado **paginado** (motivo, respuesta del local, estado, cliente) en el mismo período. `200 OK` + `Page` de [`ReclamoSimpleResponse`](../src/main/java/com/sabore/postventa/ReclamoSimpleResponse.java). Query extra `page` (def. 0) y `size` (def. 10). |

**`GET /locales/yo/metricas/mapa-pedidos`** — agregación geográfica:

- Solo pedidos del local autenticado con `estadoPedido=ENTREGADO`.
- Coordenadas de entrega: `lat` / `lon` embebidas en la dirección del **cliente** (`clientes.lat`, `clientes.lon`); se excluyen pedidos cuyo cliente no tiene geocodificación.
- Agrupación por cuadrante: `TRUNC` a 3 decimales (~110 m).
- Respuesta liviana: array JSON de objetos `{ "latitud", "longitud", "cantidad" }`. Lista vacía si no hay datos.

**`GET /locales/yo/metricas/platos-top-volumen`** — ranking por volumen:

- Cuenta unidades (`SUM(cantidad)`) de pedidos en estado de venta, agregadas en BD por `(plato, día)`.
- `porcentajeConPromocion`: **aproximación** — re-evalúa, por la fecha del pedido, si el plato tenía una promoción vigente (rango de fechas y `diaAplica`). No refleja necesariamente el descuento aplicado realmente al cobrar.
- Orden descendente por `cantidadVendida`; recortado a `limit` (def. 5).

**`GET /locales/yo/metricas/platos-top-facturacion`** — ranking por facturación:

- `totalFacturadoPedidos`: suma de `pedido.total` (incluye envío, propina y cupón) de pedidos en estado de venta.
- `totalFacturadoMenu`: suma de líneas del menú (`precioUnitario × cantidad`).
- Por plato: `facturado` y `porcentaje` sobre `totalFacturadoMenu`. Orden descendente por `facturado`; recortado a `limit` (def. 5).

**`GET /locales/yo/metricas/densidad-distancia`** — densidad por distancia:

- Distancia **haversine** entre la dirección del cliente y la del local (km); requiere geocodificación en ambos.
- Buckets: `0-2`, `2-5`, `5-10`, `10+`. `porcentaje` sobre el total de pedidos con distancia calculable.

**`GET /locales/yo/metricas/friccion`** — fricción operativa:

- `totalPedidos`: pedidos del local con estado distinto de `CANCELADO`.
- `rechazados` / `porcentajeRechazados`: pedidos `RECHAZADO` sobre el total.
- `reclamos` / `porcentajeReclamos`: reclamos sobre pedidos del local (por fecha del pedido) sobre el total.

**`GET /locales/yo/metricas/friccion/reclamos`** — drill-down de reclamos:

- Listado **paginado** de los reclamos del local filtrados por el mismo período que la métrica de fricción (por `pedido.fecha`); `totalElements` coincide con el indicador `reclamos` para el mismo `mes`.
- Cada elemento incluye `motivo`, `respuestaLocal`, `estadoReclamo`, `nombreCliente`, `idPedido` y `fechaPedido`.
- Orden por `fechaPedido` descendente (más recientes primero). Paginado de a 10 por defecto.

| Query param | Obligatorio | Criterio |
|-------------|-------------|----------|
| `mes` | No | Mes calendario `yyyy-MM` (ej. `2026-06`). Rango `[primer día 00:00:00, primer día del mes siguiente)`. Si se omite → all-time. |
| `limit` | No | Solo en rankings de platos. Tope de resultados (def. 5). |
| `page` / `size` | No | Solo en `friccion/reclamos`. Paginación (def. `page=0`, `size=10`). |

Errores habituales:

- JWT de otro rol → `403` (`Solo un local puede acceder a este recurso`).
- `mes` con formato inválido → `400` (`Mes inválido`).
- Local `BLOQUEADO` → `403` (`Local no habilitado`).

#### Clientes del local

JWT de rol `LOCAL` con `EstadoLocal=HABILITADO`. Controlador: [`ClienteLocalController`](../src/main/java/com/sabore/usuario/local/ClienteLocalController.java); lógica en [`ConfigUsuarioService.getClientesDelLocal`](../src/main/java/com/sabore/usuario/ConfigUsuarioService.java) sobre la consulta agregada de [`PedidoRepositoryImpl`](../src/main/java/com/sabore/pedido/PedidoRepositoryImpl.java).

Se considera **cliente del local** a quien tiene al menos un pedido en estado `ENTREGADO` con ese local.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/locales/yo/clientes` | Listado **paginado** de clientes del local con su cantidad de pedidos entregados. `200 OK` + `Page` de [`ClienteDelLocalResponse`](../src/main/java/com/sabore/usuario/local/ClienteDelLocalResponse.java) (`clienteId`, `nombre`, `departamento`, `cantidadPedidosEntregados`). |

| Query param | Obligatorio | Criterio |
|-------------|-------------|----------|
| `departamento` | No | Filtra por [`Departamento`](../src/main/java/com/sabore/enums/Departamento.java) de la dirección del cliente (ej. `MONTEVIDEO`). |
| `rango` | No | Filtra por cantidad de pedidos entregados: `HASTA_5` (1–5), `MAS_DE_5` (>5), `MAS_DE_20` (>20). |
| `orden` | No | Ordenamiento: `NOMBRE_ASC` (default), `NOMBRE_DESC`, `CANTIDAD_ASC`, `CANTIDAD_DESC`. |
| `page` / `size` | No | Paginación (def. `page=0`, `size=20`). |

- JWT de otro rol → `403` (`Solo un local puede acceder a este recurso`).

#### Solicitud de habilitación del local

Flujo típico: `POST /registrar-local` → `POST /login-local` → `GET /locales/yo/solicitud` (consulta de estado) → revisión por administrador (CU-A1).

Tras el registro unificado se envía correo al local ([`NotificacionService.notifyCreacionSolicitud`](../src/main/java/com/sabore/usuario/NotificacionService.java)). Una solicitud por local (`local_id` único en BD). Si la solicitud queda `RECHAZADO`, el local puede seguir logueándose y consultar el estado, pero no puede operar en la plataforma hasta una futura re-solicitud (fuera de alcance actual).

#### Disponibilidad operativa (CU-L3)

- `estaDisponible` en respuesta: enum `DISPONIBLE` \| `NO_DISPONIBLE` ([`DisponibilidadLocal`](../src/main/java/com/sabore/enums/DisponibilidadLocal.java)). Distinto de `estaHabilitado` (aprobación administrativa del local) y de `estaDisponible` en platos (boolean del menú).
- Locales nuevos: valor por defecto `NO_DISPONIBLE` hasta que el local active.
- Cualquier operación autenticada con `estaHabilitado=BLOQUEADO` → `403` (`Local no habilitado`), salvo `GET /locales/yo/solicitud`.
- Activar o cerrar con `estaHabilitado=BLOQUEADO` → `403` (`Local no habilitado`).
- Repetir activar o cerrar cuando ya está en ese estado → `200 OK` con el mismo `LocalResponse` (sin error).
- El texto de confirmación del caso de uso lo muestra el **frontend**; la API solo devuelve el perfil actualizado.

Catálogo inicial (BD vacía; ids **1–6** en este orden):

| id | nombre |
|----|--------|
| 1 | Carnes |
| 2 | Pastas |
| 3 | Pizzas |
| 4 | Hamburguesas |
| 5 | Ensaladas |
| 6 | Postres |

#### Promociones del local

JWT de rol `LOCAL`. Todas las operaciones exigen `EstadoLocal=HABILITADO` (locales `BLOQUEADO` reciben `403` vía [`LocalBloqueadoFilter`](../src/main/java/com/sabore/config/security/LocalBloqueadoFilter.java)). Una promoción **no exige** platos asociados al crearse. Controlador: [`PromocionController`](../src/main/java/com/sabore/promocion/PromocionController.java).

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/locales/yo/promociones` | Alta de promoción. `201 Created` + [`PromocionResponse`](../src/main/java/com/sabore/promocion/PromocionResponse.java). Body JSON. Requiere `EstadoLocal=HABILITADO`. |
| `GET` | `/locales/yo/promociones` | Lista promociones del local (orden: `fechaInicio` descendente). Requiere `EstadoLocal=HABILITADO`. |
| `GET` | `/locales/yo/promociones/{id}` | Detalle de una promoción propia. Requiere `EstadoLocal=HABILITADO`. |
| `PUT` | `/locales/yo/promociones/{id}` | Actualización parcial. Body JSON. Requiere `EstadoLocal=HABILITADO`. |
| `DELETE` | `/locales/yo/promociones/{id}` | Elimina la promoción. `204 No Content`. Requiere `EstadoLocal=HABILITADO`. |

Validaciones en alta (`NewPromocionDTO`):

- `fechaInicio` / `fechaFin`: obligatorias (`LocalDate`, JSON `dd/MM/yyyy`); en servicio `fechaFin >= fechaInicio`.
- `diaAplica`: **opcional**; enum `DiaSemana` (`LUNES` … `DOMINGO`). Si se omite o es `null`, la promoción aplica **todos los días** dentro del rango de fechas. En BD ya creada, aplicar una vez [`scripts/sql/promociones-dia-aplica-nullable.sql`](../scripts/sql/promociones-dia-aplica-nullable.sql) (`ddl-auto=update` no quita `NOT NULL` solo).
- `porcentajeDescuento`: obligatorio, entero **1–100**.

Validaciones en actualización (`UpdatePromocionDTO`): todos los campos opcionales; mismas reglas de formato y fechas al enviarse.

- `diaAplica`: omitir la propiedad para no cambiar el día; enviar `"MARTES"` (u otro valor) para un solo día; enviar `null` para pasar a **todos los días**.

#### Menú de platos (CU-L2)

JWT de rol `LOCAL`. Todas las operaciones exigen `EstadoLocal=HABILITADO` (locales `BLOQUEADO` reciben `403` vía [`LocalBloqueadoFilter`](../src/main/java/com/sabore/config/security/LocalBloqueadoFilter.java)). Controlador: [`PlatoController`](../src/main/java/com/sabore/plato/PlatoController.java).

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/locales/yo/platos/validar` | Valida `datos` e `imagen` sin persistir. `multipart`: part `datos` (JSON) + `imagen` (opcional). `200 OK` vacío. Requiere `EstadoLocal=HABILITADO`. |
| `POST` | `/locales/yo/platos` | Alta de plato. `multipart`: part `datos` (JSON) + `imagen` (opcional). `201 Created` + [`PlatoResponse`](../src/main/java/com/sabore/plato/PlatoResponse.java). Requiere `EstadoLocal=HABILITADO`. |
| `GET` | `/locales/yo/platos` | Lista el menú del local. Query opcional: `estaDisponible` (`true` / `false`). Requiere `EstadoLocal=HABILITADO`. |
| `GET` | `/locales/yo/platos/{id}` | Detalle de un plato del menú propio. Requiere `EstadoLocal=HABILITADO`. |
| `PUT` | `/locales/yo/platos/{id}` | Actualización parcial. `multipart`: part `datos` (JSON, campos opcionales) + `imagen` (opcional). Requiere `EstadoLocal=HABILITADO`. |
| `GET` | `/locales/yo/platos/{id}/imagen` | Descarga la imagen del plato (JPG/PNG). `404` si el plato no tiene imagen. Requiere `EstadoLocal=HABILITADO`. |

Validaciones en `datos` de alta (`NewPlatoDTO`):

- `nombre`: obligatorio, alfanumérico 3–150 (`@TextoAlfanumerico`).
- `descripcion`: obligatorio, máx. 150 caracteres.
- `precio`: obligatorio, número positivo.
- `estaDisponible`: opcional; por defecto `true` si se omite.
- `categoriaIds`: obligatorio, lista no vacía; ids de categorías **globales** existentes en BD.
- `promocionIds`: opcional; ids de promociones del **mismo local** (0..*). Si se omite o es `[]`, el plato queda sin promociones.
- `imagen`: JPG/JPEG/PNG, máx. 10 MB (opcional).

Validaciones en `datos` de actualización (`UpdatePlatoDTO`): todos los campos opcionales; mismas reglas de formato cuando se envían.

**Categorías y promociones en platos** ([`PlatoResponse`](../src/main/java/com/sabore/plato/PlatoResponse.java)):

- `GET` (lista y detalle) devuelve `categorias` y `promociones` (resumen con `id`, fechas, `diaAplica` — `null` = todos los días —, `porcentajeDescuento`).
- Si en `PUT` se envía `categoriaIds`, **reemplaza** todas las categorías (mínimo 1 id; validado en servicio). Solo se aceptan categorías **activas** del catálogo global.
- Si en `PUT` se envía `promocionIds`, **reemplaza** todas las asociaciones con promociones del local (`[]` quita todas; si se omite el campo, no cambia el vínculo).
- Para **quitar** una promoción de un plato o **añadir** otra sin tocar el resto del menú, el cliente debe enviar la lista completa deseada (p. ej. leer el plato con `GET`, ajustar ids y `PUT`).

Relación N:M: tabla `plato_promociones`. La promoción sigue existiendo al desasociarla del plato; solo se borra el enlace.

### Rol ADMINISTRADOR

JWT de una cuenta en tabla `administradores`. Sin registro público: al arrancar con `usuarios` vacía se crea id=1 con `APP_ADMIN_EMAIL` (default `admin@sabore.com`) y `APP_ADMIN_INITIAL_PASSWORD` (default `sabore`) — [`AdministradorInitializer`](../src/main/java/com/sabore/usuario/administrador/AdministradorInitializer.java). Login: `POST /login-admin`.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `PUT` | `/administradores/yo` | Cambia contraseña del admin autenticado ([`AdministradorController`](../src/main/java/com/sabore/usuario/administrador/AdministradorController.java)). Body JSON [`UpdateAdministradorRequest`](../src/main/java/com/sabore/usuario/administrador/UpdateAdministradorRequest.java): `password` (`@PasswordSegura`). `200 OK` + [`AdministradorResponse`](../src/main/java/com/sabore/usuario/administrador/AdministradorResponse.java); pone `debeCambiarContrasena=false`. |
| `GET` | `/locales/solicitudes` | Lista solicitudes de habilitación ([`SolicitudAdministradorController`](../src/main/java/com/sabore/solicitud/SolicitudAdministradorController.java)); query `estado` opcional (sin él devuelve **todas**; valores `PENDIENTE`/`APROBADO`/`RECHAZADO`). `200 OK` + lista de [`SolicitudResumenResponse`](../src/main/java/com/sabore/solicitud/SolicitudResumenResponse.java). |
| `GET` | `/locales/solicitudes/{id}` | Detalle para revisión ([`SolicitudDetalleResponse`](../src/main/java/com/sabore/solicitud/SolicitudDetalleResponse.java): datos del local, descripción, URLs de imágenes). |
| `PUT` | `/locales/solicitudes/{id}/aprobar` | Aprueba solicitud en `PENDIENTE`: `estado=APROBADO`, `EstadoLocal=HABILITADO`. Sin body. `200 OK` + detalle actualizado. |
| `PUT` | `/locales/solicitudes/{id}/rechazar` | Rechaza solicitud en `PENDIENTE`: `estado=RECHAZADO`, local sigue `BLOQUEADO`. Sin body. `200 OK` + detalle actualizado. |
| `GET` | `/locales/solicitudes/{solicitudId}/imagenes/{orden}` | Descarga imagen de producto (0-based) ([`FotoSolicitudLocalController`](../src/main/java/com/sabore/solicitud/FotoSolicitudLocalController.java)). |
| `GET` | `/administradores/categorias` | Lista **todas** las categorías del catálogo, incluidas inactivas ([`CategoriaAdministradorController`](../src/main/java/com/sabore/categoria/CategoriaAdministradorController.java)). `200 OK` + lista de [`CategoriaResponse`](../src/main/java/com/sabore/categoria/CategoriaResponse.java). |
| `POST` | `/administradores/categorias` | Alta de categoría global. Body JSON [`NewCategoriaDTO`](../src/main/java/com/sabore/categoria/NewCategoriaDTO.java): `nombre` (3–50 caracteres alfanuméricos, único case-insensitive). `201 Created` + [`CategoriaResponse`](../src/main/java/com/sabore/categoria/CategoriaResponse.java). |
| `PUT` | `/administradores/categorias/{id}` | Modifica el nombre de una categoría. Body JSON [`UpdateCategoriaDTO`](../src/main/java/com/sabore/categoria/UpdateCategoriaDTO.java). `200 OK` + [`CategoriaResponse`](../src/main/java/com/sabore/categoria/CategoriaResponse.java). |
| `DELETE` | `/administradores/categorias/{id}` | Baja lógica: marca `activa=false` sin borrar la fila ni desvincular platos existentes. `204 No Content`. Idempotente si ya estaba inactiva. |
| `PUT` | `/administradores/categorias/{id}/activar` | Reactivación lógica: marca `activa=true`; la categoría vuelve a estar disponible para nuevos platos. `200 OK` + [`CategoriaResponse`](../src/main/java/com/sabore/categoria/CategoriaResponse.java). Idempotente si ya estaba activa. |
| `GET` | `/administradores/clientes` | Listado paginado de clientes ([`ClienteAdministradorController`](../src/main/java/com/sabore/usuario/administrador/ClienteAdministradorController.java)). `200 OK` + `Page` de [`ClienteAdministradorResponse`](../src/main/java/com/sabore/usuario/administrador/ClienteAdministradorResponse.java). |
| `GET` | `/administradores/locales` | Listado paginado de locales ([`LocalAdministradorController`](../src/main/java/com/sabore/usuario/administrador/LocalAdministradorController.java)). `200 OK` + `Page` de [`LocalAdministradorResponse`](../src/main/java/com/sabore/usuario/administrador/LocalAdministradorResponse.java). |
| `PUT` | `/administradores/usuarios/{id}/bloquear` | Bloquea la cuenta (`EstadoUsuario=BLOQUEADO`; idempotente). Impide login y corta JWT activos en la siguiente petición. **Efectos colaterales:** local → `estaDisponible=NO_DISPONIBLE`, platos del local `estaDisponible=false`, pedidos del local en `EN_ESPERA` → `RECHAZADO`; cliente → pedidos activos del cliente → `RECHAZADO`. Desbloquear no revierte estos cambios ([`UsuarioAdministradorController`](../src/main/java/com/sabore/usuario/administrador/UsuarioAdministradorController.java)). `200 OK` + [`ClienteAdministradorResponse`](../src/main/java/com/sabore/usuario/administrador/ClienteAdministradorResponse.java) o [`LocalAdministradorResponse`](../src/main/java/com/sabore/usuario/administrador/LocalAdministradorResponse.java). |
| `PUT` | `/administradores/usuarios/{id}/desbloquear` | Desbloquea la cuenta (`EstadoUsuario=HABILITADO`; idempotente). `200 OK` + respuesta admin del usuario. |

#### Gestión de clientes y locales (listados y bloqueo de cuenta)

- Solo JWT de rol `ADMINISTRADOR` (validación en [`ConfigUsuarioService`](../src/main/java/com/sabore/usuario/ConfigUsuarioService.java)).
- Respuesta paginada Spring (`content`, `totalElements`, `totalPages`, …). Orden por defecto: `creadoEn DESC`.
- Cada ítem incluye todos los campos públicos del perfil más `fotoDataUri` (data URI embebida lista para `<img src>`). **No** se exponen `fotoPath`, `fotoUrl` ni `passwordHash`.
- **`calificacionGlobal`** (`double`, 1 decimal; `0.0` sin calificaciones) y **`cantidadCalificaciones`** (`long`): promedio calculado on-the-fly desde la tabla `calificaciones` (misma lógica que `GET /calificacion/local/global` y `GET /calificacion/cliente/global`). En locales, el campo legacy **`calificacion`** (`int`, columna `promedioCalificacion`) se mantiene; los filtros `calificacionMin`/`calificacionMax` de locales siguen aplicando sobre esa columna persistida, no sobre `calificacionGlobal`.
- Query param `incluirFoto` (default `true`): si `false`, `fotoDataUri` es `null` en todos los ítems (listado liviano sin I/O de disco).
- Filtros opcionales en query string; si se envían varios, se combinan con **AND**. Texto: contiene case-insensitive (`LIKE`).

**`GET /administradores/clientes`** — filtros opcionales:

| Query param | Criterio |
|-------------|----------|
| `id` | Igualdad exacta |
| `email` | Contiene (case-insensitive) |
| `estado` | `EstadoUsuario` exacto |
| `verificado` | `boolean` exacto |
| `nombre` / `apellido` | Contiene (case-insensitive) |
| `ci` | Igualdad exacta |
| `cuponMin` / `cuponMax` | Rango inclusivo sobre `cupon` |
| `departamento` | Igualdad en `direccion.departamento` |
| `localidad` / `calle` | Contiene en dirección |
| `numero` / `apto` | Igualdad en dirección |
| `fechaNacimientoDesde` / `fechaNacimientoHasta` | `dd/MM/yyyy`, rango inclusivo |
| `creadoEnDesde` / `creadoEnHasta` | `dd/MM/yyyy HH:mm:ss` (UTC), rango inclusivo |
| `page` / `size` | Paginación (defaults `0` / `20`) |
| `incluirFoto` | Default `true` |

**`GET /administradores/locales`** — filtros opcionales:

| Query param | Criterio |
|-------------|----------|
| `id` | Igualdad exacta |
| `email` | Contiene (case-insensitive) |
| `estado` | `EstadoUsuario` (cuenta / login) |
| `estaHabilitado` | `EstadoLocal` (habilitación operativa) |
| `estaDisponible` | `DisponibilidadLocal` |
| `nombre` / `razonSocial` | Contiene (case-insensitive) |
| `rut` | Igualdad exacta |
| `nombreBanco` / `cuentaBancaria` | Contiene (case-insensitive) |
| `metodoPago` | El local debe tener ese método en `metodosDePago` |
| `calificacionMin` / `calificacionMax` | Rango inclusivo sobre columna legacy `promedioCalificacion` (no sobre `calificacionGlobal`) |
| `comisionMin` / `comisionMax` | Rango inclusivo |
| `rangoKMMin` / `rangoKMMax` | Rango inclusivo |
| `precioKMMin` / `precioKMMax` | Rango inclusivo |
| `departamento` | Igualdad en `direccion.departamento` |
| `localidad` / `calle` | Contiene en dirección |
| `numero` / `apto` | Igualdad en dirección |
| `creadoEnDesde` / `creadoEnHasta` | `dd/MM/yyyy HH:mm:ss` (UTC), rango inclusivo |
| `page` / `size` | Paginación (defaults `0` / `20`) |
| `incluirFoto` | Default `true`; locales sin avatar usan `default.jpg` si existe |

**Bloqueo / desbloqueo** (`PUT .../bloquear`, `PUT .../desbloquear`):

- Query param `incluirFoto` (default `true`) en ambas rutas.
- Al **bloquear un local**: `estaDisponible=NO_DISPONIBLE`, todos sus platos pasan a `estaDisponible=false`, pedidos del local en `EN_ESPERA` → `RECHAZADO` (idempotente).
- Al **bloquear un cliente**: pedidos del cliente en `EN_ESPERA` → `RECHAZADO` (idempotente).
- **Desbloquear** solo restaura `EstadoUsuario=HABILITADO`; no revierte disponibilidad de platos/local ni pedidos rechazados.
- Usuario inexistente → `404`.
- Intentar bloquear/desbloquear un `ADMINISTRADOR` → `403` (`No se puede bloquear un administrador`).
- Rol distinto de `CLIENTE` o `LOCAL` → `403`.
- Rango inválido en filtros (`cuponMin > cuponMax`, etc.) → `400`.
- JWT de `LOCAL` o `CLIENTE` en rutas `/administradores/**` → `403` (`Prohibido`).

#### Gestión del catálogo de categorías

- Solo JWT de rol `ADMINISTRADOR` (validación en [`CategoriaService`](../src/main/java/com/sabore/categoria/CategoriaService.java): email del JWT con rol `ADMINISTRADOR`).
- Nombre duplicado (case-insensitive) → `409` (`Nombre de categoría duplicado`).
- Categoría inexistente en `PUT`/`DELETE` → `404` (`Categoría no encontrada`).
- JWT de `LOCAL` o `CLIENTE` en rutas `/administradores/categorias` → `403` (`Prohibido`).
- Locales solo ven categorías activas en `GET /categorias`; no pueden asignar categorías inactivas al crear o editar platos (`404`).

#### Gestión de solicitudes de local (CU-A1)

- Solo JWT de cuenta con rol `ADMINISTRADOR` (validación en servicio: email del JWT debe existir en tabla `administradores`).
- Cuenta admin inicial: [`AdministradorInitializer`](../src/main/java/com/sabore/usuario/administrador/AdministradorInitializer.java) (`admin@sabore.com` / `sabore` por defecto si la BD está vacía; `debeCambiarContrasena=true` en el seed).
- Email de cliente o local en `POST /login-admin` → `401` (no está en tabla `administradores`).
- Tras aprobar o rechazar se notifica por correo al local ([`NotificacionService.notifyResolucionSolicitud`](../src/main/java/com/sabore/usuario/NotificacionService.java)); remitente `APP_MAIL_USERNAME` / `spring.mail.username`.
- Reintentar aprobar/rechazar una solicitud ya resuelta → `409` (`Solicitud ya resuelta`).
- JWT de `LOCAL` o `CLIENTE` en estas rutas → `403` (`Prohibido`).

## Ejemplos `curl`

Registro y login de cliente:

```bash
cat > /tmp/cliente-datos.json <<'EOF'
{
  "email": "maria@example.com",
  "password": "Secret1!",
  "nombre": "María",
  "apellido": "García",
  "ci": 12345678,
  "direccion": {
    "departamento": "MONTEVIDEO",
    "localidad": "Centro",
    "calle": "18 de Julio",
    "numero": 1234,
    "apto": 501
  },
  "fechaNacimiento": "15/05/1990"
}
EOF

curl -s -X POST http://localhost:8080/registrar-cliente \
  -F 'datos=@/tmp/cliente-datos.json;type=application/json' \
  -F 'imagen=@/ruta/local/avatar.jpg;type=image/jpeg'

TOKEN=$(curl -s -X POST http://localhost:8080/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"maria@example.com","password":"Secret1!"}' | jq -r '.accessToken')

curl -s http://localhost:8080/clientes/yo -H "Authorization: Bearer $TOKEN"

# Actualizar perfil (parcial; avatar opcional)
curl -s -X PUT http://localhost:8080/clientes/yo \
  -H "Authorization: Bearer $TOKEN" \
  -F 'datos={"nombre":"María","direccion":{"departamento":"MONTEVIDEO","localidad":"Centro","calle":"18 de Julio","numero":1234}};type=application/json' \
  -F 'imagen=@/ruta/local/avatar.jpg;type=image/jpeg'
```

Realizar pedido (CU-C4; `TOKEN` de cliente **verificado**; requiere `APP_MERCADOPAGO_ACCESS_TOKEN` si `metodoPago=MERCADO_PAGO`):

```bash
# Pedido con efectivo (pago aprobado de inmediato; notifica al local)
curl -s -X POST http://localhost:8080/clientes/yo/pedidos \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{
    "localId": 2,
    "items": [{ "platoId": 5, "cantidad": 2 }],
    "metodoPago": "EFECTIVO",
    "propina": 20,
    "instrucciones": "Sin cebolla"
  }'

# Pedido con Mercado Pago (devuelve initPoint; estadoPago=PENDIENTE)
curl -s -X POST http://localhost:8080/clientes/yo/pedidos \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{
    "localId": 2,
    "items": [{ "platoId": 5, "cantidad": 1 }],
    "metodoPago": "MERCADO_PAGO"
  }'

# Tras pagar en Checkout Pro, confirmar con el payment_id devuelto por MP
curl -s "http://localhost:8080/clientes/yo/pedidos/42/confirmar-pago?payment_id=123456789" \
  -H "Authorization: Bearer $TOKEN"

# Detalle e historial
curl -s http://localhost:8080/clientes/yo/pedidos/42 -H "Authorization: Bearer $TOKEN"

# Historial paginado (respuesta Page; ítems en content)
curl -s "http://localhost:8080/clientes/yo/pedidos?page=0&size=20" \
  -H "Authorization: Bearer $TOKEN"

# Filtros combinables: estado, periodo y nombre del local
curl -s "http://localhost:8080/clientes/yo/pedidos?estadoPedido=ENTREGADO&periodo=ULTIMO_MES&nombreLocal=pizza&page=0&size=10" \
  -H "Authorization: Bearer $TOKEN"
```

Reclamos del cliente (`TOKEN` de cliente; pedido propio en estado `EN_ESPERA`, `ENVIADO` o `ENTREGADO`):

```bash
curl -s -X POST http://localhost:8080/clientes/yo/reclamos \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"idPedido":42,"motivo":"El pedido llegó incompleto"}'

curl -s "http://localhost:8080/clientes/yo/reclamos?page=0&size=20" \
  -H "Authorization: Bearer $TOKEN"

curl -s "http://localhost:8080/clientes/yo/reclamos?estado=EN_ESPERA" \
  -H "Authorization: Bearer $TOKEN"

curl -s http://localhost:8080/clientes/yo/reclamos/1 \
  -H "Authorization: Bearer $TOKEN"
```

Listar categorías globales activas (local autenticado; se cargan al arrancar la API si la tabla estaba vacía):

```bash
curl -s http://localhost:8080/categorias -H "Authorization: Bearer $TOKEN"
```

Perfil y disponibilidad operativa del local (CU-L3; `TOKEN` de cuenta con rol `LOCAL` y `EstadoLocal=HABILITADO` para activar/cerrar):

```bash
curl -s http://localhost:8080/locales/yo -H "Authorization: Bearer $TOKEN"

curl -s -X PUT http://localhost:8080/locales/yo/disponibilidad/activar \
  -H "Authorization: Bearer $TOKEN"

curl -s -X PUT http://localhost:8080/locales/yo/disponibilidad/cerrar \
  -H "Authorization: Bearer $TOKEN"
```

Métricas del dashboard del local (mismo `TOKEN` de local habilitado; `mes` opcional → all-time si se omite):

```bash
# Mapa de calor de pedidos entregados
curl -s "http://localhost:8080/locales/yo/metricas/mapa-pedidos?mes=2026-06" \
  -H "Authorization: Bearer $TOKEN"
# → [{"latitud":-34.891,"longitud":-56.162,"cantidad":45}, ...]

# Top platos por volumen (con % aproximado bajo promoción)
curl -s "http://localhost:8080/locales/yo/metricas/platos-top-volumen?mes=2026-06&limit=5" \
  -H "Authorization: Bearer $TOKEN"
# → [{"platoId":1,"nombre":"Pizza Muzzarella XL","cantidadVendida":180,"porcentajeConPromocion":45.0}, ...]

# Top platos por facturación (+ totales del período)
curl -s "http://localhost:8080/locales/yo/metricas/platos-top-facturacion?mes=2026-06" \
  -H "Authorization: Bearer $TOKEN"
# → {"totalFacturadoPedidos":165000.0,"totalFacturadoMenu":148500.0,"platos":[...]}

# Densidad de pedidos por rango de km (haversine)
curl -s "http://localhost:8080/locales/yo/metricas/densidad-distancia" \
  -H "Authorization: Bearer $TOKEN"
# → [{"rango":"0-2","cantidad":120,"porcentaje":22.0}, ...]

# Fricción operativa (rechazos y reclamos)
curl -s "http://localhost:8080/locales/yo/metricas/friccion?mes=2026-06" \
  -H "Authorization: Bearer $TOKEN"
# → {"totalPedidos":540,"rechazados":18,"porcentajeRechazados":3.33,"reclamos":12,"porcentajeReclamos":2.22}

# Drill-down: reclamos del período (paginado de a 10)
curl -s "http://localhost:8080/locales/yo/metricas/friccion/reclamos?mes=2026-06&page=0&size=10" \
  -H "Authorization: Bearer $TOKEN"
# → {"content":[{"id":1,"idPedido":5,"motivo":"...","estadoReclamo":"EN_ESPERA","nombreCliente":"Juan","respuestaLocal":"...","fechaPedido":"2026-06-20T15:30:00"}], "totalElements":12, ...}

# Clientes del local (con >5 pedidos entregados, ordenados por cantidad descendente)
curl -s "http://localhost:8080/locales/yo/clientes?rango=MAS_DE_5&orden=CANTIDAD_DESC&departamento=MONTEVIDEO" \
  -H "Authorization: Bearer $TOKEN"
# → {"content":[{"clienteId":42,"nombre":"Juan","departamento":"MONTEVIDEO","cantidadPedidosEntregados":7}], "totalElements":1, ...}
```

Crear promoción y asociarla a un plato (mismo `TOKEN` de local habilitado):

```bash
curl -s -X POST http://localhost:8080/locales/yo/promociones \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{
    "fechaInicio": "01/06/2026",
    "fechaFin": "30/06/2026",
    "diaAplica": "VIERNES",
    "porcentajeDescuento": 15
  }'

# Alta de plato con categorías obligatorias y promociones opcionales
cat > /tmp/plato-datos.json <<'EOF'
{
  "nombre": "Pizza muzzarella",
  "descripcion": "Masa fina con mozzarella",
  "precio": 450.0,
  "estaDisponible": true,
  "categoriaIds": [1, 2],
  "promocionIds": [1]
}
EOF

curl -s -X POST http://localhost:8080/locales/yo/platos \
  -H "Authorization: Bearer $TOKEN" \
  -F 'datos=@/tmp/plato-datos.json;type=application/json' \
  -F 'imagen=@/ruta/local/plato.jpg;type=image/jpeg'

# Quitar promoción 2 del plato 4 y dejar solo la 1 (reemplazo de lista)
cat > /tmp/plato-update.json <<'EOF'
{ "promocionIds": [1] }
EOF

curl -s -X PUT http://localhost:8080/locales/yo/platos/4 \
  -H "Authorization: Bearer $TOKEN" \
  -F 'datos=@/tmp/plato-update.json;type=application/json'
```

Login de administrador y gestión de solicitudes (CU-A1):

```bash
ADMIN_TOKEN=$(curl -s -X POST http://localhost:8080/login-admin \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@sabore.com","password":"sabore"}' | jq -r '.accessToken')

# Si debeCambiarContrasena=true en la respuesta, cambiar contraseña antes de continuar en producción:
curl -s -X PUT http://localhost:8080/administradores/yo \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"password":"Secret1!"}'

curl -s "http://localhost:8080/locales/solicitudes?estado=PENDIENTE" \
  -H "Authorization: Bearer $ADMIN_TOKEN"

# Sustituir {id} por el id de la solicitud
curl -s "http://localhost:8080/locales/solicitudes/{id}" \
  -H "Authorization: Bearer $ADMIN_TOKEN"

curl -s -X PUT "http://localhost:8080/locales/solicitudes/{id}/aprobar" \
  -H "Authorization: Bearer $ADMIN_TOKEN"

curl -s -X PUT "http://localhost:8080/locales/solicitudes/{id}/rechazar" \
  -H "Authorization: Bearer $ADMIN_TOKEN"

curl -s "http://localhost:8080/locales/solicitudes/{id}/imagenes/0" \
  -H "Authorization: Bearer $ADMIN_TOKEN" -o producto-0.jpg

# Catálogo global de categorías (admin)
curl -s http://localhost:8080/administradores/categorias \
  -H "Authorization: Bearer $ADMIN_TOKEN"

curl -s -X POST http://localhost:8080/administradores/categorias \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"nombre":"Bebidas"}'

curl -s -X PUT http://localhost:8080/administradores/categorias/7 \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"nombre":"Bebidas Calientes"}'

curl -s -X DELETE http://localhost:8080/administradores/categorias/7 \
  -H "Authorization: Bearer $ADMIN_TOKEN"

curl -s -X PUT http://localhost:8080/administradores/categorias/7/activar \
  -H "Authorization: Bearer $ADMIN_TOKEN"

# Listado y bloqueo de clientes/locales (admin)
curl -s "http://localhost:8080/administradores/clientes?estado=HABILITADO&verificado=true&size=10" \
  -H "Authorization: Bearer $ADMIN_TOKEN"

curl -s "http://localhost:8080/administradores/clientes?incluirFoto=false" \
  -H "Authorization: Bearer $ADMIN_TOKEN"

curl -s "http://localhost:8080/administradores/locales?estaHabilitado=HABILITADO&metodoPago=EFECTIVO" \
  -H "Authorization: Bearer $ADMIN_TOKEN"

# Sustituir {id} por el id del cliente o local
curl -s -X PUT "http://localhost:8080/administradores/usuarios/{id}/bloquear?incluirFoto=false" \
  -H "Authorization: Bearer $ADMIN_TOKEN"

curl -s -X PUT "http://localhost:8080/administradores/usuarios/{id}/desbloquear?incluirFoto=false" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

Registro de local y solicitud de habilitación:

```bash
cat > /tmp/local-datos.json <<'EOF'
{
  "email": "pizzeria@example.com",
  "password": "Secret1!",
  "nombre": "Pizzeria Roma",
  "direccion": {
    "departamento": "MONTEVIDEO",
    "localidad": "Centro",
    "calle": "18 de Julio",
    "numero": 100,
    "apto": 1
  },
  "razonSocial": "Pizzeria Roma SRL",
  "rut": "123456789012",
  "nombreBanco": "BROU",
  "cuentaBancaria": "1234567890",
  "metodosDePago": ["EFECTIVO"],
  "rangoKM": 5,
  "precioKM": 25.5,
  "descripcion": "Pizzas artesanales y empanadas caseras"
}
EOF

curl -s -X POST http://localhost:8080/registrar-local \
  -F 'datos=@/tmp/local-datos.json;type=application/json' \
  -F 'imagen=@/ruta/local/avatar.jpg;type=image/jpeg' \
  -F 'imagenes=@/ruta/local/producto.jpg;type=image/jpeg'

LOCAL_TOKEN=$(curl -s -X POST http://localhost:8080/login-local \
  -H 'Content-Type: application/json' \
  -d '{"email":"pizzeria@example.com","password":"Secret1!"}' | jq -r '.accessToken')

curl -s http://localhost:8080/locales/yo/solicitud \
  -H "Authorization: Bearer $LOCAL_TOKEN"

# Local BLOQUEADO: 403 en el resto de endpoints autenticados (p. ej. perfil)
curl -s http://localhost:8080/locales/yo \
  -H "Authorization: Bearer $LOCAL_TOKEN"
```

Cambiar contraseña del administrador autenticado (tras `POST /login-admin`):

```bash
ADMIN_TOKEN=$(curl -s -X POST http://localhost:8080/login-admin \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@sabore.com","password":"sabore"}' | jq -r '.accessToken')

curl -s -X PUT http://localhost:8080/administradores/yo \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"password":"Secret1!"}'
```

Actualizar perfil del cliente autenticado (avatar opcional en el mismo request):

```bash
curl -s -X PUT http://localhost:8080/clientes/yo \
  -H "Authorization: Bearer $TOKEN" \
  -F 'datos={"nombre":"María"};type=application/json' \
  -F 'imagen=@/ruta/local/foto.jpg;type=image/jpeg'
```

## Respuestas de error (RFC 7807)

Content-Type: `application/problem+json`. Códigos habituales:

| Status | Caso                                                                          |
|--------|-------------------------------------------------------------------------------|
| 400    | Validación de cuerpo o imagen inválida (`Validación fallida`, `Imagen inválida`); fechas de promoción inválidas (`Fechas de promoción inválidas`). |
| 401    | JWT ausente, inválido o credenciales incorrectas (`Credenciales inválidas`).  |
| 403    | Recurso de otro rol o usuario (`Prohibido`, p. ej. `LOCAL` en rutas de administrador), cuenta `BLOQUEADO` al login, o local no habilitado (`Local no habilitado`). |
| 404    | Usuario, cliente, local, solicitud, plato, categoría, promoción o pedido no encontrado. |
| 409    | `email`, `ci` o `rut` duplicados; solicitud ya resuelta; nombre de plato duplicado en el mismo local; plato no disponible; cliente no verificado. |
| 422    | Dirección inválida o sin coordenadas; método de pago no soportado por el local. |
| 502    | Error al realizar pago con Mercado Pago (`Error al realizar pago`).           |

Validación 400 incluye objeto `errors` por campo:

```json
{
  "type": "about:blank",
  "title": "Validación fallida",
  "status": 400,
  "detail": "Uno o más campos no son válidos.",
  "instance": "/clientes",
  "errors": {
    "password": "La contraseña debe tener entre 8 y 32 caracteres e incluir al menos un número, una mayúscula y un símbolo"
  }
}
```

Implementación: [`GlobalExceptionHandler`](../src/main/java/com/sabore/exception/GlobalExceptionHandler.java).
