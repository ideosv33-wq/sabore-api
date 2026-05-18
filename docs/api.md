# API y OpenAPI

> **Mantener sincronizado.** Esta guía es la fuente única de ejemplos `curl` y del catálogo de endpoints. Verifica cualquier cambio contra Swagger UI (`/swagger-ui.html`) y actualiza este archivo en el mismo commit en que añadas, modifiques o elimines un endpoint.

La aplicación escucha por defecto en `localhost:8080`.

## OpenAPI / Swagger UI

- **Swagger UI:** <http://localhost:8080/swagger-ui.html>
- **OpenAPI JSON:** <http://localhost:8080/v3/api-docs>
- En producción ambos están deshabilitados ([`application-prod.properties`](../src/main/resources/application-prod.properties)).

## Modelo de seguridad

- JWT **HS256** firmado con `JWT_SECRET` / `app.jwt.secret`. Subject = email.
- Header obligatorio en rutas protegidas: `Authorization: Bearer <accessToken>`.
- Rutas públicas (sin token): `POST /clientes` (registro), `POST /login`, `OPTIONS /**` (CORS).
- Rutas protegidas: `/clientes/**`, `/media/fotos/**`, `/administradores/**` ([`SecurityConfig`](../src/main/java/com/sabore/security/SecurityConfig.java)).
- CORS configurable con `APP_CORS_ALLOWED_ORIGINS` (CSV).

Para emitir tokens fuera del flujo HTTP (p. ej. tests): `JwtService.generateToken(String subject)` con el mismo secreto.

## Catálogo de endpoints

### Autenticación

| Método | Ruta     | Auth     | Descripción                                                       |
|--------|----------|----------|-------------------------------------------------------------------|
| `POST` | `/login` | Pública  | Devuelve `{ accessToken, tokenType="Bearer", expiresIn (ms) }`.   |

### Clientes (`/clientes`)

| Método   | Ruta                  | Auth     | Descripción                                                       |
|----------|-----------------------|----------|-------------------------------------------------------------------|
| `POST`   | `/clientes`           | Pública  | Registro (contraseña con hash BCrypt; no se devuelve).            |
| `GET`    | `/clientes`           | JWT      | Lista clientes en estado `HABILITADO`.                            |
| `GET`    | `/clientes/yo`        | JWT      | Cliente actual según el subject del JWT.                          |
| `GET`    | `/clientes/{id}`      | JWT      | Solo el propietario (email del JWT = email del cliente).          |
| `PUT`    | `/clientes/{id}`      | JWT      | Actualización parcial. **No** modifica `email` ni `ci`.           |
| `PUT`    | `/clientes/{id}/foto` | JWT      | Subida `multipart/form-data` (JPG/JPEG/PNG; máx. 10 MB).          |
| `DELETE` | `/clientes/{id}`      | JWT      | Baja lógica: `estado = BLOQUEADO`. `204 No Content`.              |
| `GET`    | `/media/fotos/{id}`   | JWT      | Descarga la foto del cliente (solo propietario).                  |

Validaciones clave en el registro:

- `email`: `@Email`, único.
- `password`: 8–32 caracteres con número, mayúscula y símbolo (`@PasswordSegura`).
- `nombre` / `apellido`: alfabéticos (`@NombreAlfabetico`).
- `ci`: cédula uruguaya válida y única (`@CiUruguaya`).
- `fechaNacimiento`: `dd/MM/yyyy`.

### Administradores (`/administradores`)

Sin registro público. Al arrancar con `usuarios` vacía se crea el admin id=1 con `APP_ADMIN_EMAIL` (default `admin@sabore.com`) y `APP_ADMIN_INITIAL_PASSWORD` (default `sabore`). Lógica: [`AdministradorInitializer`](../src/main/java/com/sabore/usuarios/administradores/AdministradorInitializer.java).

| Método | Ruta                    | Auth        | Descripción                                              |
|--------|-------------------------|-------------|----------------------------------------------------------|
| `GET`  | `/administradores/yo`   | JWT (admin) | Administrador actual.                                    |
| `PUT`  | `/administradores/yo`   | JWT (admin) | Cambia su contraseña (`password`, mismas reglas que cliente). |

## Ejemplos `curl`

Registro y login de cliente:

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

TOKEN=$(curl -s -X POST http://localhost:8080/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"maria@example.com","password":"Secret1!"}' | jq -r '.accessToken')

curl -s http://localhost:8080/clientes/yo -H "Authorization: Bearer $TOKEN"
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

Subir foto de perfil:

```bash
curl -s -X PUT http://localhost:8080/clientes/1/foto \
  -H "Authorization: Bearer $TOKEN" \
  -F "foto=@/ruta/local/foto.jpg;type=image/jpeg"
```

## Respuestas de error (RFC 7807)

Content-Type: `application/problem+json`. Códigos habituales:

| Status | Caso                                                                          |
|--------|-------------------------------------------------------------------------------|
| 400    | Validación de cuerpo o imagen inválida (`Validación fallida`, `Imagen inválida`). |
| 401    | JWT ausente, inválido o credenciales incorrectas (`Credenciales inválidas`).  |
| 403    | Recurso de otro usuario, o cuenta `BLOQUEADO` al iniciar sesión.              |
| 404    | Usuario / cliente no encontrado.                                              |
| 409    | `email` o `ci` duplicados.                                                    |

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

Implementación: [`GlobalExceptionHandler`](../src/main/java/com/sabore/web/GlobalExceptionHandler.java).
