# Suite — Service

Tests unitarios heredados por tipo. Cubren lógica de dominio aislada con Mockito:
servicios, validaciones, cálculos, excepciones y coordinación con repositorios.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `AdministradorServiceTest.java` | Bloqueo/desbloqueo de usuarios | Bloquea clientes/locales, cascada sobre platos y pedidos, reintegro de cupones, rechazo de admin e inexistente. |
| `CategoriaServiceTest.java` | Catálogo global de categorías | Crear/update, duplicados case-insensitive, activar/desactivar idempotente, permisos por rol y listados activos/admin. |
| `ConfigUsuarioServiceTest.java` | Perfiles y listados admin | Perfil cliente con cupón, forbids por rol, filtros de clientes/locales y rango inválido de cupón. |
| `ConfigUsuarioServiceUpdateTest.java` | Actualización de perfil cliente | Cambio parcial, geocodificación, CI duplicada, request sin campos y email de local. |
| `FilterPedidoDTOTest.java` | DTO de filtros de pedido | Período en días corridos y normalización de `nombreLocal`. |
| `LocalServiceTest.java` | Locales y disponibilidad | Listado cliente excluye bloqueados, perfil owner, activar/cerrar disponibilidad, idempotencia, bloqueo e inexistente. |
| `MetricasServiceTest.java` | Métricas del local | Rangos por mes/all-time, mes inválido, acceso cliente denegado, rankings, porcentajes, fricción y reclamos. |
| `NotificacionServiceTest.java` | Notificaciones mail | Asunto/remitente para solicitud aprobada y rechazada. |
| `PedidoServiceTest.java` | Pedidos y pagos | Montos, envío, cupón, propina, instrucciones, validaciones de cliente/local/plato, Mercado Pago, confirmación y filtros. |
| `PlatoServiceTest.java` | Consulta cliente de platos | Detalle visible, ocultamiento por disponibilidad/bloqueo, rol incorrecto, cliente inexistente e imagen faltante. |
| `ReclamoServiceTest.java` | Reclamos cliente heredados | Listado paginado, filtro por estado y cliente inexistente. |

## Notas técnicas

- Esta carpeta es el esquema anterior por tipo; lo nuevo debería ir al package espejo del feature.
- Muchos tests usan `@MockitoSettings(strictness = Strictness.LENIENT)` para compartir fixtures entre escenarios.
- Cuando un servicio depende de configuración (`baseUrl`, storage, etc.), los tests suelen inyectarla por reflexión en vez de levantar Spring.

## Convención de casos

Los métodos siguen `metodo_escenario_resultadoEsperado`; en esta carpeta conviven nombres
en español e inglés por historia del proyecto:

```text
createPedido_efectivo_calculaMontosYNaceAprobado
blockUsuario_local_cascadeDisponibilidadPlatosYPedidos
getMapaPedidos_mesInvalido_lanzaMesInvalidoException
```
