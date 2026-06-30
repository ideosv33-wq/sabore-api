# Suite — Pedido

Testea el módulo `pedido` (CU-C4) fuera del package `service` heredado.
`PedidoServiceLocalTest` cubre los flujos del lado **LOCAL/operativo** que
`service/PedidoServiceTest` (lado cliente) no ejercita.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `PedidoServiceLocalTest.java` | `validarLocal`, `validarPedido`, `acceptPedido`, `rejectPedido`, `confirmarEntrega`, `cancelarPedido`, `getPedidoLocal`, `usuarioPuedeVerPedido`, `generarComprobantePdf`, `rejectActivePedidos*`, `getPedidosLocalByFilter` | Estados/disponibilidad del local; transiciones inválidas de pedido/pago; accept/reject/confirmar/cancelar happy path (reembolso total+cupón, WS y notificación); resiliencia ante fallo del comprobante; rechazos en lote idempotentes; borde de cupón mayor que la base y pago MP pendiente. |

## Notas técnicas

- `SimpMessagingTemplate` se inyecta por **campo** (`@Autowired`) fuera del constructor: se instancia `PedidoService` con los 7 mocks del constructor y se setea `messagingTemplate` por reflexión (`@InjectMocks` no complementa field-injection una vez que usó el constructor).
- Unitario puro con `@MockitoSettings(LENIENT)` para compartir fixtures entre escenarios.
- `generarComprobantePdf` produce un PDF real en memoria (iText): el test verifica un `byte[]` no vacío (>100 bytes), sin tocar el sistema de archivos.

## Hallazgos de producción documentados (no arreglados en esta sesión)

- `usuarioPuedeVerPedido` siempre devuelve `true`: la lógica de autorización está comentada (líneas 509-517). Se testea el comportamiento actual.
- `confirmarEntrega` no verifica que el pedido pertenezca al cliente: usa `findById` global (brecha de autorización).

## Convención de casos

```text
acceptPedido_falloComprobante_continuaYEnviaWs
rejectPedido_conCuponAplicado_reembolsaTotalMasCuponAplicado
confirmarPago_pendiente_noCambiaEstadoNiNotifica
```
