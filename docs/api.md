# API y OpenAPI

> **Mantener sincronizado.** Esta guía es la fuente única de ejemplos `curl` y del catálogo de endpoints. Verifica cualquier cambio contra Swagger UI (`/swagger-ui.html`) y actualiza este archivo en el mismo commit en que añadas, modifiques o elimines un endpoint.

La aplicación escucha por defecto en `localhost:8080`.

## OpenAPI / Swagger UI

- **Swagger UI:** <http://localhost:8080/swagger-ui.html> (desarrollo) · `https://<API_DOMAIN>/swagger-ui.html` (deploy con perfil `prod`)
- **OpenAPI JSON (contrato público):** <http://localhost:8080/openapi.json> · `https://<API_DOMAIN>/openapi.json` en deploy
- **Ruta interna SpringDoc** (Swagger UI): `/internal/openapi-spec` — no es la URL del contrato; ver [`OpenApiJsonController`](../src/main/java/com/sabore/config/OpenApiJsonController.java)
- Con `SPRING_PROFILES_ACTIVE=prod` ambos permanecen habilitados ([`application-prod.properties`](../src/main/resources/application-prod.properties)); al cerrar prod estricta, pasarlos a `false`.

En Swagger UI, cada operación muestra al inicio de la descripción la línea **Roles autorizados** (p. ej. `CLIENTE`, `ADMINISTRADOR` o `Público (sin JWT)`). El JSON OpenAPI incluye la misma información en la extensión `x-roles` por operación. Los controladores declaran el rol con `@AutorizadoPara` ([convención](conventions.md#openapi-roles)).

## Modelo de seguridad

- JWT **HS256** firmado con `JWT_SECRET` / `app.jwt.secret`. Subject = email.
- Header obligatorio en rutas protegidas: `Authorization: Bearer <accessToken>`.
- Rutas públicas: ver tabla [Endpoints públicos](#endpoints-publicos). `OPTIONS /**` (CORS) también es público.
- Rutas protegidas (JWT): `/clientes/**`, `/locales/**`, `/administradores/**` ([`SecurityConfig`](../src/main/java/com/sabore/config/security/SecurityConfig.java)).
- Cada rol usa solo su prefijo `/{rol}/yo` para cuenta y avatar; la autorización fina es en servicio (email del JWT + tipo de cuenta).
- CORS configurable con `APP_CORS_ALLOWED_ORIGINS` (CSV).

Para emitir tokens fuera del flujo HTTP (p. ej. tests): [`JwtService.generateToken`](../src/main/java/com/sabore/service/JwtService.java) con el mismo secreto.

## Catálogo de endpoints

Las tablas listan **todos los endpoints que cada actor puede usar con éxito**. Los prefijos `/clientes`, `/locales` y `/administradores` están separados para que cada app de rol no dependa de rutas ajenas.

<a id="endpoints-publicos"></a>

### Endpoints públicos

Sin header `Authorization`. Tras el registro o la solicitud de local, usar `POST /login` para obtener el JWT.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/login` | Devuelve `{ accessToken, tokenType="Bearer", expiresIn (ms) }`. |
| `POST` | `/registrar` | Registro de cliente ([`RegistrarUsuarioController`](../src/main/java/com/sabore/controller/RegistrarUsuarioController.java)): JSON; `204 No Content`; no devuelve JWT. |
| `POST` | `/locales/solicitudes` | Alta de local ([`SolicitudLocalController`](../src/main/java/com/sabore/controller/SolicitudLocalController.java)): `multipart` con part `datos` (JSON) + `imagenes` (1–30 fotos de **producto**, no avatar; JPG/JPEG/PNG; máx. 10 MB c/u). Crea cuenta `LOCAL` bloqueada operativamente; contraseña temporal por email (stub en dev: log). |

Validaciones en `POST /registrar` (body JSON):

- `email`: `@Email`, único.
- `password`: 8–32 caracteres con número, mayúscula y símbolo (`@PasswordSegura`).
- `nombre` / `apellido`: alfabéticos (`@NombreAlfabetico`).
- `ci`: cédula uruguaya válida y única (`@CiUruguaya`).
- `fechaNacimiento`: `dd/MM/yyyy`.

Validaciones en `datos` de `POST /locales/solicitudes`:

- `email`: único; `nombre` / `nombreBanco`: alfanumérico 3–20; `razonSocial`: 3–150; `rut`: 12 dígitos, único; `cuentaBancaria`: 6–20 dígitos; `metodosDePago`: lista no vacía (`DEBITO`, `CREDITO`, `EFECTIVO`, `MERCADO_PAGO`); `direccion`: mismo esquema que clientes; `descripcion`: máx. 500 caracteres.

### Rol CLIENTE

JWT de una cuenta con rol `CLIENTE`. Cuenta y avatar solo bajo `/clientes/yo`.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/clientes/yo` | Perfil del cliente autenticado. |
| `PUT` | `/clientes/yo` | Actualización parcial. **No** modifica `email` ni `ci`. |
| `PUT` | `/clientes/yo/foto` | Subir avatar (`Usuario.ruta_foto`); JPG/JPEG/PNG; máx. 10 MB. |
| `GET` | `/clientes/yo/foto` | Descargar avatar propio. |
| `DELETE` | `/clientes/yo` | Baja lógica: `estado = BLOQUEADO`. `204 No Content`. |
| `GET` | `/clientes/{id}` | Lectura por id solo si el JWT es el propietario. |

### Rol LOCAL

JWT de una cuenta con rol `LOCAL`. Cuenta y avatar bajo `/locales/yo`; imágenes de producto de la solicitud bajo `/locales/solicitudes/{id}/imagenes/{orden}`.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/locales/yo` | Perfil del local autenticado. |
| `PUT` | `/locales/yo` | Actualización parcial. Requiere `EstadoLocal=HABILITADO`. No modifica `email`, `rut` ni `razonSocial`. |
| `PUT` | `/locales/yo/foto` | Subir avatar. Requiere local habilitado operativamente. |
| `GET` | `/locales/yo/foto` | Descargar avatar propio (permitido aunque esté bloqueado). |
| `GET` | `/locales/yo/solicitud` | Estado de la solicitud de alta (permitido aunque esté bloqueado). |
| `GET` | `/locales/solicitudes/{id}/imagenes/{orden}` | Imagen de producto de **su** solicitud ([`FotoSolicitudLocalController`](../src/main/java/com/sabore/controller/FotoSolicitudLocalController.java); no es avatar). |

#### Menú de platos (CU-L2)

JWT de rol `LOCAL`. Alta, actualización y eliminación exigen `EstadoLocal=HABILITADO`; listado, detalle e imagen solo requieren cuenta `LOCAL` válida. Controlador: [`PlatoController`](../src/main/java/com/sabore/controller/PlatoController.java).

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/locales/yo/platos/validar` | Valida `datos` e `imagen` sin persistir. `multipart`: part `datos` (JSON) + `imagen` (opcional). `200 OK` vacío. |
| `POST` | `/locales/yo/platos` | Alta de plato. `multipart`: part `datos` (JSON) + `imagen` (opcional). `201 Created` + [`PlatoResponse`](../src/main/java/com/sabore/dto/plato/PlatoResponse.java). |
| `GET` | `/locales/yo/platos` | Lista el menú del local. Query opcional: `estaDisponible` (`true` / `false`). |
| `GET` | `/locales/yo/platos/{id}` | Detalle de un plato del menú propio. |
| `PUT` | `/locales/yo/platos/{id}` | Actualización parcial. `multipart`: part `datos` (JSON, campos opcionales) + `imagen` (opcional). |
| `DELETE` | `/locales/yo/platos/{id}` | Elimina el plato y su imagen en disco. `204 No Content`. |
| `GET` | `/locales/yo/platos/{id}/imagen` | Descarga la imagen del plato (JPG/PNG). `404` si el plato no tiene imagen. |

Validaciones en `datos` de alta (`NewPlatoDTO`):

- `nombre`: obligatorio, alfanumérico 3–150 (`@TextoAlfanumerico`).
- `descripcion`: obligatorio, máx. 150 caracteres.
- `precio`: obligatorio, número positivo.
- `estaDisponible`: opcional; por defecto `true` si se omite.
- `imagen`: JPG/JPEG/PNG, máx. 10 MB (opcional).

Validaciones en `datos` de actualización (`UpdatePlatoDTO`): todos los campos opcionales; mismas reglas de formato cuando se envían.

### Rol ADMINISTRADOR

JWT de una cuenta en tabla `administradores`. Sin registro público: al arrancar con `usuarios` vacía se crea id=1 con `APP_ADMIN_EMAIL` (default `admin@sabore.com`) y `APP_ADMIN_INITIAL_PASSWORD` (default `sabore`) — [`AdministradorInitializer`](../src/main/java/com/sabore/service/AdministradorInitializer.java).

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/administradores/yo` | Perfil del administrador autenticado. |
| `PUT` | `/administradores/yo` | Cambia su contraseña (`password`, mismas reglas que cliente). |
| `PUT` | `/administradores/yo/foto` | Subir avatar. |
| `GET` | `/administradores/yo/foto` | Descargar avatar propio. |
| `GET` | `/clientes` | Lista todos los clientes (cualquier `estado`). |
| `GET` | `/locales/solicitudes` | Lista solicitudes de alta; query `estado` (default `PENDIENTE`). |
| `GET` | `/locales/solicitudes/{id}` | Detalle de una solicitud. |
| `PUT` | `/locales/solicitudes/{id}/revision` | Aprobar o rechazar: body `{ "estado": "APROBADO" \| "RECHAZADO" }`. |
| `GET` | `/locales/solicitudes/{id}/imagenes/{orden}` | Imagen de producto de la solicitud ([`FotoSolicitudLocalController`](../src/main/java/com/sabore/controller/FotoSolicitudLocalController.java); revisión). |

## Ejemplos `curl`

Registro y login de cliente:

```bash
curl -s -o /dev/null -w "%{http_code}" -X POST http://localhost:8080/registrar \
  -H 'Content-Type: application/json' \
  -d '{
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
  }'

TOKEN=$(curl -s -X POST http://localhost:8080/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"maria@example.com","password":"Secret1!"}' | jq -r '.accessToken')

curl -s http://localhost:8080/clientes/yo -H "Authorization: Bearer $TOKEN"
```

Crear plato (local autenticado y habilitado; reemplaza `TOKEN` y rutas de imagen):

```bash
# datos JSON en archivo temporal
cat > /tmp/plato-datos.json <<'EOF'
{
  "nombre": "Pizza muzzarella",
  "descripcion": "Masa fina con mozzarella",
  "precio": 450.0,
  "estaDisponible": true
}
EOF

curl -s -X POST http://localhost:8080/locales/yo/platos \
  -H "Authorization: Bearer $TOKEN" \
  -F 'datos=@/tmp/plato-datos.json;type=application/json' \
  -F 'imagen=@/ruta/local/plato.jpg;type=image/jpeg'
```

Cambiar contraseña del administrador inicial:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@sabore.com","password":"sabore"}' | jq -r '.accessToken')

curl -s -X PUT http://localhost:8080/administradores/yo \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"password":"Secret1!"}'
```

Subir avatar del cliente autenticado:

```bash
curl -s -X PUT http://localhost:8080/clientes/yo/foto \
  -H "Authorization: Bearer $TOKEN" \
  -F "foto=@/ruta/local/foto.jpg;type=image/jpeg"
```

## Respuestas de error (RFC 7807)

Content-Type: `application/problem+json`. Códigos habituales:

| Status | Caso                                                                          |
|--------|-------------------------------------------------------------------------------|
| 400    | Validación de cuerpo o imagen inválida (`Validación fallida`, `Imagen inválida`). |
| 401    | JWT ausente, inválido o credenciales incorrectas (`Credenciales inválidas`).  |
| 403    | Recurso de otro rol o usuario, cuenta `BLOQUEADO` al login, o local no habilitado (`Local no habilitado`). |
| 404    | Usuario, cliente, local, solicitud o plato no encontrado.                     |
| 409    | `email`, `ci` o `rut` duplicados; solicitud ya resuelta; nombre de plato duplicado en el mismo local. |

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
