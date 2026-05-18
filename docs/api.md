# API y OpenAPI

Asume que la aplicación escucha en el puerto **8080** salvo que lo hayas cambiado.

## OpenAPI / Swagger UI

- **Swagger UI:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) (interfaz interactiva; puede redirigirte a `/swagger-ui/index.html`).
- **OpenAPI JSON:** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

Las rutas bajo **`/usuarios/**`** requieren un JWT **Bearer**. Excepciones (sin token): **`POST /usuarios`** (registro) y **`POST /login`**. En Swagger UI usa **Authorize** para las operaciones protegidas.

## JWT y modelo de seguridad

Los tokens son JWT **HS256** firmados con el mismo secreto que **`JWT_SECRET`** / **`app.jwt.secret`**.

**Flujo recomendado:** registra un usuario, inicia sesión y luego llama a las rutas protegidas con el `accessToken` devuelto.

1. **`POST /usuarios`** — crea una cuenta (las contraseñas se guardan como hash BCrypt; no se devuelven en JSON).
2. **`POST /login`** — cuerpo `{ "username", "password" }`; la respuesta incluye **`accessToken`** y **`expiresIn`** (milisegundos). El **subject** del JWT es el **username**.
3. Envía **`Authorization: Bearer <accessToken>`** en las rutas protegidas (p. ej. **`GET /usuarios`**, **`GET /usuarios/yo`**).

También puedes generar tokens en tests o código con `JwtService.generateToken(String subject)` (mismo secreto), útil para comprobaciones rápidas sin pasar por el login.

### CORS (opcional)

Sobrescribe los orígenes permitidos del navegador con **`APP_CORS_ALLOWED_ORIGINS`** (URLs separadas por comas) si tu SPA corre en otro host o puerto.

## Usuarios y autenticación

La tabla PostgreSQL **`users`** (véase la entidad JPA) usa columnas como **`username`**, **`password_hash`**, **`created_at`**, **`updated_at`**.

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| `POST` | `/usuarios` | Pública | Registro; devuelve el usuario sin contraseña. |
| `POST` | `/login` | Pública | Devuelve JWT (`accessToken`, `tokenType`, `expiresIn`). |
| `GET` | `/usuarios` | JWT | Lista todos los usuarios (sin contraseñas en la respuesta). |
| `GET` | `/usuarios/yo` | JWT | Usuario actual según el subject del JWT. |
| `GET` | `/usuarios/{id}` | JWT | **Solo el propietario:** el subject del JWT debe coincidir con el `username` de ese usuario. |
| `PUT` | `/usuarios/{id}` | JWT | **Solo el propietario:** `username` / `password` nuevos opcionales en el cuerpo. |
| `DELETE` | `/usuarios/{id}` | JWT | **Solo el propietario:** elimina la cuenta. |

Ejemplo de punta a punta (registro → login → usuario actual):

```bash
curl -s -X POST http://localhost:8080/usuarios \
  -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"secretpass"}'
```

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"secretpass"}' | jq -r '.accessToken')

curl -s http://localhost:8080/usuarios/yo \
  -H "Authorization: Bearer $TOKEN"
```

## Respuestas de error (RFC 7807)

Los errores de API y seguridad usan **`application/problem+json`** y un cuerpo JSON compatible con **`ProblemDetail`**:

- **401** — JWT ausente o inválido en rutas protegidas; login fallido (**`Credenciales inválidas`**).
- **403** — autenticado pero no autorizado (p. ej. acceder al recurso de otro usuario por id).
- **404** — usuario no encontrado (p. ej. id desconocido en una operación restringida al propietario).
- **409** — conflicto (p. ej. nombre de usuario duplicado).
- **400** — fallos de validación en el cuerpo de la petición.

### Errores de validación

Los cuerpos de petición inválidos pueden devolver **400** con un cuerpo similar a:

```json
{
  "type": "about:blank",
  "title": "Validación fallida",
  "status": 400,
  "detail": "Uno o más campos no son válidos.",
  "instance": "/usuarios",
  "errors": {
    "username": "no debe estar vacío"
  }
}
```

Los mensajes por campo van bajo **`errors`**, con la clave del nombre del campo. `type` e `instance` siguen los valores por defecto de Spring y pueden variar.
