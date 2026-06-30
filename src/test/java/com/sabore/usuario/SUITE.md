# Suite — Usuario

Testea lógica del módulo `usuario` fuera de servicios/HTTP (cobertura de entidades con
comportamiento). Los servicios están en `service/` y la administración HTTP en `integration/`.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `CodigoVerificacionTest.java` | `new CodigoVerificacion()`, `estaExpirado()`, `setUsuario`/`getUsuario` | Token de 6 dígitos (`@RepeatedTest`); no expirado al crearse; expirado/no expirado según `expiracion`; asignación de usuario. |

## Notas técnicas

- Entidad JPA con lógica de dominio: el constructor sin args genera token y expiración; `estaExpirado` se prueba moviendo `expiracion` por reflexión (`ReflectionTestUtils`).

## Convención de casos

```text
estaExpirado_true_cuandoExpiracionEnElPasado
nuevo_generaTokenDeSeisDigitos
```
