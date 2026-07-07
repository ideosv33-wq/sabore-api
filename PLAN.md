# PLAN.md — Correcciones pre-producción (sabore-api)

Plan de trabajo derivado de una revisión de código completa realizada el 2026-07-05, antes del primer despliegue a producción. Cada hallazgo fue verificado leyendo el código real (no es una lista especulativa).

## Cómo usar este documento (instrucciones para el agente que ejecute este plan)

- Cada hallazgo tiene una lista de tareas con checkboxes `[ ]`. Marcá `[x]` únicamente cuando la tarea esté hecha **y verificada** (compilando/testeando, no solo editada).
- Trabajá los hallazgos en el orden en que aparecen (🔴 Crítico → 🟠 Alto → 🟡 Medio); dentro de cada nivel, en el orden listado.
- No marques una tarea como completa si rompiste tests existentes. Corré `./mvnw -B -ntp test` después de cada hallazgo cerrado.
- Los números de línea referenciados corresponden al estado del repo en el momento de esta revisión; si el archivo cambió, ubicá el código por contexto/nombre de método, no asumas que la línea sigue siendo exacta.
- Seguí las convenciones del repo: [`docs/conventions.md`](docs/conventions.md) (naming en español, cabecera de archivo, Conventional Commits). No hagas cambios de estilo no relacionados con la tarea.
- Si un hallazgo requiere una decisión de producto/arquitectura (marcado explícitamente abajo como "Requiere decisión"), no la tomes por tu cuenta: dejá la tarea sin marcar y anotá la pregunta en una sub-línea `> Pregunta para el humano: ...` dentro del propio checklist.
- Al cerrar cada hallazgo, agregá un test de regresión si el hallazgo es un bug (no solo un fix directo).

---

## 🔴 Crítico (bloqueantes para producción)

### CRIT-1 — Endpoints `/cliente` (singular) sin protección real de Spring Security

**Problema:** [`SecurityConfig.java:59`](src/main/java/com/sabore/config/security/SecurityConfig.java#L59) solo exige `authenticated()` para `/clientes/**` (plural), `/locales/**`, `/administradores/**`, `/categorias/**`. Pero [`ClienteController.java:24`](src/main/java/com/sabore/usuario/cliente/ClienteController.java#L24) y `PlatoClienteController` mapean a `/cliente` (singular) — caen en `anyRequest().permitAll()` (línea 61). Además, [`JwtAuthenticationFilter.java:48-52`](src/main/java/com/sabore/config/security/JwtAuthenticationFilter.java#L48-L52) deja pasar la request si no hay header `Authorization` (no la rechaza), así que estos endpoints se ejecutan sin token con `@AuthenticationPrincipal String email = null`, dependiendo únicamente de chequeos manuales en el service.

- [x] Listar con `grep -rn '@RequestMapping("/cliente' src/main/java` todos los controladores que mapean a `/cliente` singular (identificados `ClienteController`, `PlatoClienteController` y además `FcmController` — este último es CRIT-2).
- [x] Decidir la corrección correcta: unificar la ruta base a `/clientes` (romper compatibilidad con el front) **o** agregar `/cliente/**` al matcher de `authenticated()` en `SecurityConfig.java`. **Decisión tomada**: el front ya consume `/cliente/**`, por lo que se agrega el matcher (no se renombra la ruta) para no romper compatibilidad.
- [x] Aplicar el fix elegido en `SecurityConfig.java` (se agregó `/cliente/**` a `authenticated()` y un `permitAll` explícito para el único endpoint legacy público `POST /cliente/plato`).
- [x] Verificar que cada endpoint bajo `/cliente/**` siga teniendo su propio chequeo de pertenencia (email del `@AuthenticationPrincipal` contra el recurso solicitado), no solo el `@AutorizadoPara`. `ClienteController`/`PlatoClienteController` derivan el cliente del principal y filtran por él (sin IDOR). `FcmController` toma un `id` del path → se aborda en CRIT-2.
- [x] Agregar un test de integración que golpee `/cliente/locales` (y los demás endpoints de `ClienteController`/`PlatoClienteController`) **sin** header `Authorization` y confirme `401` (`ClienteSecurityIntegrationTest`).
- [x] Correr `./mvnw -B -ntp test` y confirmar verde.

### CRIT-2 — `FcmController` sin autenticación, IDOR explotable

**Problema:** [`FcmController.java:22`](src/main/java/com/sabore/socket/FcmController.java#L22) (`POST /cliente/{id}/registrar-token`) no valida token ni que `id` pertenezca al usuario autenticado. [`FcmService.java:28`](src/main/java/com/sabore/socket/FcmService.java#L28) escribe directo con `clienteRepository.findById(id)`. Cualquiera sin loguearse puede sobrescribir el token push de cualquier cliente (IDs correlativos y enumerables).

- [x] Agregar `@AutorizadoPara(Rol.CLIENTE)` y un parámetro `@AuthenticationPrincipal String email` en `FcmController.registrarToken`.
- [x] En `FcmService.registrarToken`, cambiar la firma para recibir el `email` autenticado en vez de (o además de) el `id` del path, y validar que el cliente resuelto por `id` coincida con el cliente autenticado por `email` — lanzar una excepción de autorización (ej. `AccessDeniedException` o una excepción de dominio existente) si no coincide. Se resuelve el cliente por `email` y se lanza `AccessDeniedException` (→ 403) si su id no coincide con el del path.
- [x] Confirmar que, tras el fix de CRIT-1, la ruta `/cliente/{id}/registrar-token` quede efectivamente bajo `authenticated()` (test de 401 sin token en `FcmIntegrationTest`).
- [x] Eliminar el bloque muerto/comentado en [`FcmService.java:25-27`](src/main/java/com/sabore/socket/FcmService.java#L25-L27) (`if (tokenFcm == null...) { // return ResponseEntity... }`) y reemplazarlo por una validación real que rechace token vacío (se lanza `TokenFcmInvalidoException` → 400 vía nuevo handler en `GlobalExceptionHandler`).
- [x] Agregar tests: (a) sin token → 401; (b) cliente autenticado intentando registrar token de **otro** cliente → 403; (c) token vacío → 400; (d) caso feliz (`FcmIntegrationTest`).

### CRIT-3 — `@AutorizadoPara` no autoriza nada en tiempo de ejecución

**Problema:** [`AutorizadoPara.java`](src/main/java/com/sabore/config/openapi/AutorizadoPara.java) y [`OpenApiAutorizacionCustomizer.java`](src/main/java/com/sabore/config/openapi/OpenApiAutorizacionCustomizer.java) solo alimentan la descripción de Swagger (`x-roles`). No hay `@PreAuthorize`, `@Secured` ni aspecto AOP que lea esta anotación en runtime. Es la causa raíz de CRIT-1/CRIT-2: cualquier desarrollador que olvide el chequeo manual de rol/dueño en un service deja el endpoint expuesto sin red de seguridad del framework.

- [x] Auditar (`grep -rn "@AutorizadoPara" src/main/java`) todos los métodos anotados y, para cada uno, confirmar que el service subyacente efectivamente valida el rol/dueño del recurso (no solo Swagger). Documentar en este mismo checklist (como sub-ítems) cualquier otro endpoint sin backstop real que se encuentre además de CRIT-1/CRIT-2.
  - [x] Sub-hallazgos encontrados en la auditoría: los únicos endpoints anotados sin backstop de rol a nivel framework eran los de CRIT-1 (`/cliente/**` fuera del matcher `authenticated()`) y CRIT-2 (`FcmController`, sin chequeo de pertenencia). Con el aspecto implementado abajo, **todos** los endpoints `@AutorizadoPara(Rol.X)` quedan con un gate de rol a nivel framework, por lo que no restan sub-hallazgos de rol pendientes. La verificación de **pertenencia/dueño** (IDOR) sigue siendo responsabilidad de cada service — el aspecto solo valida rol, no propiedad del recurso (los casos conocidos se atendieron en CRIT-1/CRIT-2).
- [x] Implementar un aspecto AOP (`@Aspect`) o un `HandlerInterceptor` que lea `@AutorizadoPara` en cada request y verifique el rol del `Authentication` del `SecurityContextHolder` contra los roles declarados, devolviendo 403 si no coincide. Esto convierte la anotación en un control real, no solo documentación.
  **Decisión tomada**: mantener `@AutorizadoPara` (por su integración con Swagger) y hacerla ejecutar la autorización vía AOP. Implementado en `AutorizacionAspect` (`@Before` sobre `@annotation(AutorizadoPara)`): salta los `publico=true` y los que no declaran roles; para el resto resuelve el rol vía `UsuarioRepository.findByEmail` (misma normalización que los filtros existentes) y lanza `AccessDeniedException` si no coincide. El `AccessDeniedException` lo traduce el `GlobalExceptionHandler` a un ProblemDetail 403 (misma forma que `RestAccessDeniedHandler`). Se agregó la dependencia `spring-boot-starter-aspectj` (nombre del starter AOP en Spring Boot 4).
- [x] Una vez implementado el mecanismo, agregar un test que falle si un método con `@AutorizadoPara(Rol.LOCAL)` es invocado por un usuario con rol `CLIENTE` (403 esperado). Cubierto por `AutorizacionAspectTest` (unitario) y `AutorizacionAspectIntegrationTest` (HTTP end-to-end: CLIENTE → endpoint de LOCAL → 403 del aspecto; LOCAL → pasa el gate).
- [x] Correr la suite completa de tests de integración para confirmar que no se rompió ningún flujo existente (466 tests en verde; los chequeos manuales de los services siguen funcionando en paralelo al aspecto).

### CRIT-4 — `DDL auto=update` sin migraciones versionadas

**Problema:** [`.env.example:32`](.env.example#L32) define `SPRING_JPA_HIBERNATE_DDL_AUTO=update`, referenciado sin override para producción en [`application.properties:31`](src/main/resources/application.properties#L31). No existe carpeta `db/migration` ni dependencia Flyway/Liquibase en `pom.xml`. Hibernate altera el esquema en cada arranque según el mapeo de entidades vigente, sin historial versionado ni rollback posible.

- [x] Agregar dependencia Flyway (`org.flywaydb:flyway-core` + `flyway-database-postgresql` si aplica a la versión de Postgres 18) al `pom.xml`. En Spring Boot 4 la autoconfig de Flyway vive en un módulo aparte: se usa `spring-boot-starter-flyway` (trae flyway-core + la integración; `flyway-core` solo NO activa Flyway) + `flyway-database-postgresql`. Versiones del BOM (Flyway 11.14.1).
- [x] Generar el baseline de migraciones: crear `src/main/resources/db/migration/V1__baseline.sql` a partir del esquema actual generado por Hibernate. Sin Docker/Postgres local, se generó con la exportación de esquema de Hibernate (`jakarta.persistence.schema-generation.scripts`) usando el `PostgreSQLDialect` y las MISMAS estrategias de nombres que Spring Boot en runtime (`SpringImplicitNamingStrategy` + `CamelCaseToUnderscoresNamingStrategy`), vía la herramienta `SchemaBaselineGenerator` (test/tools, no corre en la suite normal). Se curó un `not null` duplicado en `administradores` (por `columnDefinition` + `nullable=false`).
- [x] Cambiar `SPRING_JPA_HIBERNATE_DDL_AUTO` a `validate` en `.env.example` y en cualquier `.env` real de producción/VPS (documentar el cambio en `docs/docker.md` o `docs/development.md`). Cambiado a `validate` en `.env.example` (con comentario) y documentado en `docs/docker.md` (nueva sección "Migraciones de base de datos (Flyway)"). El `.env` local de dev (que había quedado en `update`) también se corrigió a `validate` (ver MEDIO-8), y la nueva plantilla `.env.prod.example` ya nace en `validate`. **Operativo pendiente**: al regenerar el `.env` del VPS desde `.env.prod.example` queda en `validate`; verificar el VPS actual.
- [x] Mantener `SPRING_JPA_HIBERNATE_DDL_AUTO=update` únicamente en `.env.test` si los tests dependen de la creación automática del esquema en H2. Confirmado: los tests NO usan `update` sino `create-drop` (hardcodeado en `src/test/resources/application.properties`); además se agregó `spring.flyway.enabled=false` para que Flyway (DDL de Postgres) no corra contra H2.
- [x] Agregar el flyway baseline y cualquier migración pendiente al control de versiones (no a `.gitignore`). `V1__baseline.sql` versionado en `src/main/resources/db/migration`.
- [x] Actualizar `docker-entrypoint.sh` / documentación de deploy para explicar que las migraciones corren automáticamente al arrancar la app y qué hacer si una migración falla en producción. El entrypoint no requiere cambios (Flyway corre solo al arrancar Spring Boot); documentado el flujo y la recuperación ante fallo (`flyway_schema_history`, `flyway repair`) en `docs/docker.md`.
- [x] Correr `./mvnw -B -ntp test` y validar que el arranque contra H2 (tests) y contra Postgres (docker-compose) sigan funcionando con `validate`. Tests (H2) en verde: 466. **Arranque contra Postgres real VERIFICADO**: contra un Postgres 18 fresco, Flyway aplicó `V1__baseline.sql` (`Migrating schema "public" to version "1 - baseline"` → success), Hibernate `validate` aceptó el esquema (contexto arrancó) y los initializers insertaron datos correctamente (1 admin en `usuarios`, 6 `categorias`) — confirma que el baseline crea un esquema sobre el que los INSERT/mapeos funcionan. Las 18 tablas de entidades + `flyway_schema_history` quedaron creadas.

### CRIT-5 — Bug de reentrada en confirmación de pago de Mercado Pago

**Problema:** [`PedidoService.java:198-206`](src/main/java/com/sabore/pedido/PedidoService.java#L198-L206) — en `confirmarPagoMercadoPago`, cada vez que `estadoPago` resuelve `APROBADO` se fuerza `pedido.setEstadoPedido(EstadoPedido.EN_ESPERA)` y se reenvía la notificación al local (`notificarLocalNuevoPedido`), **sin comprobar el estado previo del pedido**. Si el cliente recarga la página de éxito o el endpoint se invoca dos veces (doble clic, reintento de red, botón "atrás" del navegador), un pedido ya `ENVIADO`/`ENTREGADO`/`CANCELADO` puede revertirse a `EN_ESPERA` y disparar una notificación duplicada al local.

- [x] En `PedidoService.confirmarPagoMercadoPago`, agregar guarda de idempotencia: si `pedido.getEstadoPago() == EstadoPago.APROBADO` ya antes de esta llamada (o si `pedido.getEstadoPedido()` ya no es el estado inicial esperable), no volver a mutar `estadoPedido` ni reenviar la notificación. Implementado: se captura `estadoPagoPrevio` antes de sobrescribir; solo se notifica si `pagoReciénAprobado` (`estadoPago == APROBADO && estadoPagoPrevio != APROBADO`) **y** el pedido sigue en su estado inicial. Se eliminó el `setEstadoPedido(EN_ESPERA)` incondicional (era el que revertía pedidos ya avanzados).
- [x] Definir explícitamente cuál es el conjunto de estados de `EstadoPedido` desde los que es válido transicionar a `EN_ESPERA` por confirmación de pago y validar la transición antes de aplicarla. Nota: `aplicarEstadosIniciales` crea el pedido MP con `estadoPedido=EN_ESPERA` + `estadoPago=PENDIENTE` (no existe `PENDIENTE_PAGO`), por lo que el **único** estado inicial válido para confirmar es `EN_ESPERA`; desde `ENVIADO`/`ENTREGADO`/`RECHAZADO`/`CANCELADO` no se confirma (guarda `pedidoEnEstadoInicial`).
- [x] Agregar test: llamar `confirmarPagoMercadoPago` dos veces seguidas y confirmar que la segunda no reenvía notificación ni cambia el estado si el pedido ya avanzó. Cubierto por `confirmarPago_segundaLlamadaConPedidoAvanzado_noRevierteNiRenotifica` (local envía el pedido entre llamadas → queda `ENVIADO`, una sola notificación) y `confirmarPago_segundaLlamadaPagoYaAprobado_noRenotifica` (doble llamada sin avance → una sola notificación).
- [x] Agregar test: llamar `confirmarPagoMercadoPago` sobre un pedido ya `CANCELADO` y confirmar que no "revive" a `EN_ESPERA`. Cubierto por `confirmarPago_pedidoCancelado_noReviveAEnEspera` (queda `CANCELADO`, sin notificación).
- [x] Correr `./mvnw -B -ntp test`. Suite completa en verde: 469 tests.

---

## 🟠 Alto

### ALTO-1 — Sin webhook/IPN de Mercado Pago (confirmación depende del navegador)

**Problema:** La confirmación de pago depende de que el navegador del cliente vuelva a `confirmarPagoMercadoPago`. Si cierra el navegador tras pagar, el pedido queda `PENDIENTE` para siempre, sin reconciliación server-side.

- [ ] Revisar la documentación de Mercado Pago Checkout Pro para webhooks (`IPN`/`webhooks` de notificación de pago) y evaluar agregar un endpoint público `POST /webhooks/mercadopago` que reciba la notificación async del lado de MP.
  **Requiere decisión**: implica exponer un endpoint público adicional; validar la firma/autenticidad de MP (header `x-signature`) es obligatorio para no repetir el problema de CRIT-2 en un endpoint nuevo.
  > Pregunta para el humano: ¿tenés ya configurada una URL de notificación en el panel de Mercado Pago, o hay que dar de alta el webhook desde cero?
- [ ] Si se implementa el webhook: reutilizar la lógica de `PagoService.validarPagoMercadoPago` (re-consultar el pago contra la API de MP, no confiar en el payload del webhook) y aplicar la misma guarda de idempotencia de CRIT-5.
- [ ] Como alternativa/complemento más simple si el webhook no es viable a corto plazo: agregar un job programado (`@Scheduled`) que reconcilie pedidos `PENDIENTE` de más de N minutos re-consultando su estado contra la API de Mercado Pago.
- [ ] Agregar test de integración simulando la notificación del webhook (o el job de reconciliación) con pago aprobado y confirmar que el pedido pasa a `EN_ESPERA` sin intervención del navegador del cliente.

### ALTO-2 — Sin locking optimista (`@Version`) — riesgo de "lost update" en saldo/cupón

**Problema:** Ninguna entidad tiene `@Version`. [`PedidoService.cancelarPedido`](src/main/java/com/sabore/pedido/PedidoService.java) y `rejectPedido` hacen `cliente.setCupon(cliente.getCupon() + monto)` como read-modify-write sin lock — dos cancelaciones/rechazos concurrentes sobre pedidos del mismo cliente pueden perder una actualización de saldo.

- [ ] Agregar campo `@Version private Long version;` a la entidad `Cliente` (y evaluar si `Pedido` también lo necesita dado que tiene múltiples transiciones de estado concurrentes posibles).
- [ ] Confirmar que `OptimisticLockException` se traduzca a una respuesta HTTP razonable (ej. 409 Conflict) en `GlobalExceptionHandler` — agregar el manejo si no existe.
- [ ] Revisar todos los puntos donde se hace `cliente.setCupon(...)` (buscar con `grep -rn "setCupon" src/main/java`) y confirmar que todos pasan por una transacción `@Transactional` que ahora respetará el chequeo de versión.
- [ ] Agregar un test que simule dos hilos/transacciones concurrentes modificando el cupón del mismo cliente y confirme que una de las dos falla con conflicto en vez de perder la actualización (puede requerir un test de integración con dos `EntityManager`/transacciones manuales, o documentar el escenario si el framework de test no permite simular concurrencia real).

### ALTO-3 — N+1 queries en listados paginados de pedidos

**Problema:** [`PedidoRepositoryImpl.findByClienteWithFilters` / `findByLocalWithFilters` (líneas 57-175)](src/main/java/com/sabore/pedido/PedidoRepositoryImpl.java) — usados por los endpoints de historial paginado (mayor volumen de tráfico) — construyen `CriteriaQuery<Pedido>` sin `JOIN FETCH`, a diferencia de las queries `@Query` con `JOIN FETCH` para pedido único ([`PedidoRepository.java:20-28`](src/main/java/com/sabore/pedido/PedidoRepository.java#L20-L28)).

- [ ] En `PedidoRepositoryImpl`, agregar `fetch()` (JPA Criteria API) para `items`, `local` y `cliente` en las queries de `findByClienteWithFilters`/`findByLocalWithFilters`, con cuidado de no duplicar filas por el fetch de una colección (`items` es `@OneToMany`) — usar `distinct(true)` en el `CriteriaQuery` o resolver el fetch de `items` en una segunda consulta por lote (`@BatchSize` en la entidad `Pedido` como alternativa más simple).
- [ ] Evaluar la alternativa más simple: anotar `Pedido.items` con `@BatchSize(size = N)` (Hibernate) para convertir el N+1 en un número acotado de queries por página, si el `JOIN FETCH` con paginación resulta complejo (el combo `JOIN FETCH` + colección + `Pageable` es conocido por generar problemas de paginación en memoria).
- [ ] Agregar un test que cuente las queries SQL ejecutadas (ej. con un `StatementInspector` de Hibernate o `hibernate.generate_statistics=true` + aserción sobre el contador) para un listado de N pedidos y confirme que el número de queries no crece linealmente con N.
- [ ] Medir con `spring.jpa.show-sql=true` en local antes/después del fix para confirmar la reducción real de queries.

### ALTO-4 — Falta `spring-boot-starter-actuator`

**Problema:** No hay `/actuator/health` ni métricas (Micrometer/Prometheus) para monitoreo en producción.

- [x] Agregar dependencia `org.springframework.boot:spring-boot-starter-actuator` al `pom.xml`. Agregada (versión gestionada por el BOM de Boot 4).
- [x] Configurar en `application.properties` / `.env.example` qué endpoints exponer. `management.endpoints.web.exposure.include=${MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE:health,info}` (default conservador `health,info`, overridable por env). Además: `show-details=never`/`show-components=never` (health sólo UP/DOWN, sin filtrar internals), `management.health.mail.enabled=false` (un blip de SMTP no debe marcar el contenedor unhealthy) e `info.app.name` + `management.info.env.enabled=true` para que `/actuator/info` tenga contenido. **Nota**: el bloque se duplicó en `src/test/resources/application.properties` porque ese archivo shadowea al de `main` en el classpath de test.
- [x] Restringir el acceso a endpoints sensibles de Actuator. `SecurityConfig`: `/actuator/health` (+`/health/**`) `permitAll`; `/actuator/**` restante vía `.access(RolAdministradorAuthorizationManager)`. Como el filtro JWT sólo asigna `ROLE_USER` (el rol real se resuelve en BD), se creó `RolAdministradorAuthorizationManager` (implementa `AuthorizationManager.authorize`, Spring Security 7) que resuelve el rol por email igual que `AutorizacionAspect` y sólo autoriza `ADMINISTRADOR`. Verificado en runtime: `/actuator/info` y `/actuator/metrics` → 401 sin token; CLIENTE → 403; ADMINISTRADOR → 200.
- [x] Conectar el healthcheck de `docker-compose.yml` (ver ALTO-5) a `/actuator/health`. Hecho junto con ALTO-5.
- [x] Documentar en `docs/docker.md` cómo consultar el health/métricas en el VPS. Nueva sección "Health, monitoreo y memoria (Actuator)".
- [x] Test de integración `ActuatorSecurityIntegrationTest` (health público 200 + status UP sin componentes; info sin token 401; info con CLIENTE 403; info con ADMINISTRADOR 200). Suite completa: 476 tests en verde.

### ALTO-5 — Contenedor de la app sin healthcheck ni límites de memoria

**Problema:** `docker-compose.yml` define healthcheck para `sabore-db` pero no para `sabore-app`. No hay `mem_limit`/`deploy.resources` ni flags JVM de memoria (`-XX:MaxRAMPercentage`) en `Dockerfile`/`docker-entrypoint.sh` — riesgo de que la JVM sobreestime la RAM disponible y el proceso sea OOM-killed en un VPS con memoria limitada.

- [x] Agregar bloque `healthcheck` al servicio `sabore-app` en `docker-compose.yml` apuntando a `/actuator/health`. Usa `wget` de busybox (incluido en la imagen Alpine) verificando `"status":"UP"`; `interval:15s`, `timeout:5s`, `retries:5`, `start_period:60s` para el warm-up de Spring Boot + Flyway.
- [x] Agregar `mem_limit`/`mem_reservation` al servicio `sabore-app`. **Respuesta del humano: VPS con 8 GB de RAM** → `mem_limit: 2g`, `mem_reservation: 1g` (deja margen para `sabore-db` y `mailpit`). Se usó `mem_limit` (no `deploy.resources`) porque `docker compose up` lo respeta directamente sin swarm.
- [x] Modificar `docker-entrypoint.sh` para incluir `-XX:MaxRAMPercentage=75.0` al lanzar `java -jar app.jar`. Vía variable `JAVA_MEM_OPTS` (default `-XX:MaxRAMPercentage=75.0`, overridable por env). Verificado en runtime: PID 1 = `java -XX:MaxRAMPercentage=75.0 -jar /app/app.jar`, `MaxHeapSize` efectivo = 1.5 GiB (75% de 2 GB).
- [x] Probar `docker compose up --build` con el límite de memoria configurado. **VERIFICADO**: `docker compose up -d --build` construyó la imagen, la app arrancó y el healthcheck pasó a `healthy`; `/actuator/health` → 200 `{"status":"UP"}`; uso de memoria 438 MiB / 2 GiB (21%); heap capado a 1.5 GiB por el `mem_limit`.

### ALTO-6 — Pipeline de CI incompleto para producción

**Problema:** [`.github/workflows/ci.yml`](.github/workflows/ci.yml) solo compila y testea (`./mvnw -B -ntp package`). No hay build/push de imagen Docker, escaneo de vulnerabilidades, ni deploy automatizado.

- [x] Agregar un workflow que construya la imagen y la publique a un registry, taggeada por SHA. Nuevo `deploy.yml` (job `build-and-push`): build con el `Dockerfile` existente y push a **GHCR** (`ghcr.io/<owner>/<repo>`) con tags `:<sha>` (inmutable) y `:latest`, auth con `GITHUB_TOKEN` (sin secrets extra). **Decisión del humano: registry = GHCR**.
- [x] Agregar un step de escaneo de vulnerabilidades que falle ante CVEs críticas. Job `scan` con `aquasecurity/trivy-action` sobre la imagen publicada: `severity: CRITICAL`, `ignore-unfixed: true`, `exit-code: 1` (falla el pipeline ante CVE CRITICAL con fix).
- [x] Evaluar `OWASP Dependency-Check`. **Evaluado y descartado**: Trivy ya escanea las dependencias Java empaquetadas en `app.jar` (Mercado Pago SDK, Firebase Admin, iText, ...) además del SO; el OWASP plugin requiere descargar la NVD con API key y ralentiza mucho el build. Documentado en `docs/docker.md`.
  **Decisión del humano tomada**: el deploy al VPS **se automatiza desde GitHub Actions** (push a `main` → CD continuo), con **SSH + `docker compose pull`** (el VPS ya tiene `.env` y compose que referencian la imagen del registry). Secrets requeridos: `VPS_HOST`, `VPS_USER`, `VPS_SSH_KEY`, `VPS_PORT` (opcional), `VPS_PATH`.
- [x] Implementar el deploy automatizado. Job `deploy` de `deploy.yml`: SSH al VPS, sincroniza `docker-compose.yml` (scp), `docker login ghcr.io` (para paquete privado), `docker compose pull sabore-app` + `up -d` con `SABORE_IMAGE=ghcr.io/<owner>/<repo>:<sha>`, y espera a que el healthcheck marque `healthy` (si no, falla y deja logs). Se parametrizó `image: ${SABORE_IMAGE:-sabore-app:latest}` en `docker-compose.yml` (local sigue haciendo build; VPS usa la del registry). `ci.yml` pasó a correr solo en PRs (deploy.yml ya verifica en push a main). El environment `production` permite exigir reviewers.
- [x] Documentar el proceso de deploy y rollback en `docs/docker.md`. Nueva sección "CI/CD y deploy automatizado al VPS" (workflows, secrets, requisitos del VPS, rollback por re-deploy del SHA anterior desde Actions o manual en el VPS).

### ALTO-7 — Admin inicial con credenciales de ejemplo públicas y `debeCambiarContrasena` no forzado

**Problema:** El admin inicial se crea con `admin@sabore.com` / `sabore` (default en `AdminProperties.java` y documentado en Swagger vía `AuthController`). `debeCambiarContrasena` se setea en `true` al crear el admin pero ningún filtro/servicio bloquea el uso de la cuenta hasta que se cambie la contraseña.

- [ ] Confirmar (antes de cualquier deploy real) que el `.env` de producción sobreescribe `APP_ADMIN_EMAIL` y `APP_ADMIN_INITIAL_PASSWORD` con valores fuertes y únicos — esto es una verificación operativa, no de código, pero debe quedar confirmada antes de marcar este ítem.
- [ ] Implementar el bloqueo real: si `usuario.isDebeCambiarContrasena() == true`, el filtro de autenticación (o un interceptor) debe rechazar cualquier request que no sea el propio endpoint de cambio de contraseña, devolviendo un error específico (ej. 403 con un código de error identificable para que el front redirija a la pantalla de cambio de contraseña).
- [ ] Quitar o generalizar el ejemplo hardcodeado `admin@sabore.com`/`sabore` de la documentación Swagger en `AuthController` (usar un placeholder genérico, no una credencial real que pueda coincidir con la de producción si no se sobreescribió el default).
- [ ] Agregar test: usuario con `debeCambiarContrasena=true` intenta acceder a un endpoint cualquiera (no el de cambio de contraseña) y recibe el error esperado en vez de acceso normal.

### ALTO-8 — Sin rate limiting en login

**Problema:** No hay mecanismo de bloqueo por intentos fallidos ni captcha en `/login`, `/login-local`, `/login-admin`. Solo existe el flag manual `EstadoUsuario.BLOQUEADO`.

- [x] Evaluar dónde implementar el rate limiter. **Decisión del humano: en el proxy (Caddy)**, ya que ALTO-10 puso Caddy como reverse proxy delante de la API. Se evita meter estado/contadores en el código Java (bucket4j/Redis) y se corta el abuso antes de que toque la app. Implementado con el plugin `caddy-ratelimit` (imagen custom `caddy.Dockerfile` = `xcaddy` + plugin, porque `rate_limit` no viene en `caddy:2-alpine`).
- [x] Bloqueo temporal, no permanente ni por cuenta (para no crear un vector de DoS contra un usuario legítimo). El `rate_limit` de Caddy es una **ventana deslizante por IP** (`key {remote_host}`) sobre `/login`, `/login-local`, `/login-admin`: al superar `CADDY_LOGIN_RATE_EVENTS` (default 60, generoso a propósito porque es un servicio público con IPs compartidas por NAT/carriers) en `CADDY_LOGIN_RATE_WINDOW` (default 1m) responde **429** y se destraba solo al vaciarse la ventana. Ambos parámetros son env del `.env` del VPS. Tradeoff documentado: cuenta todas las requests a esos paths (no distingue login ok/fallido, porque el proxy no ve el resultado) — más coarse que un lockout por fallidos, pero suficiente para cortar automatización. Caveat Cloudflare: el subdominio debe estar en "DNS only" o la IP sería la de Cloudflare (documentado en `docs/docker.md`).
- [x] Verificar el bloqueo temporal tras superar el umbral. **VERIFICADO funcionalmente** con la imagen custom: config de prueba con `events 3` → `/login` devolvió `200,200,200,429,429` y un path no-login (`/categorias`) `200` (no limitado). El `Caddyfile` real pasa `caddy validate` (Valid configuration) con el plugin. (No hay test JUnit: la lógica vive en el proxy, no en la app Java; la verificación es a nivel Caddy.)

### ALTO-9 — Falta cobertura de tests en los módulos más críticos

**Problema:** `PagoService.java` (159 líneas, maneja dinero real) no tiene ningún test unitario propio — solo se mockea en tests de integración. Tampoco hay tests unitarios de `SecurityConfig`, `JwtAuthenticationFilter`, `RestAccessDeniedHandler`, `RestAuthenticationEntryPoint`, ni un test unitario dedicado al `PedidoController` cliente-facing.

- [ ] Crear `PagoServiceTest` unitario (mockeando el SDK de Mercado Pago) cubriendo: pago aprobado, pago rechazado, pago pendiente, `externalReference` que no coincide con el pedido, error/timeout de la API de MP.
- [ ] Crear `JwtAuthenticationFilterTest` unitario: sin header, header sin "Bearer ", token inválido, token expirado, token válido — confirmar que el `SecurityContextHolder` queda seteado o no según corresponda.
- [ ] Crear test unitario para el mecanismo de autorización implementado en CRIT-3 (una vez resuelto ese hallazgo).
- [ ] Crear `PedidoControllerTest` (MockMvc, con mocks de `PedidoService`) para el controller cliente-facing, complementando el `PedidoIntegrationTest` existente.
- [ ] Una vez agregados estos tests, correr `./coverage.sh` y confirmar la mejora de cobertura en `pedido/` y `config/security/` contra el baseline documentado en `COVERAGE.md`.
- [ ] Evaluar agregar un umbral mínimo (`jacoco:check`) en `pom.xml` que rompa el build si la cobertura de líneas/ramas cae por debajo de un mínimo acordado, para que este problema no se repita.
  > Pregunta para el humano: ¿qué umbral mínimo de cobertura querés exigir (ej. 70% líneas) antes de que el build falle?

### ALTO-10 — Sin reverse proxy (TLS/HTTPS) delante de la API

**Problema:** El contenedor `sabore-app` publica el puerto `8080` directo al host ([`docker-compose.yml`](docker-compose.yml)), sin terminación TLS ni reverse proxy. La API queda expuesta en HTTP plano: el front productivo (`https://sabore-web-mobile.vercel.app`) y las `back_urls` de Mercado Pago requieren HTTPS; los tokens JWT viajarían sin cifrar; y no hay un punto centralizado para headers de seguridad, compresión ni rate limiting (ver ALTO-8). Se decide agregar **Caddy** como reverse proxy (TLS automático vía Let's Encrypt, config mínima).

- [x] Agregar un servicio `caddy` a `docker-compose.yml` (imagen `caddy:2-alpine`) en la red `sabore-net`, publicando `80:80` y `443:443`, con volúmenes nombrados para `/data` (certificados ACME) y `/config` (persistencia entre reinicios), y un `Caddyfile` montado. Hecho bajo `profiles: [prod]` para que `docker compose up` en dev NO lo levante (no intenta sacar cert). Volúmenes `sabore-caddy-data`/`sabore-caddy-config`.
- [x] Crear el `Caddyfile` con: `reverse_proxy sabore-app:8080` para el dominio de producción (Caddy hace el upgrade de WebSocket automáticamente, así que el endpoint STOMP `/ws` funciona sin config extra), TLS automático y headers de seguridad. HSTS + `Referrer-Policy` los agrega Caddy; `X-Content-Type-Options` y `X-Frame-Options` los sigue seteando `SecurityConfig` (no se duplican). Dominio/email parametrizados por env (`{$CADDY_DOMAIN}`/`{$CADDY_ACME_EMAIL}`). Validado con `caddy validate` (Valid configuration) y formateado con `caddy fmt`.
- [x] Dejar de publicar `8080:8080` al host en `sabore-app`. Se bindeó a loopback `127.0.0.1:8080:8080`: no expuesto a internet (solo Caddy vía `sabore-net` lo alcanza) pero conserva el dev local (`localhost:8080`) y el healthcheck. El healthcheck del contenedor corre dentro del contenedor contra `localhost:8080`.
- [x] Ajustar la configuración productiva al nuevo esquema HTTPS: marcadores `[PROD]` de `APP_BASE_URL` y `APP_MERCADOPAGO_BACK_URL_BASE` actualizados a `https://api.saborefood.com` en `.env.example`; `APP_CORS_ALLOWED_ORIGINS` documentado (origen HTTPS del front). Documentado en `.env.example` y `docs/docker.md`.
- [x] Evaluar restringir `/actuator/**` (salvo `/actuator/health`) también a nivel Caddy. **Decisión: dejarlo solo en la app** (`RolAdministradorAuthorizationManager` de ALTO-4 ya lo gatea por rol); no se replica en Caddy para no duplicar la regla en dos lugares. Documentado.
- [x] (Enlaza con ALTO-8) Rate limiting en el proxy para `/login`, `/login-local`, `/login-admin`. **Hecho en ALTO-8**: bloque `rate_limit` en el `Caddyfile` (plugin `caddy-ratelimit`, imagen custom `caddy.Dockerfile`), verificado funcionalmente (429 al superar el umbral).
- [x] Documentar en `docs/docker.md` el rol de Caddy (TLS, renovación automática, DNS del dominio al VPS, puertos 80/443, Cloudflare "DNS only"). Nueva sección "Reverse proxy TLS (Caddy)" + requisito en "Requisitos del VPS" + sync del `Caddyfile` en `deploy.yml`.
  **Respuesta del humano**: dominio de la API = `api.saborefood.com` (Cloudflare, root `saborefood.com`); email ACME = `mauricioaguerrido@gmail.com`. **Caveat Cloudflare**: el subdominio debe estar en "DNS only" (nube gris), no proxied, o el challenge ACME de Caddy falla (documentado).
  **Operativo (humano):** apuntar el DNS A al VPS, abrir 80/443 en el firewall, poner `CADDY_*` + esquema HTTPS en el `.env` del VPS y levantar Caddy una vez con `docker compose --profile prod up -d caddy`.

### ALTO-11 — Credencial de Firebase (Admin SDK) no llega a la imagen de producción

**Problema:** [`FirebaseConfig.java`](src/main/java/com/sabore/socket/FirebaseConfig.java) inicializa el Firebase Admin SDK leyendo la credencial **del classpath**: `new ClassPathResource("firebase-service-account.json")` (esperada en `src/main/resources/firebase-service-account.json`). Ese archivo está —correctamente— gitignored ([`.gitignore:52`](.gitignore#L52)) por ser una clave privada de cuenta de servicio (`type: service_account` + `private_key`; acceso admin total al proyecto Firebase). La consecuencia: el CI (`deploy.yml` → job `build-and-push`) hace `actions/checkout` de un repo **sin** ese archivo, así que la imagen publicada en GHCR **se construye sin la credencial**. En el VPS, `FirebaseConfig` cae en el `catch (IOException)`, loguea el error y **deja Firebase sin inicializar** → las notificaciones push FCM ([`FcmService`](src/main/java/com/sabore/socket/FcmService.java)) no funcionan en producción. Como `FirebaseConfig` solo lee del classpath (dentro del JAR), dejar el archivo en el `.env`/VPS no alcanza. La app arranca igual (el error se traga), por lo que el fallo pasa desapercibido hasta que un push no llega.

Nota de seguridad: la credencial **nunca** va al frontend (ahí se usa la config web pública: `apiKey`, `authDomain`, `messagingSenderId`, `appId`). Este archivo es exclusivamente server-side, de este repo.

- [x] Elegir cómo entregar la credencial al contenedor **sin hornearla en la imagen del CI** y refactorizar `FirebaseConfig`. **Decisión tomada: Opción A** (volumen + ruta configurable). `FirebaseConfig` ahora recibe `FirebaseProperties` (`app.firebase.*`) y carga la credencial vía `FileSystemResource(app.firebase.credentials-path)` si la ruta está seteada, con **fallback al classpath** (`firebase-service-account.json`) para dev. `docker-compose.yml` monta `./secrets:/run/secrets:ro` (directorio, se autocrea en dev; en prod el VPS deja el JSON ahí) y en prod se setea `APP_FIREBASE_CREDENTIALS_PATH=/run/secrets/firebase-service-account.json`. `/secrets/` agregado a `.gitignore`.
  - Descartadas: **B** (base64 en secret de GitHub — mete un blob grande en la config y riesgo de loguearlo) y **C** (`GOOGLE_APPLICATION_CREDENTIALS` — ventaja solo en infra GCP; el deploy es un VPS OVH).
- [x] Que el arranque **falle rápido y explícito** si falta la credencial cuando las push están habilitadas. Implementado: con `app.firebase.enabled=true` y credencial ausente/ilegible, `FirebaseConfig.initialize()` lanza `IllegalStateException` (la app no arranca) en vez de tragar el error. El flag `app.firebase.enabled` (env `APP_FIREBASE_ENABLED`, default `true`) permite deshabilitar FCM sin romper el arranque en dev/test — `.env.example` trae `false`, `src/test/resources/application.properties` fija `false`.
- [ ] **Operativo (humano):** colocar el `firebase-service-account.json` (rotado) para probar push de verdad — en dev en `src/main/resources/` (con `APP_FIREBASE_ENABLED=true`) o en el VPS en `secrets/firebase-service-account.json`; verificar el log "Firebase inicializado correctamente." y que un push de prueba llega.
- [x] Documentar en `docs/docker.md` cómo se entrega la credencial en el VPS (ruta del archivo montado, `/run/secrets`, flags del `.env`, que **no** va a git ni al frontend, cómo rotarla). Hecho en "Requisitos del VPS".
- [x] Agregar un test del nuevo camino de carga: `FirebaseConfigTest` (deshabilitado no inicializa ni falla; habilitado con ruta inexistente o classpath vacío → `IllegalStateException`). Suite completa: 484 tests en verde.

---

## 🟡 Medio

### MEDIO-1 — Credenciales de datasource hardcodeadas en `application.properties`

**Problema:** [`application.properties:24-26`](src/main/resources/application.properties#L24-L26) tiene `spring.datasource.url/username/password` hardcodeados (`sabore_db`/`sabore_dev`) en vez del patrón `${VAR}` usado en el resto del archivo.

- [x] Reemplazado por `${SPRING_DATASOURCE_URL}` / `${SPRING_DATASOURCE_USERNAME}` / `${SPRING_DATASOURCE_PASSWORD}` en `application.properties` (mismo patrón que el resto del archivo; las variables ya existían en `.env.example`). Al quitar el fallback hardcodeado el placeholder pasa a ser obligatorio (la app falla rápido si falta el `.env`, en vez de conectar silenciosamente a `localhost`).
- [x] Confirmado. Tests: `./mvnw -B -ntp test` en verde (476; los tests usan H2 vía `src/test/resources/application.properties`, que shadowea al de main, así que no dependen de estas variables). Docker: `docker compose up --build` arrancó `sabore-app` **healthy** conectando a `sabore-db` (`/actuator/health` → UP), confirmando que `${SPRING_DATASOURCE_URL}` resuelve desde `.env`.

### MEDIO-2 — Sockets STOMP no revalidan bloqueo/expiración fuera de `CONNECT`

**Problema:** `SocketAuthInterceptor` autentica solo en `CONNECT` y cachea el resultado en `sesionMail`; `UsuarioBloqueadoFilter`/`LocalBloqueadoFilter` solo corren en el filtro HTTP, no en el canal de mensajería. Un usuario bloqueado con un socket ya abierto sigue recibiendo eventos.

- [x] En `SocketAuthInterceptor`, revalidar en cada `SUBSCRIBE`: (a) que el JWT siga siendo válido (se guarda el token por sesión en `sesionToken` y se re-chequea `jwtService.isValid` — antes ni siquiera se validaba en CONNECT, solo se extraía el username; ahora también se valida en CONNECT); (b) que la cuenta no esté bloqueada (`Usuario.BLOQUEADO` o `Local.BLOQUEADO`, resuelto vía `UsuarioRepository`, misma lógica que `UsuarioBloqueadoFilter`/`LocalBloqueadoFilter`).
- [x] Si el usuario fue bloqueado después de conectar, dejar de entregarle eventos aunque su suscripción siga abierta: se registró `SocketAuthInterceptor` también en el **canal outbound** (`configureClientOutboundChannel`) y se descartan los frames `MESSAGE` destinados a sesiones de cuentas bloqueadas. (Tradeoff: un lookup a BD por mensaje entregado; aceptable para el volumen de eventos de pedidos de esta app.)
- [x] Tests: `subscribe_cuentaBloqueadaTrasConectar_retornaNull`, `mensajeSaliente_cuentaBloqueada_seDescarta` y `mensajeSaliente_cuentaActiva_seEntrega` (más `connect_tokenInvalido_retornaNull`) en `SocketAuthInterceptorTest`. Suite completa: 481 tests en verde.
- Nota: al reescribir `preSend` se convirtió el logging de este archivo de `System.out/err`/`printStackTrace` a SLF4J → adelanta la parte de MEDIO-4 correspondiente a `SocketAuthInterceptor.java`.

### MEDIO-3 — `WebSocketConfig` con `setAllowedOriginPatterns("*")`

- [x] Restringido: `WebSocketConfig` inyecta `CorsProperties` y aplica `setAllowedOrigins(allowedOriginList())` + `setAllowedOriginPatterns(allowedOriginPatternList())` sobre el endpoint `/ws`, los mismos orígenes que usa el CORS HTTP en `SecurityConfig` (ya no `"*"`). Si ambas listas están vacías, Spring rechaza cross-origin (solo same-origin).
- [x] Verificado con test (`WebSocketConfigTest.registerStompEndpoints_registraWsConOrigenesDeCorsNoComodin`): confirma que se registran los orígenes/patrones de `CorsProperties` y no el comodín. La verificación funcional en prod queda cubierta porque el front productivo (`https://sabore-web-mobile.vercel.app`) ya está en `APP_CORS_ALLOWED_ORIGINS` y los patrones de dev en `APP_CORS_ALLOWED_ORIGIN_PATTERNS`.

### MEDIO-4 — Logging inconsistente (`System.out/err.println`, `printStackTrace`)

**Problema:** Uso directo de `System.out/err.println`/`printStackTrace` en `FirebaseConfig.java`, `SocketAuthInterceptor.java`, `FcmService.java`, `RoutingAPIsService.java` en vez de SLF4J — no correlacionable ni filtrable por nivel en producción.

- [x] Reemplazados todos los `System.out/err.println`/`printStackTrace` por `Logger` SLF4J en `FirebaseConfig` (info/error), `FcmService` (warn/debug/error), `RoutingAPIsService` (debug/warn) y `SocketAuthInterceptor` (ya hecho en MEDIO-2). Verificado: `grep -rn "System.out\|System.err\|printStackTrace" src/main/java` → sin resultados.
- [x] Quitados los emojis (🟢🔴⚠️) de los mensajes. Verificado con grep → sin resultados.
- [x] Excepciones preservadas: `FirebaseConfig` y `FcmService` pasan la excepción como último argumento (`log.error("...", e)`) en vez de solo `e.getMessage()`, conservando el stacktrace completo.

### MEDIO-5 — Excepciones de notificación tragadas en silencio sin logging

**Problema:** `rejectPedido` y `cancelarPedido` en `PedidoService.java` tragan silenciosamente cualquier excepción del envío de notificación (`catch (Exception e) {}` vacío), a diferencia de `acceptPedido` que sí loguea el error.

- [x] Agregado logging en los `catch` de `rejectPedido` (`log.error("No se pudo notificar al cliente el rechazo del pedido {}", pedido.getId(), e)`) y `cancelarPedido` (`log.error("No se pudo notificar al local la cancelación del pedido {}", ...)`), mismo patrón que `acceptPedido`.
- [x] El `catch` sigue sin re-lanzar: la operación de rechazo/cancelación (cambio de estado + reembolso al cupón + evento por socket) se completa aunque falle la notificación por mail.

### MEDIO-6 — Sin perfiles Spring ni tuning de HikariCP

- [ ] Evaluar introducir `application-prod.properties`/`application-dev.properties` con `spring.profiles.active` para separar defaults por entorno (en vez de depender 100% de `.env`).
  **Requiere decisión**: esto es un cambio de arquitectura de configuración; confirmar si vale la pena dado que el proyecto ya tiene un mecanismo funcional basado en `.env`.
  > Pregunta para el humano: ¿preferís mantener todo controlado por `.env` (como está hoy) o introducir perfiles Spring además? Puede ser redundante si `.env` ya cubre bien la separación dev/prod.
- [ ] Agregar configuración explícita de HikariCP (`spring.datasource.hikari.maximum-pool-size`, `connection-timeout`, `leak-detection-threshold`) acorde a la carga esperada en producción, en vez de depender de los defaults de Spring Boot.

### MEDIO-7 — Cobertura de tests sin umbral que rompa el build

**Problema:** JaCoCo mide (77.85% líneas / 55.65% ramas) pero es solo informativo — nada impide mergear código sin tests.

- [ ] (Duplica el último ítem de ALTO-9: no repetir el trabajo, solo cerrar ambos checklists juntos) Agregar `jacoco:check` con umbral mínimo en `pom.xml`, atado al `verify`/`test` de Maven para que el CI (`ci.yml`) falle si no se cumple.

### MEDIO-8 — Convención de archivos `.env` por entorno (prod/dev/test) incompleta

**Problema:** El `.env.example` era un catálogo plano con comentarios escasos y guía de prod dispersa; el `.env` local había driftado del catálogo (`SPRING_JPA_HIBERNATE_DDL_AUTO=update` en vez de `validate` — contradice CRIT-4 — y `...JDBC_TIME_ZONE=UTC` en vez de `America/Montevideo`); y `.gitignore` reservaba un `.env.prod` que nada usaba.

**Decisión tomada** (confirmada con el humano): mantener **una única plantilla versionada `.env.example`** (catálogo) de la que se genera el `.env` activo por entorno ajustando valores — sin tocar el mecanismo de carga (spring-dotenv + `env_file` de compose leen `.env` por nombre) ni el `deploy.yml` ya verificado. Se descartó tanto un `.env.prod.example` separado (duplica el catálogo, se desincroniza) como archivos activos explícitos `.env.dev`/`.env.prod` (requerirían `--env-file` en todos los `docker compose` y en el deploy). La diferencia por entorno se documenta con marcadores `[PROD]` en los comentarios de cada variable.

- [x] Reescribir `.env.example` con comentarios estructurados por sección (título + descripción; cada variable comentada una a una; valores de ejemplo de dev) y marcadores `[PROD]` inline indicando qué ajustar para producción (HTTPS, `validate`, secretos fuertes, CORS del front, SMTP real, `SPRINGDOC_*_ENABLED=false`).
- [x] Corregir el drift del `.env` local de dev: `SPRING_JPA_HIBERNATE_DDL_AUTO` `update`→`validate` y `...JDBC_TIME_ZONE` `UTC`→`America/Montevideo` (solo esas líneas; secretos locales intactos).
- [x] Limpiar `.gitignore`: `.env` y `.env.local` ignorados (secretos); `.env.example` y `.env.test` versionados. Se quitó el `.env.prod` vestigial. Comentario aclara la convención.
- [x] Documentar la convención (plantilla única, `.env` activo por entorno) en `docs/development.md` (sección "Variables de entorno") y `docs/docker.md` (tabla de archivos + requisitos del VPS).
- [ ] **Operativo (humano, antes del deploy):** en el VPS, regenerar/ajustar el `.env` de producción desde `.env.example` siguiendo los marcadores `[PROD]`, o como mínimo verificar que el `.env` actual del VPS tenga `validate`, HTTPS y CORS productivo. Rotar cualquier secreto real que haya vivido en el `.env` de dev.
- Nota: `.env.test` no cambia (Surefire lo carga por nombre; no se copia a `.env`) y ya cubre el catálogo con valores fake.

---

## Verificación final antes de dar por cerrado el plan

- [ ] `./mvnw -B -ntp test` en verde.
- [ ] `./coverage.sh` ejecutado y `COVERAGE.md` actualizado con el nuevo baseline.
- [ ] `docker compose up --build` levanta la app y la BD correctamente con los cambios de DDL/migraciones (CRIT-4) y límites de memoria (ALTO-5).
- [ ] Revisión manual (o con Postman, ver `.postman/`) de los flujos de login, creación de pedido y pago con Mercado Pago en un entorno de staging antes del deploy a producción real.
