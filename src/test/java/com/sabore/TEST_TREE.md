# Árbol de tests y convención de ubicación

Dónde vive cada test y **dónde poner los nuevos**. El stack y los tipos de prueba
están en [`TESTS.md`](TESTS.md); la cobertura, en [`../../../../../COVERAGE.md`](../../../../../COVERAGE.md).

## Regla de ubicación (importante)

> **Los tests nuevos espejan el package de `main`** (package-by-feature).
> El test de `com.sabore.pedido.PedidoService` va en `com.sabore.pedido` (es decir,
> `src/test/java/com/sabore/pedido/PedidoServiceTest.java`).

**Por qué:** el reporte de cobertura (JaCoCo) y la arquitectura de producción se organizan
por package. Espejarlos hace que el flujo *"veo el hueco de cobertura → escribo el test ahí"*
sea 1:1, da acceso a miembros *package-private*, y es la convención estándar de Maven.

La suite está en una transición entre la organización histórica por tipo y la organización
por feature. Por eso, **ni la carpeta ni el sufijo determinan por sí solos el tipo real**:
las anotaciones y las dependencias utilizadas son la fuente de verdad.

| Tipo real | Indicadores principales |
|-----------|-------------------------|
| Unitario | `@ExtendWith(MockitoExtension.class)`, dependencias mockeadas, sin contexto Spring |
| Integración de servicio | `@SpringBootTest`, repositorios/H2 y normalmente `@Transactional` |
| Integración HTTP | `@SpringBootTest` + `@AutoConfigureMockMvc`, MockMvc y JWT |
| Controlador aislado | `MockMvcBuilders.standaloneSetup(...)` o un slice web, dependencias mockeadas |
| Contrato JSON | `@JsonTest` + `JacksonTester` |

Los sufijos siguen comunicando la intención (`…ServiceTest`, `…IntegrationTest`, `…JsonTest`),
pero ante una duda se clasifica el test por cómo se ejecuta.

### Carpetas heredadas (`service/`, `integration/`, `dto/`)
Los tests heredados están agrupados **por tipo** (esquema anterior). **Se quedan donde
están** — no los movemos. Es un estado transicional: lo nuevo va por feature, lo viejo
sigue por tipo hasta que (si se decide) se migre. No agregar tests nuevos a estas carpetas.

## Árbol actual

```
src/test/java/com/sabore/
├── TESTS.md                       Tecnologías y tipos de prueba
├── TEST_TREE.md                   Este archivo
│
├── support/                       ◆ Fixtures compartidos (usar en todos los tests)
│   ├── ClienteBuilder · LocalBuilder · PlatoBuilder · PedidoBuilder
│   ├── PromocionBuilder · ReclamoBuilder · CalificacionBuilder
│   └── AuthTestSupport.java          token JWT + header Authorization reales
│
├── templates/                     ◆ Plantillas para copiar (todas @Disabled, no se ejecutan)
│   ├── ServiceTestTemplate.java      esqueleto unitario Mockito
│   ├── IntegrationTestTemplate.java  esqueleto integración HTTP
│   └── JsonTestTemplate.java         esqueleto JSON de DTO
│
├── AppTests.java                  Smoke test: ¿levanta el contexto Spring?
│
├── auth/        JwtServiceTest                          (firma/validación de JWT)
├── calificacion/ CalificacionServiceTest
├── exception/   GlobalExceptionHandlerTest              (ProblemDetail por cada @ExceptionHandler)
├── pedido/      PagoServiceTest · PagoServiceWebhookTest · PedidoServiceLocalTest
│                · PedidoLocalControllerTest
├── plato/       FilterPlatoClienteDTOTest · PlatoControllerTest
├── postventa/   FavoritoServiceTest · ReclamoServiceTest
├── promocion/   PromocionServiceTest
├── socket/      FirebaseConfigTest · WebSocketConfigTest · SocketAuthInterceptorTest
├── solicitud/   SolicitudResponseTest · SolicitudImagenResponseTest
├── usuario/     CodigoVerificacionTest · RegistrarUsuarioControllerTest · RoutingAPIsServiceTest
│                · ConfigUsuarioServiceLocalTest · ConfigUsuarioServiceCuentaTest
├── util/        ContrasenaTemporalGeneratorTest · ImagenArchivoSupportTest · ProblemDetailHttpWriterTest
│
├── config/                        Tests de infraestructura (OpenAPI / @AutorizadoPara)
│   ├── SUITE.md
│   ├── OpenApiDocumentationTest.java
│   └── openapi/AutorizadoParaCoverageTest.java
│
├── dto/                           [heredado · por tipo] Serialización JSON de DTOs
│   └── promocion/  NewPromocionDtoJsonTest · UpdatePromocionDtoJsonTest
│
├── service/                       [heredado · por tipo] Pruebas de servicio
│                                  (unitarias y con contexto Spring/H2)
│   ├── AdministradorServiceTest · CategoriaServiceTest · ConfigUsuarioServiceTest
│   ├── ConfigUsuarioServiceUpdateTest · FilterPedidoDTOTest · LocalServiceTest
│   └── MetricasServiceTest · NotificacionServiceTest · PedidoServiceTest
│       · PlatoServiceTest · ReclamoServiceTest
│
└── integration/                   [heredado · por tipo] Integración (@SpringBootTest)
    ├── ActuatorSecurity · AuthAdministrador · AuthLogin · AutorizacionAspect
    ├── CategoriaAdministrador · ClienteLocal · ClienteSecurity · ClienteYo · Fcm
    ├── FotoUsuario · LocalBloqueado · LocalDisponibilidad · Metricas · Pedido
    └── PlatoCliente · Reclamo · RegistroLocal · SolicitudAdministrador
        · UsuarioAdministrador · UsuarioBloqueadoFilter · WebSocketConnect
                                             (todos *IntegrationTest.java)

src/test/resources/
└── application.properties         H2 en memoria + mail dummy (resto del catálogo en .env.test)
```

`◆` = agregado para estandarizar la suite. Cada área principal de tests con clases
ejecutables incluye un **`SUITE.md`** que documenta funciones, casos clave y notas
técnicas (p. ej. [`util/SUITE.md`](util/SUITE.md), [`config/SUITE.md`](config/SUITE.md)).

## Evolución posible (espejando main)

Si el equipo decide migrar gradualmente los tests heredados, el árbol puede converger hacia
los packages de producción. No es necesario mover tests existentes solo para homogeneizar:

```
src/test/java/com/sabore/
├── pedido/
│   ├── PedidoServiceTest.java       (unit)   → migración opcional desde service/
│   └── PedidoIntegrationTest.java   (e2e)    → migración opcional desde integration/
├── plato/
│   ├── PlatoServiceTest.java
│   └── PlatoClienteIntegrationTest.java
├── categoria/
│   └── CategoriaServiceTest.java
├── support/   templates/   …
```

## Workflow para sumar un test

1. `./coverage.sh` → mirá la tabla (huecos primero) o `target/site/jacoco/index.html`.
2. Elegí una clase con cobertura baja; fijate su package en `src/main`.
3. Copiá la plantilla de `templates/` correspondiente al package espejo en `src/test`.
4. Renombrala (`…ServiceTest` / `…IntegrationTest` / `…JsonTest`) y completá los `// TODO`,
   armando los datos con los `Builder` de `support/`.
5. `./mvnw -B -ntp test` (o `./coverage.sh`) para confirmar que pasa y subió la cobertura.
