# Suite — Solicitud

Testea los mappers de respuesta del módulo `solicitud` (DTOs de salida).
El flujo HTTP de solicitudes vive en `integration/SolicitudAdministradorIntegrationTest.java`.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `SolicitudResponseTest.java` | `SolicitudResponse.from(Solicitud)` | Ordena `imagenes` por `orden` aunque entren desordenadas; lista vacía; mapeo de todos los campos. |
| `SolicitudImagenResponseTest.java` | `SolicitudImagenResponse.from(...)` (ambas sobrecargas) | URL con `solicitudId` de la imagen, URL con `id` por parámetro y coincidencia entre sobrecargas. |

## Notas técnicas

- Mockito puro mockeando `Solicitud`/`Local`; las `SolicitudImagen` se instancian reales (POJO simple).

## Convención de casos

```text
from_ordenaImagenesPorOrdenAunqueEntrenDesordenadas
ambasSobrecargas_producenMismaRespuesta_cuandoCoincideElSolicitudId
```
