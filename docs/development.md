# Desarrollo local (sin Docker)

## Requisitos

- **Java 25** y **Maven** (o el Maven Wrapper incluido: `./mvnw`).
- **PostgreSQL** accesible en la URL JDBC configurada en [`src/main/resources/application.properties`](../src/main/resources/application.properties) (por defecto `localhost:5432/sabore`, usuario `sabore_db`, contraseña `sabore_dev`; alinea con tu instancia local).

## Secreto JWT

La aplicación exige un secreto de firma JWT no vacío. Defínelo antes de arrancar, por ejemplo:

```bash
export JWT_SECRET=dev-only-change-me-use-a-long-random-string
```

También puedes cargar valores desde un `.env` si tu herramienta lo permite.

## Comandos

Ejecutar tests:

```bash
./mvnw test
```

Ejecutar la aplicación:

```bash
JWT_SECRET=dev-only-change-me-use-a-long-random-string ./mvnw spring-boot:run
```

## Tests y base de datos

Los tests de integración usan **H2** en memoria. Ver [`src/test/resources/application.properties`](../src/test/resources/application.properties).

Para API, OpenAPI y detalles del JWT con la app en marcha, ver [API y OpenAPI](api.md).
