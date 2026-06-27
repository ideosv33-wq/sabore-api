# Suite — Promoción

Testea el CRUD de promociones que gestiona un local sobre sus propios platos.
Es una suite unitaria con Mockito y builders de dominio.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `PromocionServiceTest.java` | `createPromocion`, `listPromocionesForOwner`, `getPromocionByIdForOwner`, `updatePromocionForOwner`, `deletePromocionForOwner` | Crea promociones con local operativo y fechas válidas; rechaza local inexistente, rol incorrecto, local bloqueado y fechas inválidas; lista y obtiene detalle; actualiza todos los campos o mantiene valores sin cambios; borra promociones; normaliza email del owner. |

## Notas técnicas

- La suite valida reglas de ownership desde email del local, no solo por id.
- Los updates prueban merge parcial: un campo ausente conserva el valor previo.
- La normalización de email (`trim` + minúsculas) queda cubierta como regla de servicio.

## Convención de casos

Los métodos distinguen operación, estado del local y validez de fechas:

```text
createPromocion_localOperativoYFechasValidas_guarda
updatePromocionForOwner_fechasInvalidasTrasMerge_lanzaFechasInvalidas
```
