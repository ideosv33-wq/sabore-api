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

El **tipo** de prueba se distingue por el **nombre de la clase**, no por la carpeta:

| Sufijo | Tipo | Anotaciones clave |
|--------|------|-------------------|
| `…ServiceTest` | Unitario (Mockito) | `@ExtendWith(MockitoExtension.class)` |
| `…IntegrationTest` | Integración HTTP | `@SpringBootTest` + `@AutoConfigureMockMvc` |
| `…JsonTest` | Serialización DTO | `@JsonTest` |

### Carpetas heredadas (`service/`, `integration/`, `dto/`)
Los 25 tests actuales están agrupados **por tipo** (esquema anterior). **Se quedan donde
están** — no los movemos. Es un estado transicional: lo nuevo va por feature, lo viejo
sigue por tipo hasta que (si se decide) se migre. No agregar tests nuevos a estas carpetas.

## Árbol actual

```
src/test/java/com/sabore/
├── TESTS.md                       Tecnologías y tipos de prueba
├── TEST_TREE.md                   Este archivo
│
├── support/                       ◆ Fixtures compartidos (usar en todos los tests)
│   ├── ClienteBuilder.java           builder de Cliente (withId para unit · build para persistir)
│   ├── LocalBuilder.java             builder de Local (nace HABILITADO + DISPONIBLE)
│   ├── PlatoBuilder.java             builder de Plato (requiere su Local)
│   └── AuthTestSupport.java          token JWT + header Authorization reales
│
├── templates/                     ◆ Plantillas para copiar (todas @Disabled, no se ejecutan)
│   ├── ServiceTestTemplate.java      esqueleto unitario Mockito
│   ├── IntegrationTestTemplate.java  esqueleto integración HTTP
│   └── JsonTestTemplate.java         esqueleto JSON de DTO
│
├── AppTests.java                  Smoke test: ¿levanta el contexto Spring?
│
├── config/                        Tests de infraestructura (OpenAPI / @AutorizadoPara)
│   ├── OpenApiDocumentationTest.java
│   └── openapi/AutorizadoParaCoverageTest.java
│
├── dto/                           [heredado · por tipo] Serialización JSON de DTOs
│   └── promocion/
│       ├── NewPromocionDtoJsonTest.java
│       └── UpdatePromocionDtoJsonTest.java
│
├── service/                       [heredado · por tipo] Unitarios de servicio (Mockito)
│   ├── CategoriaServiceTest.java          ConfigUsuarioServiceTest.java
│   ├── ConfigUsuarioServiceUpdateTest.java FilterPedidoDTOTest.java
│   ├── LocalServiceTest.java               NotificacionServiceTest.java
│   ├── PedidoServiceTest.java              PlatoServiceTest.java
│
└── integration/                   [heredado · por tipo] Integración HTTP (@SpringBootTest)
    ├── AuthAdministradorIntegrationTest.java       CategoriaAdministradorIntegrationTest.java
    ├── ClienteYoIntegrationTest.java               FotoUsuarioIntegrationTest.java
    ├── LocalBloqueadoIntegrationTest.java          LocalDisponibilidadIntegrationTest.java
    ├── PedidoIntegrationTest.java                  PlatoClienteIntegrationTest.java
    ├── RegistroLocalIntegrationTest.java           SolicitudAdministradorIntegrationTest.java
    ├── UsuarioAdministradorIntegrationTest.java    UsuarioBloqueadoFilterIntegrationTest.java

src/test/resources/
└── application.properties         H2 en memoria + mail dummy (resto del catálogo en .env.test)
```

`◆` = agregado para estandarizar la suite. Todo lo demás ya existía.

## Cómo se verá al crecer (espejando main)

A medida que se agregan tests, el árbol converge hacia los packages de producción:

```
src/test/java/com/sabore/
├── pedido/
│   ├── PedidoServiceTest.java       (unit)   → futuro: migrar desde service/
│   └── PedidoIntegrationTest.java   (e2e)    → futuro: migrar desde integration/
├── plato/
│   ├── PlatoServiceTest.java
│   └── PlatoClienteIntegrationTest.java
├── promocion/
│   └── PromocionServiceTest.java    (nuevo, según hueco de cobertura)
├── support/   templates/   …
```

## Workflow para sumar un test

1. `./coverage.sh` → mirá la tabla (huecos primero) o `target/site/jacoco/index.html`.
2. Elegí una clase con cobertura baja; fijate su package en `src/main`.
3. Copiá la plantilla de `templates/` correspondiente al package espejo en `src/test`.
4. Renombrala (`…ServiceTest` / `…IntegrationTest` / `…JsonTest`) y completá los `// TODO`,
   armando los datos con los `Builder` de `support/`.
5. `./mvnw -B -ntp test` (o `./coverage.sh`) para confirmar que pasa y subió la cobertura.
