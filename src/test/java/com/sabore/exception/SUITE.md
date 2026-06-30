# Suite — Exception

Testea `GlobalExceptionHandler`: cada excepción de dominio se traduce a un
`ProblemDetail` (RFC 7807) con status y title correctos.

Usa MockMvc standalone (`MockMvcBuilders.standaloneSetup`) con un controlador
"probe" que lanza la excepción pedida y registra el handler como `@ControllerAdvice`.
No levanta Spring Security ni BD, por lo que es rápido y aislado.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `GlobalExceptionHandlerTest.java` | Todos los `@ExceptionHandler` + overrides de `ResponseEntityExceptionHandler` | 46 familias parametrizadas (404/409/422/400/403/401/500/502); `AccessDenied` sin mensaje (`detail` por defecto); JSON ilegible (propiedad `formatoFecha`) y validación Bean (`errors` por campo). |

## Notas técnicas

- Un `@ParameterizedTest @MethodSource("familias")` cubre las 46 familias con un único método de test (caso, status, title).
- El probe `ErrorProbeController` expone `GET /test/errors/{cual}` (switch de excepciones), `POST /echo` (JSON ilegible) y `POST /validate` (Bean Validation).
- `MessagingException` es *checked*: el método del probe la declara con `throws`.

## Convención de casos

```text
handler_mapeaExcepcionAProblemDetailConStatusYTitle
accessDenied_sinMensaje_devuelveDetailPorDefecto
```
