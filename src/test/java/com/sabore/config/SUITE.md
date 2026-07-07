# Suite — Config

Testea infraestructura transversal de documentación OpenAPI y cobertura de la
anotación `@AutorizadoPara` usada por Swagger.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `OpenApiDocumentationTest.java` | `/internal/openapi-spec`, `/openapi.json` | Sirve la especificación interna; expone esquema Bearer JWT; publica `x-roles` en login, login admin y registro cliente; documenta `datos` multipart como JSON; agrupa endpoints de cliente bajo tag `Cliente`. |
| `openapi/AutorizadoParaCoverageTest.java` | Cobertura reflectiva de `@AutorizadoPara` | Verifica que los handlers HTTP de los controladores registrados en la lista de cobertura tengan `@AutorizadoPara`; actualmente cubre `AuthController`. |

## Notas técnicas

- `OpenApiDocumentationTest` levanta el contexto con `@SpringBootTest` y usa `MockMvc` contra H2/config de test.
- `AutorizadoParaCoverageTest` no levanta Spring: inspecciona métodos por reflexión y detecta handlers anotados con `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping`, `@DeleteMapping` o `@RequestMapping`.
- Esta suite protege que Swagger muestre seguridad y roles sin depender de una revisión manual del JSON generado.

## Convención de casos

```text
apiDocs_withoutAuth_returnsOpenApiJsonWithSecurityScheme
apiDocs_loginOperation_exposesAuthorizedRoles
everyRestControllerHandler_hasAutorizadoPara
```
