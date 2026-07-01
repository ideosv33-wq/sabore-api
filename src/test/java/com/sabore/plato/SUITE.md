# Suite — Plato

Testea el módulo `plato`: DTOs de filtro y la capa controller del menú del local
(`PlatoController`, MockMvc standalone). La consulta HTTP pública de platos vive en
`integration/PlatoClienteIntegrationTest.java`.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `FilterPlatoClienteDTOTest.java` | `FilterPlatoClienteDTO` | Defaults (`nombre` vacío, `ordenamiento` `NOMBRE_ASC`); `setNombre(null)`→vacío y `setOrdenamiento(null)`→`NOMBRE_ASC`. |
| `PlatoControllerTest.java` | `createPlato`, `updatePlato`, `getPlato`, `getPlatos`, `getPlatoImagen` | Create/Update multipart → 201/200 y delegación con el `Authentication.getName()` capturado; `@Valid` fallido (nombre vacío, precio negativo) → 400 "Validación fallida" con `errors` por campo; `getPlato` inexistente → 404 "Plato no encontrado"; listado con `estaDisponible=true` (binding del record `FilterPlatoDTO`); imagen existente → 200 `image/jpeg`, ausente → 400 "Imagen inválida". |

## Notas técnicas

- `FilterPlatoClienteDTOTest` es POJO puro, sin Spring ni Mockito.
- `PlatoControllerTest` usa `MockMvcBuilders.standaloneSetup` con `PlatoService` mockeado y
  `GlobalExceptionHandler` como `@ControllerAdvice`. El `Authentication` se inyecta vía
  `.principal(new TestingAuthenticationToken(...))` (resuelto por `PrincipalMethodArgumentResolver`);
  **no** levanta Spring Security (la autenticación la cubren los `integration/`).
- El `PathHolder` de la imagen se stubbea contra un archivo real en `@TempDir` para el caso 200,
  y a una ruta inexistente para el 400 (ramas `resource.exists()` y `guessContentType`).

## Convención de casos

```text
setOrdenamiento_null_seNormalizaANombreAsc
nuevo_aplicaDefaultsNombreVacioYOrdenamientoNombreAsc
```
