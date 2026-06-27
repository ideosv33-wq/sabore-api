# Suite — Support

Fixtures compartidos para tests. No contienen `@Test`: son builders y helpers para
crear entidades válidas, ids controlados y JWT reales con poco ruido.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `AuthTestSupport.java` | JWT/header de autorización | Genera bearer token real desde `JwtService` para integraciones HTTP. |
| `CalificacionBuilder.java` | Builder de calificaciones | Crea calificaciones entre cliente/local con tipo y valores configurables. |
| `ClienteBuilder.java` | Builder de clientes | Defaults válidos, email/nombre/estado/cupón e id por reflexión para unitarios. |
| `LocalBuilder.java` | Builder de locales | Local habilitado/disponible por defecto, métodos de pago y estado configurable. |
| `PedidoBuilder.java` | Builder de pedidos | Pedido con cliente/local, estado, método de pago, montos e items. |
| `PlatoBuilder.java` | Builder de platos | Plato asociado a local, precio, disponibilidad e imagen. |
| `PromocionBuilder.java` | Builder de promociones | Promoción con local, fechas, porcentaje y día aplicable. |
| `ReclamoBuilder.java` | Builder de reclamos | Reclamo ligado a pedido, cliente/local y estado. |

## Notas técnicas

- `withId(...)` suele usar reflexión porque las entidades JPA generan ids.
- Los builders devuelven entidades transitorias; en integración se persisten con repositorios del test.
- Preferir estos helpers antes que duplicar constructores extensos en cada test.

## Convención de uso

```java
Cliente cliente = ClienteBuilder.unCliente().withId(1L).cupon(50f).build();
Local local = LocalBuilder.unLocal().withId(10L).build();
String bearer = new AuthTestSupport(jwtService).bearer(cliente.getEmail());
```
