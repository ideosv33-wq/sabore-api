# Suite — Integración HTTP

Testea contratos REST con `@SpringBootTest`, `MockMvc`, H2 en memoria y JWT real.
Verifica seguridad, status codes, JSON expuesto y persistencia observable por endpoint.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `AuthAdministradorIntegrationTest.java` | `/login-admin`, `PUT /administradores/yo` | Login válido, flag `debeCambiarContrasena`, acceso con token, rechazo de email cliente, cambio de contraseña y admin bloqueado. |
| `AuthLoginIntegrationTest.java` | `/login`, `/login-local`, `/verificar-usuario` | Login cliente/local válido, credenciales incorrectas, inexistente, cliente no verificado y bloqueado; verificación de cuenta con código válido/inválido/expirado. |
| `CategoriaAdministradorIntegrationTest.java` | Categorías globales admin/local | Listar, crear, duplicados, actualizar, activar/desactivar, permisos por rol e impacto de categorías inactivas al crear platos. |
| `ClienteYoIntegrationTest.java` | `/clientes/yo` | Perfil con cupón, actualización de nombre, `401` sin token y `403` con token local. |
| `FotoUsuarioIntegrationTest.java` | Fotos públicas de usuario | Avatar almacenado retorna `200`; ausencia de avatar/default retorna `404`. |
| `LocalBloqueadoIntegrationTest.java` | Acceso de local bloqueado | Local bloqueado conserva consulta de solicitud; local habilitado accede a perfil y estado. |
| `LocalDisponibilidadIntegrationTest.java` | Disponibilidad del local | Perfil expone `estaDisponible`, activar disponibilidad y bloqueo con `403`. |
| `MetricasIntegrationTest.java` | Métricas del local | Mapa de pedidos, rankings de platos, facturación, densidad por distancia, fricción y reclamos. |
| `PedidoIntegrationTest.java` | Pedidos de cliente | Crear pedido efectivo/MP, método no aceptado, detalle inexistente, filtros por estado/período/local y paginación. |
| `PlatoClienteIntegrationTest.java` | Consulta cliente de platos | Detalle visible, ocultamiento por disponibilidad/bloqueo, token local `403` e imagen almacenada. |
| `ReclamoIntegrationTest.java` | Reclamos de cliente | Crear, duplicados, estados no reclamables, pedido en espera, listado, filtro y detalle. |
| `RegistroLocalIntegrationTest.java` | Registro público de local | Crea local y solicitud pendiente con geocodificación mockeada. |
| `SolicitudAdministradorIntegrationTest.java` | Solicitudes de habilitación | Listar/detalle, aprobar, rechazar, conflicto si ya resuelta, imágenes y permisos por rol. |
| `UsuarioAdministradorIntegrationTest.java` | Administración de usuarios | Listados con/sin foto, filtros combinados, bloquear/desbloquear, no bloquear admin y permisos. |
| `UsuarioBloqueadoFilterIntegrationTest.java` | Filtro de usuarios bloqueados | Cliente/local pierde acceso aunque conserve JWT emitido antes del bloqueo. |

## Notas técnicas

- Los tests usan H2 y rollback transaccional; no requieren Docker ni Postgres.
- Las integraciones generan JWT con `JwtService` o helpers, no con tokens hardcodeados.
- Servicios externos como Mercado Pago, mail o routing se reemplazan con mocks cuando el flujo lo necesita.
- Esta carpeta es heredada por tipo; los tests nuevos deberían ir al package de feature salvo que extiendan una clase existente.

## Convención de casos

Los métodos suelen nombrar endpoint o acción, condición y respuesta HTTP:

```text
crearPedido_sinToken_returnsUnauthorized
approveSolicitud_updatesEstadoAndHabilitaLocal
clienteBloqueado_pierdeAccesoConMismoJwt
```
