# Suite — Plato

Testea la lógica del módulo `plato` fuera del flujo HTTP (cobertura de DTOs de filtro).
La consulta HTTP de platos vive en `integration/PlatoClienteIntegrationTest.java`.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `FilterPlatoClienteDTOTest.java` | `FilterPlatoClienteDTO` | Defaults (`nombre` vacío, `ordenamiento` `NOMBRE_ASC`); `setNombre(null)`→vacío y `setOrdenamiento(null)`→`NOMBRE_ASC`. |

## Notas técnicas

- POJO puro, sin Spring ni Mockito.

## Convención de casos

```text
setOrdenamiento_null_seNormalizaANombreAsc
nuevo_aplicaDefaultsNombreVacioYOrdenamientoNombreAsc
```
