# Suite — Calificación

Testea la lógica de `CalificacionService` en aislamiento: alta, modificación,
baja, consulta y promedios de calificaciones entre clientes y locales.

Es una suite unitaria con Mockito. No levanta Spring, no usa BD real y arma datos con
builders de `support/`.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `CalificacionServiceTest.java` | `calificarLocal`, `modificarCalificacion`, `eliminarCalificacion`, `listarCalificacionesALocal`, `obtenerCalificacion`, `obtenerCalificacionGlobalLocal`, `obtenerCalificacionGlobalCliente` | Crea calificación solo si el cliente/local existen, están habilitados y hay pedido entregado; rechaza duplicados; valida pertenencia al modificar; bloqueos de cliente/local; baja propia; mapea DTOs con URL de foto; promedios redondeados a 1 decimal; sin calificaciones devuelve `0.0`; excepciones para ids/emails inexistentes. |

## Fixtures y mocks

| Dependencia | Uso |
|---|---|
| `CalificacionRepository` | Existencia de calificación previa, persistencia, búsquedas y promedios. |
| `LocalRepository` | Existencia del local, estado de habilitación y búsqueda por email para promedio global. |
| `ClienteRepository` | Existencia del cliente, estado de cuenta y búsqueda por email. |
| `PedidoRepository` | Regla de negocio: el cliente debe tener pedido `ENTREGADO` en el local. |
| `CalificacionBuilder`, `ClienteBuilder`, `LocalBuilder` | Entidades válidas con ids y estados controlados. |

## Notas técnicas

- Inyecta `baseUrl` con `ReflectionTestUtils` para verificar las URLs de foto sin levantar Spring.
- Usa `@MockitoSettings(strictness = Strictness.LENIENT)` porque los escenarios comparten fixtures y stubs parcialmente.
- La suite cubre calificación `CLIENTE_A_LOCAL` en detalle y los promedios globales de local/cliente; no prueba endpoints HTTP.

## Convención de casos

Los métodos están agrupados por operación (`calificarLocal`, `modificarCalificacionLocal`,
`eliminarCalificacionLocal`, listados y promedios). El nombre sigue
`metodo_escenario_resultadoEsperado`, por ejemplo:

```text
calificarLocal_clienteActivoLocalHabilitadoConPedidoEntregado_guarda
modificarCalificacionLocal_deOtroCliente_lanzaNoPerteneceACliente
obtenerCalificacionGlobalLocal_conCalificaciones_redondeaAUnDecimal
```
