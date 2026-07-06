# Suite — Socket

Testea el módulo WebSocket: autenticación JWT por STOMP y configuración del broker.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `SocketAuthInterceptorTest.java` | `preSend` (CONNECT/SUBSCRIBE/DISCONNECT) | CONNECT con `Bearer` extrae username; SUBSCRIBE autorizada pasa; SUBSCRIBE no autorizada lanza `AccessDenied`; DISCONNECT no falla. |
| `WebSocketConfigTest.java` | `configureMessageBroker`, `registerStompEndpoints`, `configureClientInboundChannel` | Broker `/topic`, prefijo `/app`, endpoint `/ws` con orígenes permitidos y registro del interceptor de auth. |
| `FirebaseConfigTest.java` | `initialize` (Admin SDK) | `app.firebase.enabled=false` no inicializa ni falla; habilitado sin credencial (ruta inexistente o classpath vacío) falla al arrancar con `IllegalStateException` (fail-fast). |

## Notas técnicas

- `SocketAuthInterceptorTest` arma frames STOMP sintéticos con `StompHeaderAccessor` + `MessageBuilder`; mockea `JwtService` y `PedidoService`. No levanta cliente STOMP real.
- `WebSocketConfigTest` instancia la config con un interceptor mock y verifica los tres métodos con mocks de los `*Registry`.

## Convención de casos

```text
connect_conBearerToken_extraeUsernameYRetornaElMensaje
subscribe_usuarioNoAutorizado_lanzaAccessDenied
```
