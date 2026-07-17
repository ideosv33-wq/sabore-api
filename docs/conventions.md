# Convenciones

Reglas estrictas de arquitectura, naming y formato. Aplican a producción y tests. Contexto magro para agentes en [`../AGENTS.md`](../AGENTS.md).

## Arquitectura de código: módulos por dominio (package-by-feature)

El código de negocio se organiza **por módulo de dominio** bajo `com.sabore`: cada feature agrupa entidad, repositorio, servicio, DTOs y controlador en su paquete (`pedido/`, `plato/`, `promocion/`, `usuario/cliente/`, …). Enumeraciones compartidas en [`enums/`](../src/main/java/com/sabore/enums/). Infraestructura transversal: `config/` (incluye `config.security` y `config.openapi`), `exception/`, `validation/`, `util/`.

```
com.sabore/
├── App.java
├── auth/                # JwtService, AuthController
├── config/              # AdminProperties, CorsProperties, JacksonConfig, JwtProperties, OpenApiConfig, StorageProperties
│   ├── openapi/         # @AutorizadoPara, customizers SpringDoc
│   └── security/        # SecurityConfig, JwtAuthenticationFilter, Rest*Handler
├── enums/               # Rol, EstadoUsuario, EstadoPedido, EstadoPago, MetodoPago, Departamento, …
├── pedido/              # CU-C4: Pedido, ItemPedido, PedidoService, PagoService, PedidoController, DTOs
├── plato/               # Plato, PlatoService, PlatoController, PlatoClienteController
├── promocion/           # Promocion, PromocionService, PromocionController
├── solicitud/           # Solicitud, controladores local y administrador
├── usuario/             # Usuario, Direccion, NotificacionService, RoutingAPIsService; cliente/, local/, administrador/
├── categoria/           # Categoria, CategoriaInitializer
├── exception/           # Excepciones de dominio + GlobalExceptionHandler
├── validation/          # @CiUruguaya, @NombreAlfabetico, @PasswordSegura, …
└── util/                # ImagenArchivoSupport, ProblemDetailHttpWriter, ContrasenaTemporalGenerator
```

| Área | Propósito |
|------|-----------|
| [`App.java`](../src/main/java/com/sabore/App.java) | Punto de entrada; escanea `com.sabore` y subpaquetes. |
| [`config/`](../src/main/java/com/sabore/config/) | `@ConfigurationProperties` y beans de configuración. |
| [`config/security/`](../src/main/java/com/sabore/config/security/) | Cadena Spring Security, filtros JWT, handlers 401/403. |
| [`pedido/`](../src/main/java/com/sabore/pedido/) | CU-C4 Realizar pedido: cálculo de montos, estados `EstadoPedido` / `EstadoPago`, integración Mercado Pago (`PagoService`). |
| [`enums/`](../src/main/java/com/sabore/enums/) | Enumeraciones de dominio compartidas (`EstadoPedido`: ciclo de vida del pedido; `EstadoPago`: `PENDIENTE` / `APROBADO` / `RECHAZADO`). |
| [`exception/`](../src/main/java/com/sabore/exception/) | Errores de dominio y Problem Details global. |

## Contenido de cada módulo

| Pieza en el módulo | Contenido |
|--------------------|-----------|
| Entidad | `@Entity`, `@Embeddable` y relaciones JPA (p. ej. `Pedido`, `ItemPedido`). |
| Repositorio | Interfaces `JpaRepository` del módulo. |
| Servicio | `@Service` con reglas de negocio; orquesta repositorios y servicios de otros módulos. |
| Controlador | `@RestController`, `@RequestMapping`, parámetros `@Valid`; delega en el servicio. |
| DTOs | Records de request/response en el mismo paquete; sin anotaciones JPA. |
| `enums/` | Enumeraciones compartidas entre módulos. |
| `exception/` | Excepciones de dominio (`RuntimeException`) y `GlobalExceptionHandler`. |
| `validation/` | Anotaciones personalizadas y `ConstraintValidator` reutilizables. |
| `util/` | Helpers sin estado de dominio (archivos, HTTP helpers). |

Reglas:

- El **controlador REST** expone rutas en español (`/clientes/yo/pedidos`, no `/pedidos` suelto).
- Nuevo dominio → nuevo paquete bajo `com.sabore.<modulo>/` (espejo de `pedido/`, `plato/`, `promocion/`).
- La suite conserva carpetas heredadas por tipo y tests nuevos por feature. La ubicación y
  clasificación vigentes están en [`TEST_TREE.md`](../src/test/java/com/sabore/TEST_TREE.md).

## Añadir una nueva funcionalidad

1. **Paquete:** crear `com.sabore.<modulo>/` con entidad, repositorio, servicio, DTOs y controlador.
2. **Enums:** valores compartidos en [`enums/`](../src/main/java/com/sabore/enums/).
3. **Errores:** excepciones en `exception/` y handlers en `GlobalExceptionHandler`.
4. **Validación:** anotaciones reutilizables en `validation/`.
5. Registrar rutas públicas en [`SecurityConfig`](../src/main/java/com/sabore/config/security/SecurityConfig.java) si aplica.
6. Anotar handlers con `@AutorizadoPara`; ubicar y clasificar los tests según
   [`TEST_TREE.md`](../src/test/java/com/sabore/TEST_TREE.md).
7. Las **URLs REST** no dependen del paquete Java; actualizar [`api.md`](api.md) si cambian endpoints.

Si la operación añade o modifica endpoints, actualizar [`api.md`](api.md) en el mismo PR.

<a id="openapi-roles"></a>

## OpenAPI / Swagger: roles autorizados

Cada handler en un `*Controller` debe llevar `@AutorizadoPara` (`com.sabore.config.openapi`). SpringDoc antepone `**Roles autorizados:** …` en la descripción de la operación y publica la extensión `x-roles` en `/openapi.json`. Además **exige el rol en runtime**: `AutorizacionAspect` (AOP) lee la anotación en cada request y responde `403` si el rol no coincide (no es solo documentación).

| Caso | Anotación |
|------|-----------|
| Sin JWT | `@AutorizadoPara(publico = true)` + `@SecurityRequirements` |
| Un rol | `@AutorizadoPara(Rol.CLIENTE)` |
| Varios roles | `@AutorizadoPara({ Rol.CLIENTE, Rol.ADMINISTRADOR })` |

Cobertura verificada por `AutorizadoParaCoverageTest`.

<a id="nombres"></a>

## Nombres

El dominio se nombra en **español** (entidades, rutas, columnas). Los métodos y sufijos técnicos van en **inglés** alineado con el ecosistema Spring.

| Elemento | Convención | Ejemplos |
|----------|------------|----------|
| Subpaquete `dto` | dominio en español, minúsculas | `com.sabore.dto.cliente`, `com.sabore.dto.solicitud` |
| Entidad JPA | sustantivo español, PascalCase | `Usuario`, `Pedido`, `Solicitud` |
| Repositorio / Servicio / Controlador | entidad + sufijo técnico en inglés | `ClienteRepository`, `ClienteService`, `ClienteController` |
| DTO / Excepciones de dominio | entidad o concepto en español + rol en inglés/español | `CreateClienteRequest`, `UsuarioNotFoundException` |
| **Métodos** | **verbo inglés** + **entidad español** + contexto (camelCase) | `registerUsuario`, `getAllUsuarios`, `getClienteByIdForOwner` |
| Rutas REST | español | `/clientes`, `/login` |
| Campos JSON | español camelCase; fechas `dd/MM/yyyy` | `email`, `creadoEn`, `fechaNacimiento` |
| Tablas / columnas BD | español snake_case | `usuarios`, `contrasena_hash`, `creado_en` |

Reglas de método:

- **Verbo en inglés** (`get`, `create`, `update`, `delete`, `add`, `register`, `find`, …).
- **Entidad en español** dentro del nombre (`Usuario`, `Pedido`, plural `Usuarios` cuando aplique).
- Filtros, destino o rol en inglés: `getUsuarioByUsername`, `deleteUsuarioForOwner`, `updateUsuario`.
- Métodos de Spring Data Repository: si el nombre deriva de una propiedad (`findByUsername`), no hace falta repetir la entidad.

Infraestructura transversal (`config`, `validation`) y APIs de Spring mantienen el nombre original del ecosistema.

<a id="cabecera-de-archivos-java"></a>

## Cabecera de archivos `.java`

Cada archivo `.java` (producción y tests) empieza con un bloque `/* ... */` en español **antes** de `package`, en una o dos líneas, que explica qué responsabilidad tiene el archivo (no cómo está implementado).

```java
/*
 * Descripción breve del archivo en español.
 * Segunda línea opcional con contexto (ruta HTTP, código HTTP, dependencias clave).
 */
package com.sabore....
```

Reglas:

- Español, tono técnico y directo.
- Actualizar el bloque si cambia el propósito del archivo.
- No duplicar el Javadoc de clase: el bloque resume **el archivo**, el Javadoc detalla la API pública.
- Archivos nuevos siempre llevan bloque; no dejar `.java` sin él.

## Otras reglas

- Nuevas clases en la capa que corresponda; no mezclar entidades JPA en `dto/` ni DTOs en `model/`.
- Cambios mínimos y acotados a la tarea; no tocar estilo o paquetes no relacionados.
- **Conventional Commits** en español ([`.gitmessage`](../.gitmessage)).
- Comentarios de `application*.properties` en español; documentar valores aceptados de cada propiedad.
- Tests con H2 ([`src/test/resources/application.properties`](../src/test/resources/application.properties)); ejecutar `./mvnw -B -ntp test` antes de cerrar tarea.
