# Tests — tecnologías y tipos de prueba

Cómo testeamos la API. La **estructura del árbol** y las convenciones de ubicación
viven en [`TEST_TREE.md`](TEST_TREE.md); la **cobertura**, en [`../../../../../COVERAGE.md`](../../../../../COVERAGE.md).

## Stack de testing

| Herramienta | Para qué |
|-------------|----------|
| **JUnit 5** (Jupiter) | Motor de tests: `@Test`, `@BeforeEach`, `@Disabled`, `@ExtendWith`. |
| **Mockito** | Mocks de dependencias en tests unitarios (`@Mock`, `@InjectMocks`, `when`, `verify`). |
| **AssertJ** | Aserciones fluidas: `assertThat(...)`, `assertThatThrownBy(...)`. |
| **Spring Boot Test** | Contexto de aplicación en tests de integración (`@SpringBootTest`). |
| **MockMvc** | Llamadas HTTP de integración sin levantar servidor real. |
| **`@MockitoBean`** | Reemplaza un bean del contexto por un mock (servicios externos: Mercado Pago, mail). |
| **`@JsonTest` + `JacksonTester`** | Serialización/deserialización JSON de DTOs. |
| **H2** (en memoria) | Base de datos de los tests de integración (no requiere PostgreSQL). |

## Tipos principales de prueba

### 1. Unitario de servicio — lógica de dominio aislada
Mockea las dependencias (repositorios, otros servicios). **Sin Spring, sin BD, sin red.**
Es el más rápido y el que más casos cubre (cálculos, estados, validaciones, excepciones).

```java
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PedidoServiceTest {
    @Mock private PedidoRepository pedidoRepository;
    @InjectMocks private PedidoService pedidoService;
    // ...
}
```
Ejemplo real: [`service/PedidoServiceTest.java`](service/PedidoServiceTest.java).
Plantilla: [`templates/ServiceTestTemplate.java`](templates/ServiceTestTemplate.java).

### 2. Integración de servicio — lógica con Spring y persistencia real

Levanta el contexto Spring y usa repositorios con H2, normalmente con `@Transactional`,
pero no atraviesa necesariamente la capa HTTP. En la estructura heredada algunas de estas
clases viven en `service/`; se distinguen de un unitario por `@SpringBootTest`, no por la carpeta.

Ejemplos: [`service/LocalServiceTest.java`](service/LocalServiceTest.java) y
[`service/ConfigUsuarioServiceTest.java`](service/ConfigUsuarioServiceTest.java).

### 3. Integración HTTP — contrato del endpoint de punta a punta
Levanta el contexto Spring, persiste en H2 real, llama por HTTP con `MockMvc` y un
**JWT real**. Verifica status, body (JSON), seguridad y persistencia. Solo se mockean
servicios externos con `@MockitoBean`.

```java
@SpringBootTest
@AutoConfigureMockMvc
@Transactional // rollback por test
class PedidoIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @MockitoBean private PagoService pagoService; // externo
    // ...
}
```
Ejemplo real: [`integration/PedidoIntegrationTest.java`](integration/PedidoIntegrationTest.java).
Plantilla: [`templates/IntegrationTestTemplate.java`](templates/IntegrationTestTemplate.java).

### 4. JSON de DTO — contrato de serialización
Verifica formato de fechas (`dd/MM/yyyy`), nombres de campos (camelCase ES) y campos
opcionales, usando la misma config Jackson que producción.

```java
@JsonTest
@Import(JacksonConfig.class)
class NewPromocionDtoJsonTest {
    @Autowired private JacksonTester<NewPromocionDTO> json;
    // ...
}
```
Ejemplo real: [`dto/promocion/NewPromocionDtoJsonTest.java`](dto/promocion/NewPromocionDtoJsonTest.java).
Plantilla: [`templates/JsonTestTemplate.java`](templates/JsonTestTemplate.java).

> También existe `AppTests` (smoke: ¿levanta el contexto?) y tests de
> [`config/`](config/SUITE.md) (OpenAPI y `@AutorizadoPara`).

## Fixtures compartidos — `support/`

Para no reescribir el armado de entidades en cada test, usá los **Builder** de
[`support/`](support/) (defaults válidos + overrides fluidos):

```java
// Unitario: id fijado por reflexión, sin persistir
Cliente cliente = ClienteBuilder.unCliente().withId(1L).cupon(50f).build();
Local local = LocalBuilder.unLocal().withId(10L).metodosDePago(Set.of(MetodoPago.EFECTIVO)).build();
Plato plato = PlatoBuilder.unPlato(local).precio(150f).build();

// Integración: build() transitorio → se persiste con el repositorio
Cliente persistido = clienteRepository.save(ClienteBuilder.unCliente().build());
String bearer = new AuthTestSupport(jwtService).bearer(persistido.getEmail());
```

| Helper | Qué hace |
|--------|----------|
| `ClienteBuilder` / `LocalBuilder` / `PlatoBuilder` | Entidades válidas; `withId(...)` para unitarios, `build()` para persistir. |
| `AuthTestSupport` | Token JWT y header `Authorization` reales a partir de un email. |

## Convenciones

- **Naming de métodos:** `metodo_escenario_resultadoEsperado`
  (ej. `createPedido_efectivo_calculaMontosYNaceAprobado`).
- **Header de archivo:** bloque `/* ... */` en español **antes** de `package`, explicando
  la responsabilidad del test (regla general del repo, ver [`docs/conventions.md`](../../../../../docs/conventions.md)).
- **Estructura interna:** secciones separadas con `// ── … ───`; helpers privados al final.
- **`@MockitoBean` solo para lo externo** (MP, mail). La lógica propia se ejercita de verdad.

## Deuda técnica conocida

- `socket/FirebaseConfigTest#habilitadoSinCredencialEnClasspath_fallaAlArrancar` está
  deshabilitado porque su resultado depende de que no exista
  `firebase-service-account.json` en el classpath. Ese archivo es provisto localmente y
  gestionado por infraestructura/backend; no está versionado. Los demás casos de
  `FirebaseConfigTest` siguen activos. Si en el futuro se desacopla la carga del recurso,
  reactivar el escenario con un classpath controlado por el propio test.

## Cómo correr

```bash
./mvnw -B -ntp test          # toda la suite (H2; no necesita Docker ni Postgres)
./mvnw -B -ntp test -Dtest=PedidoServiceTest          # una sola clase
./mvnw -B -ntp test -Dtest='*IntegrationTest'         # solo integración (por sufijo)
./coverage.sh                # tests + reporte de cobertura (ver COVERAGE.md)
```

El `pom.xml` apunta surefire a `.env.test` (valores fake, versionado). En CI corre
`./mvnw -B -ntp package`, que incluye los tests.
