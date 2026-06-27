# Suite — Postventa

Testea la lógica de reclamos del módulo `postventa`: creación desde cliente,
consulta por cliente/local y cambio de estado por local.

Es una suite unitaria con Mockito; no levanta Spring ni BD.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `ReclamoServiceTest.java` | `createReclamo`, `getReclamosLocal`, `getReclamoForCliente`, `updateEstadoReclamo`, `getReclamoForLocal` | Crea reclamo si el pedido pertenece al cliente y no tiene reclamo previo; rechaza duplicados y estados no aplicables; pagina reclamos del local; detalle para cliente/local; cambio de estado; autorización por local dueño. |

## Notas técnicas

- Hay otro `ReclamoServiceTest` heredado en `service/`; este archivo cubre el servicio nuevo del package `postventa`.
- Los casos separan reglas de pertenencia cliente/pedido y pertenencia local/reclamo para evitar mezclar autorización con existencia.

## Convención de casos

Los nombres agrupan por operación y excepción de dominio:

```text
createReclamo_yaExisteReclamoParaElPedido_lanzaReclamoYaExiste
updateEstadoReclamo_reclamoDeOtroLocal_lanzaReclamoNoAutorizado
```
