# AGENTS.md

Contexto para agentes de IA que trabajan en este repositorio. Documentación orientada a personas: [README.md](README.md), [docs/README.md](docs/README.md). Este archivo sigue la convención abierta [AGENTS.md](https://agents.md/).

## Resumen del proyecto

API REST **Sabore** con **Spring Boot 4**, **Spring Data JPA**, **PostgreSQL** en ejecución y **H2** en tests. **Spring Security** protege `/usuarios/**` con un filtro **JWT** (HS256) tipo Bearer; el **registro** (`POST /usuarios`) y el **login** (`POST /login`) son públicos según [SecurityConfig](src/main/java/com/sabore/security/SecurityConfig.java). **SpringDoc** expone OpenAPI y Swagger UI. El código está bajo el paquete `com.sabore`.

## Requisitos

- **Java 25** (alineado con `pom.xml` y CI).
- **Maven**: usa el wrapper **`./mvnw`** desde la raíz del repo (no asumas una versión global de `mvn`).
- **Docker** (opcional): app + Postgres vía Compose.

## Compilar

```bash
./mvnw -B -ntp package -DskipTests
```

Coincide con la etapa de imagen Docker. Usa `package` sin `-DskipTests` para ejecutar tests en la compilación.

## Ejecutar en local (recarga rápida)

**Spring Boot DevTools** reinicia la app al recompilar; no hace falta reconstruir la imagen Docker en cada cambio. Postgres en Compose, API en el host:

```bash
cp .env.example .env   # si aún no existe
docker compose -f docker-compose.dev.yml up -d
export JWT_SECRET=dev-only-change-me-use-a-long-random-string
./mvnw spring-boot:run
```

Por defecto JDBC a `localhost:5432` ([`application.properties`](src/main/resources/application.properties)); no uses `SPRING_DATASOURCE_URL` con host `sabore-db` fuera del contenedor. Detalles e IDE: [docs/development.md](docs/development.md).

## Docker (pila completa)

```bash
cp .env.example .env
docker compose up --build
```

- App: **8080**, Postgres: **5432** en el host. Detalles: [docs/docker.md](docs/docker.md).

## Tests

```bash
./mvnw -B -ntp test
```

Mismo comando que [`.github/workflows/ci.yml`](.github/workflows/ci.yml). Los tests usan **H2** en memoria ([`src/test/resources/application.properties`](src/test/resources/application.properties)); **no hace falta Postgres** para `test`. Conviene ejecutar tests antes de cerrar una tarea que cambie código.

## Estructura del código

El código de negocio se organiza **por módulo de dominio** (vertical slice), no por capas técnicas globales (`service/`, `repository/`, `api/`). Cada módulo agrupa entidad, persistencia, servicio, controlador, DTOs y errores propios. La infraestructura transversal queda en paquetes hermanos bajo `com.sabore`.

```
com.sabore/
├── App.java
├── config/          # OpenAPI, Jackson, CORS, JwtProperties
├── security/        # JWT, SecurityConfig, filtros
├── web/             # GlobalExceptionHandler, Problem Details
├── usuarios/        # módulo Usuarios
│   ├── Usuario.java           # entidad JPA (tabla users)
│   ├── UsuarioRepository.java
│   ├── UsuarioService.java
│   ├── UsuarioController.java # /usuarios
│   ├── dto/
│   └── errors/
└── auth/            # módulo Autenticación
    ├── AuthService.java
    ├── AuthController.java    # POST /login
    ├── dto/
    └── errors/
```

| Área | Propósito |
|------|-----------|
| [`App.java`](src/main/java/com/sabore/App.java) | Punto de entrada; escanea `com.sabore` y subpaquetes (entidades, repos, componentes). |
| [`usuarios/`](src/main/java/com/sabore/usuarios/) | Registro y CRUD de usuarios: `Usuario`, `UsuarioRepository`, `UsuarioService`, `UsuarioController`, `dto/`, `errors/`. |
| [`auth/`](src/main/java/com/sabore/auth/) | Login JWT: `AuthService`, `AuthController`, `dto/`, `errors/` (`InvalidCredentialsException`). Depende de `usuarios.UsuarioRepository`. |
| [`security/`](src/main/java/com/sabore/security/) | `SecurityConfig`, `JwtAuthenticationFilter`, `JwtService`, manejadores REST de entrada/denegación. |
| [`config/`](src/main/java/com/sabore/config/) | OpenAPI, Jackson, CORS, propiedades JWT. |
| [`web/`](src/main/java/com/sabore/web/) | `GlobalExceptionHandler` (importa excepciones de cada módulo), ayudantes Problem Details. |
| `src/main/resources/application.properties` | Configuración base; `application-prod.properties` para el perfil de producción. |

### Añadir un nuevo módulo de negocio

1. Crear `com.sabore.<modulo>/` con la misma forma: entidad (si aplica), repositorio, servicio, controlador bajo `/<recurso>` en la raíz, subcarpetas `dto/` y `errors/`.
2. Registrar rutas públicas en [`SecurityConfig`](src/main/java/com/sabore/security/SecurityConfig.java) si no requieren JWT.
3. Mapear excepciones del módulo en [`GlobalExceptionHandler`](src/main/java/com/sabore/web/GlobalExceptionHandler.java) o, si son muchas, un `@RestControllerAdvice` dentro del propio módulo.
4. Tests de integración en `src/test/java/com/sabore/<modulo>/`.
5. Las URLs REST no cambian al mover código entre paquetes; solo cambian los `package` Java.

## Convenciones

- Nuevas funcionalidades van en su módulo de dominio; evita reintroducir carpetas globales por capa (`service/`, `repository/`, `domain/`, `api/`).
- Respeta el estilo y el paquete existentes; cambios mínimos y acotados a la tarea.
- **Conventional Commits** para mensajes.
- Comentarios de configuración en **español** (véase `application*.properties`).

### Nombres de dominio (español) y métodos (inglés)

El modelo de negocio y la documentación del sistema usan **español** para entidades y conceptos de dominio. El código Java sigue esa alineación:

| Elemento | Convención | Ejemplos |
|----------|------------|----------|
| Paquete del módulo | sustantivo en español, minúsculas | `com.sabore.usuarios`, `com.sabore.pedidos` |
| Entidad JPA | sustantivo en español, PascalCase | `Usuario`, `Pedido`, `Carrito` |
| Repositorio, servicio, controlador | entidad + sufijo técnico en inglés | `UsuarioRepository`, `UsuarioService`, `UsuarioController` |
| DTO / excepciones de dominio | entidad o concepto en español + rol en inglés/español | `CreateUsuarioRequest`, `UsuarioResponse`, `UsuarioNotFoundException` |
| **Métodos** | **verbo en inglés** + **entidad en español** + **contexto en inglés** (camelCase) | `registerUsuario`, `getAllUsuarios`, `getUsuarioByIdForOwner`, `addPedidoToCarrito`, `getUsuariosByFilter` |
| Rutas REST | español en la URL del recurso | `/usuarios`, `/login` (tabla `users` sin cambiar) |
| Campos JSON / columnas BD | inglés técnico establecido | `username`, `password_hash`, `created_at` |

Reglas para métodos:

- El **verbo** va en inglés (`get`, `create`, `update`, `delete`, `add`, `register`, `find`, …).
- La **entidad de dominio** va en español dentro del nombre (`Usuario`, `Pedido`, plural `Usuarios` cuando aplique).
- El **resto del nombre** (filtros, destino, rol) en inglés: `getUsuarioByUsername`, `deleteUsuarioForOwner`, `updateUsuario`.
- Métodos de repositorio Spring Data: priorizar claridad; si el nombre deriva de una propiedad (`findByUsername`), no hace falta repetir la entidad en el método.

Infraestructura transversal (`security`, `config`, `web`) y APIs de frameworks (p. ej. `UsernamePasswordAuthenticationToken`) mantienen los nombres del ecosistema Spring en inglés.

### Comentario de cabecera en archivos `.java`

Cada archivo `.java` (producción y tests) debe empezar con un **bloque de comentario** en español, **antes** de la declaración `package`, que explique en una o dos frases el propósito del archivo (qué responsabilidad tiene, no cómo está implementado por dentro).

Formato:

```java
/*
 * Descripción breve del archivo en español.
 * Segunda línea opcional si aporta contexto (ruta HTTP, código HTTP, dependencias clave).
 */
package com.sabore....
```

Reglas:

- Redactar en **español**, tono técnico y directo.
- Actualizar el bloque si el propósito del archivo cambia de forma relevante.
- No duplicar en el bloque de cabecera lo que ya dice un Javadoc de clase; el bloque resume *el archivo*, el Javadoc puede detallar la API pública.
- Al crear archivos nuevos en un módulo, añadir siempre este bloque; no dejar `.java` sin él.

## Seguridad

- **No subas nunca** `.env` (está en gitignore). Usa [`.env.example`](.env.example) solo como plantilla.
- En producción: `JWT_SECRET` fuerte, contraseñas de BD fuertes y `SPRING_PROFILES_ACTIVE=prod` para que aplique [`application-prod.properties`](src/main/resources/application-prod.properties) (`ddl-auto=validate`, SpringDoc desactivado por defecto).

## Más lectura

- [README.md](README.md) — stack, inicio rápido, badge de CI  
- [docs/README.md](docs/README.md) — índice de guías  
- [docs/api.md](docs/api.md) — JWT, usuarios y login  
