# Suite — Util

Testea las utilidades transversales de `com.sabore.util`: generación de contraseñas
temporales, soporte de imágenes (validación/archivo) y serialización de `ProblemDetail`.

Son tests unitarios puros (Mockito + FS en `@TempDir` o `MockHttpServletResponse`),
sin Spring ni BD.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `ContrasenaTemporalGeneratorTest.java` | `generate` | Longitud 12; ≥1 mayúscula/minúscula/dígito/símbolo; sólo caracteres del alfabeto permitido (sin ambiguos 0/O/I/l/1/o/i); cumplimiento de `@PasswordSegura` vía `PasswordSeguraValidator` real; `@RepeatedTest(50)` + 200 muestras únicas (aleatoriedad). |
| `ImagenArchivoSupportTest.java` | `validateOptionalImage`, `validateImageFile`, `saveImage`, `readImage`, `toDataUri`, `toDataUriOrDefault`, `deleteIfExists`, `resolvePath`, `resolveExtension` | Opcional null/vacía/inválida; obligatoria null/vacía/>10MB/content-type nulo o inválido; jpg/png válidos; `saveImage` persiste y devuelve ruta relativa, y `IOException` en `transferTo`; `readImage` no encontrada vs. existente; `toDataUri` null/blank/inexistente/data URI base64; fallback a default; `deleteIfExists` null/blank/existente/inexistente; `resolveExtension` jpg/jpeg→jpg/png/normalización/fallback por content-type/throw. |
| `ProblemDetailHttpWriterTest.java` | `write` | Status desde `ProblemDetail`; `Content-Type` `application/problem+json`; charset UTF-8; body con `status`/`title`/`detail` serializado por Jackson. |

## Notas técnicas

- `ContrasenaTemporalGeneratorTest` valida contra el `PasswordSeguraValidator` real (acoplamiento a la regla de producción, sin duplicar la regex).
- `ImagenArchivoSupportTest` mezcla `MockMultipartFile` (casos válidos) con mocks de `MultipartFile` para bordes (size > `MAX_BYTES`, `transferTo` que lanza). El directorio de imágenes es un `@TempDir` real sobre `StorageProperties`; los métodos package-private (`validateImageFile`, `MAX_BYTES`, `resolvePath`) son accesibles por estar en el mismo paquete `com.sabore.util`.
- `ProblemDetailHttpWriterTest` usa `ObjectMapper` real y `MockHttpServletResponse`: el `Content-Type` queda como `application/problem+json;charset=UTF-8` (comportamiento servlet real), por lo que se aserta con `startsWith`.
- **Dead code detectado:** en `ImagenArchivoSupport.validateImageFile`, la rama `!ALLOWED_EXTENSIONS.contains(extension)` es inalcanzable en producción (el content-type ya se validó antes y `resolveExtension` siempre devuelve extensión válida o lanza). El throw de `resolveExtension` se cubre testeándolo en forma directa.

## Convención de casos

```text
validateImageFile_cuandoSupera10MB_lanza
resolveExtension_jpegNormalizaAJpg
write_seteaStatusYContentTypeProblemJson
```
