# Convenciones

Reglas estrictas de arquitectura, naming y formato. Aplican a producción y tests. Contexto magro para agentes en [`../AGENTS.md`](../AGENTS.md).

## Arquitectura de código: capas globales (package-by-layer)

El código de negocio se organiza **por capa técnica** bajo `com.sabore`. Los DTOs de entrada/salida viven en `dto/` con subpaquetes por dominio (`auth`, `cliente`, `local`, …). La infraestructura transversal usa `config/` (incluye `config.security` y `config.openapi`).

```
com.sabore/
├── App.java
├── config/              # AdminProperties, CorsProperties, JacksonConfig, JwtProperties, OpenApiConfig, StorageProperties
│   ├── openapi/         # @AutorizadoPara, customizers SpringDoc
│   └── security/        # SecurityConfig, JwtAuthenticationFilter, Rest*Handler
├── controller/          # AuthController, ClienteController, AdministradorController, LocalController, SolicitudLocalController, …
├── service/             # *Service, JwtService, AdministradorInitializer, almacenamiento en disco
├── repository/          # UsuarioRepository, ClienteRepository, LocalRepository, SolicitudRepository, …
├── model/               # Usuario, Cliente, Local, Solicitud, …
│   └── enums/           # Rol, EstadoUsuario, EstadoSolicitud, Departamento, …
├── dto/
│   ├── auth/            # LoginRequest, LoginResponse
│   ├── cliente/         # CreateClienteRequest, ClienteResponse, …
│   ├── administrador/
│   ├── local/
│   └── solicitud/
├── exception/           # Excepciones de dominio + GlobalExceptionHandler
├── validation/          # @CiUruguaya, @NombreAlfabetico, @PasswordSegura, …
└── util/                # ImagenArchivoSupport, ProblemDetailHttpWriter, ContrasenaTemporalGenerator
```

| Área | Propósito |
|------|-----------|
| [`App.java`](../src/main/java/com/sabore/App.java) | Punto de entrada; escanea `com.sabore` y subpaquetes. |
| [`config/`](../src/main/java/com/sabore/config/) | `@ConfigurationProperties` y beans de configuración. |
| [`config/security/`](../src/main/java/com/sabore/config/security/) | Cadena Spring Security, filtros JWT, handlers 401/403. |
| [`controller/`](../src/main/java/com/sabore/controller/) | REST, validación `@Valid`, anotaciones OpenAPI. |
| [`service/`](../src/main/java/com/sabore/service/) | Reglas de negocio y transacciones. |
| [`repository/`](../src/main/java/com/sabore/repository/) | Spring Data JPA. |
| [`model/`](../src/main/java/com/sabore/model/) | Entidades JPA y embeddables. |
| [`exception/`](../src/main/java/com/sabore/exception/) | Errores de dominio y Problem Details global. |

## Contenido de cada capa

| Capa | Contenido |
|------|-----------|
| `controller` | `@RestController`, `@RequestMapping`, parámetros `@Valid`; sin lógica de negocio. |
| `service` | `@Service` / `@Component` con reglas de negocio; orquesta repositorios y utilidades. |
| `repository` | Interfaces `JpaRepository` sobre entidades de `model`. |
| `model` | Solo `@Entity`, `@Embeddable` y relaciones JPA; `model.enums` para enumeraciones de dominio. |
| `dto.<dominio>` | Records/clases de request y response; sin anotaciones JPA. |
| `exception` | Excepciones de dominio (`RuntimeException`) y `GlobalExceptionHandler`. |
| `validation` | Anotaciones personalizadas y `ConstraintValidator` reutilizables. |
| `util` | Helpers sin estado de dominio (archivos, HTTP helpers). |

Reglas:

- El **controlador REST** expone rutas en español (`/clientes`, no `/usuarios/clientes`); el paquete Java es siempre `controller`.
- Tras mover clases entre capas, **actualizar imports** en cascada; no asumir visibilidad package-private entre capas distintas.
- Tests de integración HTTP en [`src/test/java/com/sabore/integration/`](../src/test/java/com/sabore/integration/).

## Añadir una nueva funcionalidad

1. **Modelo:** entidad en `model/` (y enum en `model.enums` si aplica).
2. **Persistencia:** `*Repository` en `repository/`.
3. **API:** DTOs en `dto.<dominio>/`, servicio en `service/`, controlador en `controller/`.
4. **Errores:** excepciones en `exception/` y handlers en `GlobalExceptionHandler`.
5. **Validación:** anotaciones reutilizables en `validation/`.
6. Registrar rutas públicas en [`SecurityConfig`](../src/main/java/com/sabore/config/security/SecurityConfig.java).
7. Anotar handlers con `@AutorizadoPara`; tests en `integration/` si hay flujo HTTP.
8. Las **URLs REST** no dependen del paquete Java; actualizar [`api.md`](api.md) si cambian endpoints.

Si la operación añade o modifica endpoints, actualizar [`api.md`](api.md) en el mismo PR.

<a id="openapi-roles"></a>

## OpenAPI / Swagger: roles autorizados

Cada handler en un `*Controller` debe llevar `@AutorizadoPara` (`com.sabore.config.openapi`). SpringDoc antepone `**Roles autorizados:** …` en la descripción de la operación y publica la extensión `x-roles` en `/openapi.json`.

| Caso | Anotación |
|------|-----------|
| Sin JWT | `@AutorizadoPara(publico = true)` + `@SecurityRequirements` |
| Un rol | `@AutorizadoPara(Rol.CLIENTE)` |
| Varios roles | `@AutorizadoPara({ Rol.CLIENTE, Rol.ADMINISTRADOR })` |

Regla de agentes: [`.cursor/rules/openapi-roles.mdc`](../.cursor/rules/openapi-roles.mdc). Cobertura verificada por `AutorizadoParaCoverageTest`.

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
