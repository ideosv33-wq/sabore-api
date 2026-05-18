# Convenciones

Reglas estrictas de arquitectura, naming y formato. Aplican a producción y tests. Contexto magro para agentes en [`../AGENTS.md`](../AGENTS.md).

## Arquitectura de código: vertical slice por módulo

El código de negocio se organiza **por módulo de dominio**, no por capas técnicas globales (`service/`, `repository/`, `api/`). La infraestructura transversal vive en paquetes hermanos bajo `com.sabore`.

```
com.sabore/
├── App.java
├── config/         # AdminProperties, CorsProperties, JacksonConfig, JwtProperties, OpenApiConfig, StorageProperties
├── security/       # JwtAuthenticationFilter, JwtService, SecurityConfig, Rest{AccessDenied,AuthenticationEntryPoint}Handler
├── web/            # GlobalExceptionHandler, ProblemDetailHttpWriter
├── usuarios/                       # módulo Usuarios (herencia JOINED)
│   ├── Usuario.java                # base; tabla usuarios
│   ├── UsuarioRepository.java
│   ├── enums/                      # EstadoUsuario, Rol, Departamento, …
│   ├── validations/                # @CiUruguaya, @NombreAlfabetico, @PasswordSegura
│   ├── errors/                     # EmailYaExisteException, CiYaExisteException, UsuarioNotFoundException, ImagenInvalidaException
│   ├── media/                      # almacenamiento en disco compartido (avatar vs imágenes de producto en solicitud)
│   │   ├── AlmacenamientoAvatarUsuarioService
│   │   └── AlmacenamientoImagenesProductoSolicitudService
│   ├── clientes/                   # rol CLIENTE → /clientes/yo (perfil y avatar)
│   │   ├── Cliente.java, Direccion.java
│   │   ├── ClienteRepository, ClienteService, ClienteController
│   │   └── dto/
│   ├── administradores/            # rol ADMINISTRADOR → /administradores
│   │   ├── Administrador.java, AdministradorInitializer
│   │   ├── AdministradorRepository, AdministradorService, AdministradorController
│   │   └── dto/
│   └── locales/                    # rol LOCAL → /locales, /locales/solicitudes, /media/locales
└── auth/                           # /login (depende de usuarios.UsuarioRepository)
    ├── AuthController, AuthService
    ├── dto/        # LoginRequest, LoginResponse
    └── errors/     # InvalidCredentialsException, UsuarioBloqueadoException
```

| Área                                                                                                          | Propósito                                                                |
|---------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------|
| [`App.java`](../src/main/java/com/sabore/App.java)                                                            | Punto de entrada; escanea `com.sabore` y subpaquetes.                    |
| [`config/`](../src/main/java/com/sabore/config/)                                                              | `@ConfigurationProperties` y beans de configuración.                     |
| [`security/`](../src/main/java/com/sabore/security/)                                                          | JWT, `SecurityConfig`, filtros, handlers REST.                           |
| [`web/`](../src/main/java/com/sabore/web/)                                                                    | `GlobalExceptionHandler`, Problem Details.                               |
| [`usuarios/`](../src/main/java/com/sabore/usuarios/)                                                          | Base `Usuario` + subpaquetes por rol y recursos compartidos.             |
| [`auth/`](../src/main/java/com/sabore/auth/)                                                                  | Login JWT por email.                                                     |

## Organización dentro de un módulo con varias entidades

Cuando un módulo agrupa varios roles (como `usuarios`), se subdivide en carpetas por **entidad** más carpetas compartidas del módulo. Cada subcarpeta de entidad contiene su propio vertical slice: entidad JPA, repositorio, servicio, controlador y `dto/`.

| Carpeta             | Contenido                                                                                                |
|---------------------|----------------------------------------------------------------------------------------------------------|
| Raíz del módulo     | Entidad base, repositorio base y lógica transversal del agregado raíz (`Usuario`, `UsuarioRepository`).  |
| `enums/`            | Enumeraciones de dominio del módulo.                                                                     |
| `validations/`      | Anotaciones y `ConstraintValidator` reutilizables (plural: `validations`, no `validation`).              |
| `errors/`           | Excepciones de dominio compartidas por varios subtipos.                                                  |
| `<entidad>/`        | Un subpaquete por rol/subtipo (`clientes`, `administradores`, …): entidad, `*Repository`, `*Service`, `*Controller`, auxiliares. |
| `<entidad>/dto/`    | DTOs de entrada/salida de esa entidad solamente.                                                         |

Reglas:

- El **controlador REST** vive en la raíz de la API (`/clientes`, no `/usuarios/clientes`); solo cambia el paquete Java.
- Los **tests** replican la misma forma: `src/test/java/com/sabore/<modulo>/<entidad>/`.
- Validaciones específicas de una entidad pueden vivir en `validations/` del módulo o, si son ultra específicas, junto a esa entidad.

## Añadir un nuevo módulo

1. Crear `com.sabore.<modulo>/`. Si hay una sola entidad: repositorio, servicio, controlador, `dto/`, `errors/`. Si hay varios subtipos: aplicar la plantilla anterior (`enums/`, `validations/`, `<entidad>/`, …).
2. Registrar rutas públicas en [`SecurityConfig`](../src/main/java/com/sabore/security/SecurityConfig.java) (o dejar que apliquen las protegidas por defecto).
3. Mapear excepciones del módulo en [`GlobalExceptionHandler`](../src/main/java/com/sabore/web/GlobalExceptionHandler.java) o en un `@RestControllerAdvice` propio del módulo.
4. Replicar tests en `src/test/java/com/sabore/<modulo>/` (subcarpeta `<entidad>/` si aplica).
5. Las **URLs REST** no cambian al reorganizar paquetes; solo el `package` Java.

Si la operación añade o modifica endpoints, actualizar [`api.md`](api.md) en el mismo PR.

<a id="openapi-roles"></a>

## OpenAPI / Swagger: roles autorizados

Cada handler en un `*Controller` debe llevar `@AutorizadoPara` (`com.sabore.config.openapi`). SpringDoc antepone `**Roles autorizados:** …` en la descripción de la operación y publica la extensión `x-roles` en `/v3/api-docs`.

| Caso | Anotación |
|------|-----------|
| Sin JWT | `@AutorizadoPara(publico = true)` + `@SecurityRequirements` |
| Un rol | `@AutorizadoPara(Rol.CLIENTE)` |
| Varios roles | `@AutorizadoPara({ Rol.CLIENTE, Rol.ADMINISTRADOR })` |

Regla de agentes: [`.cursor/rules/openapi-roles.mdc`](../.cursor/rules/openapi-roles.mdc). Cobertura verificada por `AutorizadoParaCoverageTest`.

<a id="nombres"></a>

## Nombres

El dominio se nombra en **español** (entidades, rutas, columnas, paquetes de módulo). Los métodos y sufijos técnicos van en **inglés** alineado con el ecosistema Spring.

| Elemento                                  | Convención                                                  | Ejemplos                                                          |
|-------------------------------------------|-------------------------------------------------------------|-------------------------------------------------------------------|
| Paquete del módulo                        | sustantivo español, minúsculas                              | `com.sabore.usuarios`, `com.sabore.pedidos`                       |
| Entidad JPA                               | sustantivo español, PascalCase                              | `Usuario`, `Pedido`, `Carrito`                                    |
| Repositorio / Servicio / Controlador      | entidad + sufijo técnico en inglés                          | `UsuarioRepository`, `UsuarioService`, `UsuarioController`        |
| DTO / Excepciones de dominio              | entidad o concepto en español + rol en inglés/español       | `CreateUsuarioRequest`, `UsuarioResponse`, `UsuarioNotFoundException` |
| **Métodos**                               | **verbo inglés** + **entidad español** + contexto inglés (camelCase) | `registerUsuario`, `getAllUsuarios`, `getUsuarioByIdForOwner`, `addPedidoToCarrito` |
| Rutas REST                                | español                                                     | `/clientes`, `/login`                                             |
| Campos JSON                               | español camelCase; fechas `dd/MM/yyyy`                      | `email`, `creadoEn`, `fechaNacimiento`, `estado`                  |
| Tablas / columnas BD                      | español snake_case                                          | `usuarios`, `contrasena_hash`, `creado_en`, `ruta_foto`           |

Reglas de método:

- **Verbo en inglés** (`get`, `create`, `update`, `delete`, `add`, `register`, `find`, …).
- **Entidad en español** dentro del nombre (`Usuario`, `Pedido`, plural `Usuarios` cuando aplique).
- Filtros, destino o rol en inglés: `getUsuarioByUsername`, `deleteUsuarioForOwner`, `updateUsuario`.
- Métodos de Spring Data Repository: si el nombre deriva de una propiedad (`findByUsername`), no hace falta repetir la entidad.

Infraestructura transversal (`security`, `config`, `web`) y APIs de Spring (p. ej. `UsernamePasswordAuthenticationToken`) mantienen el nombre original del ecosistema.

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

- Nuevas funcionalidades en su módulo de dominio; evitar reintroducir carpetas globales por capa.
- Cambios mínimos y acotados a la tarea; no tocar estilo o paquetes no relacionados.
- **Conventional Commits** en español ([`.gitmessage`](../.gitmessage)).
- Comentarios de `application*.properties` en español; documentar valores aceptados de cada propiedad.
- Tests con H2 ([`src/test/resources/application.properties`](../src/test/resources/application.properties)); ejecutar `./mvnw -B -ntp test` antes de cerrar tarea.
