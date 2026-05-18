# API y OpenAPI

Asume que la aplicación escucha en el puerto **8080** salvo que lo hayas cambiado.

## OpenAPI / Swagger UI

- **Swagger UI:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) (interfaz interactiva; puede redirigirte a `/swagger-ui/index.html`).
- **OpenAPI JSON:** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

Las rutas bajo **`/clientes/**`**, **`/administradores/**`** y **`/media/fotos/**`** requieren un JWT **Bearer**. Excepciones (sin token): **`POST /clientes`** (registro) y **`POST /login`**. En Swagger UI usa **Authorize** para las operaciones protegidas.

## JWT y modelo de seguridad

Los tokens son JWT **HS256** firmados con el mismo secreto que **`JWT_SECRET`** / **`app.jwt.secret`**.

**Flujo recomendado:** registra un cliente, inicia sesión y luego llama a las rutas protegidas con el `accessToken` devuelto.

1. **`POST /clientes`** — crea una cuenta de cliente (contraseña con hash BCrypt; no se devuelve en JSON).
2. **`POST /login`** — cuerpo `{ "email", "password" }`; la respuesta incluye **`accessToken`** y **`expiresIn`** (milisegundos). El **subject** del JWT es el **email**.
3. Envía **`Authorization: Bearer <accessToken>`** en las rutas protegidas (p. ej. **`GET /clientes`**, **`GET /clientes/yo`**).

También puedes generar tokens en tests o código con `JwtService.generateToken(String subject)` (mismo secreto), útil para comprobaciones rápidas sin pasar por el login.

### CORS (opcional)

Sobrescribe los orígenes permitidos del navegador con **`APP_CORS_ALLOWED_ORIGINS`** (URLs separadas por comas) si tu SPA corre en otro host o puerto.

## Clientes y autenticación

Modelo JPA con herencia **JOINED**: tabla **`usuarios`** (base) y **`clientes`** (datos del rol CLIENTE). Columnas base: **`email`**, **`contrasena_hash`**, **`ruta_foto`**, **`estado`**, **`rol`**, **`creado_en`**.

Las fechas en JSON usan **`dd/MM/yyyy`** (p. ej. `fechaNacimiento`) y las marcas de tiempo **`dd/MM/yyyy HH:mm:ss`** (p. ej. `creadoEn`), en UTC.

La contraseña en registro debe tener **8–32 caracteres** e incluir al menos un número, una mayúscula y un símbolo.

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| `POST` | `/clientes` | Pública | Registro de cliente. |
| `POST` | `/login` | Pública | Devuelve JWT (`accessToken`, `tokenType`, `expiresIn`). |
| `GET` | `/clientes` | JWT | Lista clientes con estado **HABILITADO**. |
| `GET` | `/clientes/yo` | JWT | Cliente actual según el subject del JWT (email). |
| `GET` | `/clientes/{id}` | JWT | **Solo el propietario** (email del JWT = email del cliente). |
| `PUT` | `/clientes/{id}` | JWT | Actualización parcial (no modifica email ni cédula). |
| `PUT` | `/clientes/{id}/foto` | JWT | Subida de foto (JPG/JPEG/PNG, máx. 10 MB). |
| `DELETE` | `/clientes/{id}` | JWT | **Baja lógica:** `estado = BLOQUEADO`. |
| `GET` | `/media/fotos/{id}` | JWT | Descarga la foto del cliente (solo propietario). |

## Administrador

Cuenta interna con herencia **JOINED** (tabla **`administradores`**). **No hay registro público:** al arrancar con la base vacía se crea el usuario **id=1** con email **`admin@sabore.com`** y contraseña inicial **`sabore`** (configurable con **`APP_ADMIN_EMAIL`** / **`APP_ADMIN_INITIAL_PASSWORD`**). Funciona en Docker Compose y en `./mvnw spring-boot:run` con Postgres.

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| `GET` | `/administradores/yo` | JWT (admin) | Administrador actual. |
| `PUT` | `/administradores/yo` | JWT (admin) | Nueva contraseña (`password`; reglas de seguridad). |

Login del administrador: **`POST /login`** con `{ "email": "admin@sabore.com", "password": "sabore" }`.

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@sabore.com","password":"sabore"}' | jq -r '.accessToken')

curl -s -X PUT http://localhost:8080/administradores/yo \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"password":"Secret1!"}'
```

Ejemplo de punta a punta (registro → login → cliente actual):

```bash
curl -s -X POST http://localhost:8080/clientes \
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
```

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"maria@example.com","password":"Secret1!"}' | jq -r '.accessToken')

curl -s http://localhost:8080/clientes/yo \
  -H "Authorization: Bearer $TOKEN"
```

## Respuestas de error (RFC 7807)

Los errores de API y seguridad usan **`application/problem+json`** y un cuerpo JSON compatible con **`ProblemDetail`**:

- **401** — JWT ausente o inválido; login fallido (**Credenciales inválidas**).
- **403** — no autorizado (recurso de otro cliente) o cuenta **bloqueada** al iniciar sesión.
- **404** — cliente no encontrado.
- **409** — email o cédula duplicados.
- **400** — validación del cuerpo o imagen inválida.

### Errores de validación

Los cuerpos de petición inválidos pueden devolver **400** con un cuerpo similar a:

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

Los mensajes por campo van bajo **`errors`**, con la clave del nombre del campo. `type` e `instance` siguen los valores por defecto de Spring y pueden variar.
