# Suite — Auth

Testea el módulo de autenticación: firma/validación de JWT y servicios de login.

`JwtServiceTest` es unitario puro (arma su propia clave HS256, sin Spring); el login
HTTP está cubierto en `integration/` (`Auth*IntegrationTest`).

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `JwtServiceTest.java` | `generateToken`, `extractUsername`, `isValid`, `initKey` | Round-trip del subject; token válido; firma con otro secret; token expirado, malformado y vacío; `initKey` con secret vacío lanza estado ilegal. |

## Notas técnicas

- `JwtService` se instancia directo con un `JwtProperties` de prueba y se invoca `initKey()` a mano (`@PostConstruct` no corre sin Spring).
- Para token expirado se usa `expirationMs` negativo; para firma inválida, dos instancias con secrets distintos.

## Convención de casos

```text
isValid_tokenFirmadoConOtroSecret_returnsFalse
initKey_secretVacio_lanzaIllegalState
```
