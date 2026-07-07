# Pending reviews — revisiones pendientes antes de producción

Lista de tareas surgidas de una **revisión de código completa** (5 de julio de 2026), hecha antes de
sacar la primera versión a producción. La **mayoría ya está resuelta**; acá queda, en lenguaje simple,
**lo que falta** para cerrarla del todo.

> Cómo leerlo: cada tarea empieza sin marcar. Marcala `[x]` cuando esté hecha **y probada**, no solo
> escrita. Las tareas marcadas **"Decisión del equipo"** necesitan que una persona decida algo antes de
> avanzar; anotá la respuesta en la misma línea.

---

## Ya resuelto (resumen)

La revisión encontró y **corrigió** los puntos más importantes para poder salir a producción:

- **Seguridad de acceso:** se cerraron endpoints que quedaban sin control real de permisos, se frenó un
  agujero por el que cualquiera podía tocar datos de otro usuario, y los roles ahora se **exigen de
  verdad** (antes solo aparecían en la documentación).
- **Base de datos:** el esquema pasó a manejarse con **migraciones versionadas** (Flyway), con historial
  y sin cambios automáticos riesgosos al arrancar.
- **Pagos:** se corrigió un error que podía revivir o duplicar un pedido si el cliente recargaba la
  página de pago de Mercado Pago.
- **Infraestructura:** monitoreo de salud de la app (`/actuator/health`), límites de memoria,
  **HTTPS** con un proxy (Caddy), **freno a intentos de login** abusivos, credencial de Firebase
  entregada de forma segura, y **despliegue automático** al servidor con escaneo de seguridad.

Detalle técnico de cada corrección: historial de commits y guías en [`docker.md`](docker.md) y
[`deploy.md`](deploy.md).

---

## Pendiente

### Prioridad alta

- [ ] **Confirmación de pago sin depender del navegador (webhook de Mercado Pago).** Hoy, si el cliente
  cierra el navegador justo después de pagar, el pedido puede quedar sin confirmar. Falta que Mercado
  Pago le avise al sistema por su cuenta.
  **Decisión del equipo:** ¿ya hay una URL de notificación configurada en el panel de Mercado Pago o hay
  que darla de alta?

- [ ] **Evitar que dos operaciones simultáneas se pisen el saldo/cupón de un cliente.** En un caso raro
  (dos cancelaciones al mismo tiempo) se podría perder una actualización de saldo. Falta un control de
  concurrencia.

- [ ] **Acelerar los listados de pedidos.** El historial paginado hace más consultas a la base de las
  necesarias; con mucho tráfico puede volverse lento. Falta optimizar esas consultas.

- [ ] **Forzar el cambio de la contraseña inicial del administrador.** La cuenta admin se crea con una
  contraseña provisoria, pero hoy nada obliga a cambiarla antes de usar el sistema. Falta bloquear la
  cuenta hasta que se cambie, y quitar el usuario/clave de ejemplo de la documentación.

- [ ] **Más pruebas automáticas en las partes críticas** (cobros con Mercado Pago y seguridad de acceso),
  que hoy tienen menos cobertura que el resto.

### Prioridad media

- [ ] **Afinar la configuración de la base de datos** (tamaño del pool de conexiones) para la carga real
  esperada en producción.
- [ ] **Poner un mínimo de cobertura de pruebas** que corte automáticamente si baja demasiado, para que no
  vuelva a pasar desapercibido.

### Tareas operativas (de una persona, no de código)

- [ ] **Verificar el servidor de producción (VPS):** que use `validate` en la base, HTTPS y la lista de
  orígenes correcta del front. Rotar cualquier clave que haya vivido en un `.env` de desarrollo.
- [ ] **Cargar la credencial de Firebase** (rotada) en el servidor y comprobar que una notificación push
  de prueba llega bien.

---

## Antes de dar por cerrada la revisión

- [ ] Todas las pruebas automáticas en verde (`./mvnw -B -ntp test`).
- [ ] La app y la base levantan bien con `docker compose up --build`.
- [ ] Prueba manual de los flujos clave —login, crear pedido y pagar con Mercado Pago— en un entorno de
  ensayo antes de tocar producción real.
