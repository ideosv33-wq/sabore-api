---
name: docs-maintenance
description: >-
  Mantenimiento y actualización de la documentación de Sabore API en AGENTS.md,
  README.md y docs/. Usar siempre que cambien endpoints, módulos (usuarios,
  solicitudes, auth), SecurityConfig, Docker, arquitectura de paquetes, o el
  usuario pida revisar/arreglar/sincronizar documentación, enlaces rotos, api.md,
  árbol de AGENTS.md o actualizar docs tras un refactor — aunque no diga
  explícitamente "documentación".
---

# Mantenimiento de documentación (Sabore API)

Mantén alineados el código y estos archivos. Idioma: **español** en toda la documentación del repo.

## Mapa de archivos (qué actualizar y cuándo)

| Archivo | Rol | Actualizar cuando… |
|---------|-----|-------------------|
| [`README.md`](../../../README.md) | Cartel de proyecto: stack, puertos, setup rápido, enlaces a `docs/`. | Cambien puertos, comandos de arranque, stack visible, o el índice de documentación. |
| [`AGENTS.md`](../../../AGENTS.md) | Contexto **magro** para agentes: stack, árbol `com.sabore/`, cheat sheet, índice. | Nuevo módulo/paquete, rutas REST nuevas a alto nivel, comandos frecuentes, seguridad básica. |
| [`docs/README.md`](../../../docs/README.md) | Índice de guías en `docs/`. | Añadas o renombres una guía en `docs/`. |
| [`docs/conventions.md`](../../../docs/conventions.md) | Arquitectura detallada, naming, cabeceras `.java`, plantilla de módulo. | Cambie estructura de paquetes, convenciones de nombres o proceso "añadir módulo". |
| [`docs/api.md`](../../../docs/api.md) | **Fuente única** de catálogo de endpoints y `curl`; debe coincidir con Swagger. | Cualquier cambio en controladores, rutas públicas en `SecurityConfig`, DTOs o códigos de error expuestos. |
| [`docs/development.md`](../../../docs/development.md) | Desarrollo local, tests, Git, commits. | Cambien flujo dev, CI, DevTools o convenciones de PR. |
| [`docs/docker.md`](../../../docs/docker.md) | Compose, imagen, volúmenes, variables. | Cambien Docker, `.env.example` o perfiles Spring en prod. |

**No duplicar:** `AGENTS.md` resume; el detalle vive en `docs/conventions.md` y `docs/api.md`. El `README.md` no debe copiar tablas de endpoints.

## Arquitectura en documentación

El árbol bajo `com.sabore/` debe reflejar el código real. Módulos de dominio actuales (hermanos bajo `com.sabore/`):

- `usuarios/` — herencia JOINED, roles (`clientes`, `administradores`, `locales`), `media/` (avatares).
- `solicitudes/` — alta de locales (`Solicitud`, `SolicitudLocalService`, `/locales/solicitudes` e imágenes de producto en `/locales/solicitudes/{id}/imagenes/{orden}`).
- `auth/` — login JWT.
- Infra: `config/`, `security/`, `web/`.

Al mover código (p. ej. de `usuarios.locales` a `solicitudes`):

1. Actualizar árbol en **AGENTS.md** y diagrama en **docs/conventions.md**.
2. Añadir fila en la tabla de módulos de AGENTS con enlace a `src/main/java/com/sabore/<modulo>/`.
3. En **docs/api.md**, enlazar controladores relevantes (`../src/main/java/...`).

Las **URLs REST no cambian** al reorganizar paquetes; solo actualiza rutas en docs si el código cambió la ruta HTTP.

## Reglas de enlaces Markdown

Rutas relativas según ubicación del archivo:

| Desde | Hacia código | Hacia otro doc en `docs/` |
|-------|----------------|---------------------------|
| `AGENTS.md` (raíz) | `src/main/java/...` | `docs/archivo.md` |
| `docs/*.md` | `../src/main/java/...` | `archivo.md` o `../README.md` |
| `README.md` | `src/...` o `docs/...` | `docs/README.md` |

### Anclas internas

Los visores (GitHub, IDE) generan slugs **sin tildes** (`Endpoints públicos` → `#endpoints-publicos`, no `#endpoints-públicos`).

Para secciones enlazadas desde otros archivos o con tildes en el título, usa ancla explícita **antes** del encabezado:

```markdown
<a id="endpoints-publicos"></a>

### Endpoints públicos
```

Anclas ya fijadas en el repo (no cambiar el `id` sin actualizar todos los enlaces):

- `docs/conventions.md`: `nombres`, `cabecera-de-archivos-java`
- `docs/api.md`: `endpoints-publicos`

### Enlaces a código

- Enlaza archivos `.java` concretos, no solo carpetas, cuando documentes un endpoint.
- No enlaces `[.env](.env)` si el archivo no está en el repo; usa [`.env.example`](.env.example) con texto claro.

## Sincronizar `docs/api.md` con el código

1. Lee [`SecurityConfig`](../../../src/main/java/com/sabore/security/SecurityConfig.java): rutas públicas vs JWT.
2. Recorre controladores en `usuarios/**`, `solicitudes/**`, `auth/**`.
3. Actualiza tablas por rol (público, CLIENTE, LOCAL, ADMINISTRADOR).
4. Mantén el aviso superior: misma commit que cambie endpoints.
5. Revisa ejemplos `curl` (rutas, campos JSON en español camelCase).
6. Tabla de errores RFC 7807 alineada con [`GlobalExceptionHandler`](../../../src/main/java/com/sabore/web/GlobalExceptionHandler.java).

## Flujo de mantenimiento

### A. Tras cambio de código (mismo PR)

1. Identifica qué filas de la tabla "Mapa de archivos" aplican.
2. Edita solo esos archivos; cambios mínimos.
3. Ejecuta validación de enlaces (abajo).
4. Si tocaste endpoints, abre Swagger (`/swagger-ui.html`) o tests de integración y contrasta con `api.md`.

### B. Revisión de enlaces (solicitada o rutinaria)

Desde la raíz del repo:

```bash
python3 .agents/skills/docs-maintenance/scripts/validate_links.py
```

Si falla: corrige rutas o añade `<a id="..."></a>`. Vuelve a ejecutar hasta salida limpia.

Archivos comprobados por defecto: `AGENTS.md`, `README.md`, `docs/README.md`, `docs/api.md`, `docs/conventions.md`, `docs/development.md`, `docs/docker.md`.

### C. Nuevo módulo de dominio

Seguir [`docs/conventions.md`](../../../docs/conventions.md) sección "Añadir un nuevo módulo", más:

- Entrada en árbol y tabla de `AGENTS.md`.
- Fila en `docs/README.md` solo si hay guía nueva (no obligatorio para cada módulo).
- Endpoints en `docs/api.md` si expone REST.

## Estilo

- Prosa técnica en español, directa.
- Tablas para endpoints y mapas; bloques `bash` para comandos copiables.
- Enlaces markdown con rutas relativas correctas; evita URLs absolutas al repo salvo badge CI en README.
- No inventes endpoints ni propiedades no presentes en código o `application*.properties`.

## Qué no hacer

- No reescribir guías enteras sin pedido del usuario.
- No mover documentación a capas globales (`api/`, `service/` en docs).
- No sustituir `docs/api.md` por "ver Swagger" sin tablas.
- No commitear `.env` ni secretos; la plantilla es `.env.example`.

## Referencia rápida de comandos (para validar tras doc de desarrollo)

```bash
./mvnw -B -ntp test
```

Mismo criterio que CI; no requiere Postgres para tests unitarios/integración con H2.
