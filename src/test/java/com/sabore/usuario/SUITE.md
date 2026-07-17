# Suite — Usuario

Testea lógica del módulo `usuario`: entidades con comportamiento, servicios y la capa
controller del registro público (`RegistrarUsuarioController`, MockMvc standalone).
La administración HTTP vive en `integration/`.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `CodigoVerificacionTest.java` | `new CodigoVerificacion()`, `estaExpirado()`, `setUsuario`/`getUsuario` | Token de 6 dígitos (`@RepeatedTest`); no expirado al crearse; expirado/no expirado según `expiración`; asignación de usuario. |
| `RegistrarUsuarioControllerTest.java` | `createCliente` (POST /registrar-cliente) | Datos válidos (dirección anidada + `fechaNacimiento` `dd/MM/yyyy`) → 200 y delegación con `NewClienteDTO` capturado; `@Valid` fallido (email inválido, password que no cumple `@PasswordSegura`) → 400 "Validación fallida" con `errors` por campo. |
| `ConfigUsuarioServiceLocalTest.java` | `updateLocal` (perfil del local) | Campos parciales (nombre/rangoKM/precioKM); `precioKM` cubierto junto con `nombre` (ver hallazgo); dirección → geocodifica con TomTom (`@MockitoBean`); imagen de perfil setea `fotoPath` y borra la anterior; sin campos → 400; email inexistente → 404. |
| `ConfigUsuarioServiceCuentaTest.java` | `updateCliente` (campos restantes), `recoverPass`, `updatePass` | updateCliente: password (hash BCrypt verificable), apellido, fechaNacimiento, cambio de ci no duplicada, imagen (+borrado anterior). recoverPass: delega a `NotificacionService`. updatePass: código inexistente → `CodigoInvalido`; email que no coincide → `AccessDenied`; código expirado → `CodigoExpirado`; éxito borra el código y actualiza el hash. |
| `RoutingAPIsServiceTest.java` | `validarDireccion`, `geocodificar`, `calcularDistancia`, `distanciaLinealKm` | Geocodificación válida/inválida, coincidencia de calle, errores IO/interrupción, Haversine, rutas y ausencia de ruta, redondeo y formato de duración; `HttpClient` estático simulado sin red. |

## Notas técnicas

- `CodigoVerificacionTest`: entidad JPA con lógica de dominio; el constructor sin args genera token y expiración; `estaExpirado` se prueba moviendo `expiracion` por reflexión (`ReflectionTestUtils`).
- `RegistrarUsuarioControllerTest`: MockMvc standalone con `RegistrarUsuarioService` mockeado; el `datos` es un part JSON (`application/json`) deserializado a `NewClienteDTO` (record). El registro es público, así que **no** requiere `Authentication`/`SecurityContext`.
- `ConfigUsuarioServiceLocalTest` / `ConfigUsuarioServiceCuentaTest` son `@SpringBootTest` con H2 (siguen el patrón de `service/ConfigUsuarioServiceTest`). `RoutingAPIsService` (TomTom) se mockea con `@MockitoBean`; `ImagenArchivoSupport` queda **real** y escribe en `target/test-uploads` (`app.storage.images-directory`). `estaExpirado` del código se controla por reflexión.
- `RoutingAPIsServiceTest` usa `mockStatic(HttpClient.class)` cerrado en `@AfterEach` para
  sustituir `HttpClient.newHttpClient()`. Las respuestas TomTom son JSON locales controlados;
  la suite queda acoplada a la construcción interna actual, pero no modifica producción.

## Hallazgos de producción documentados (no arreglados en esta sesión)

- **Bug en `updateLocal` (`precioKM`):** `ConfigUsuarioService.java:164-166` asigna `precioKM` pero **no** hace `changed = true`. Si se envía **sólo** `precioKM`, el método lanza "No hay campos para actualizar" pese a haber seteado el valor. `rangoKM` y el resto sí marcan `changed`. Cubierto evitando el camino del bug (se envía `precioKM` + `nombre`); falta fix de producción.
- **Dead code en `getLocalByEmailOrDeny`:** usa `localRepository.findByEmail` (sólo devuelve `Local`), por lo que el chequeo `if (local.getRol() != Rol.LOCAL)` (`:270`) es inalcanzable. Un email de **cliente** cae en `UsuarioNotFoundException` (no en `AccessDenied`), a diferencia de `getClienteByEmailOrDeny` que usa `usuarioRepository`.
- **Path de foto del local sin separador:** `updateFotoLocal` arma `"usuarios/local" + email + "/profile.ext"` (`:290`, falta un `/`), generando un directorio tipo `usuarios/localfoo@…`. Funcional pero inconsistente con `updateFotoCliente` (que sí lleva la barra).

## Convención de casos

```text
estaExpirado_true_cuandoExpiracionEnElPasado
nuevo_generaTokenDeSeisDigitos
```
