# Suite — Templates

Plantillas `@Disabled` para copiar cuando se agrega cobertura nueva. No se ejecutan
en la suite; funcionan como punto de partida consistente.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `ServiceTestTemplate.java` | Unitario Mockito | Estructura arrange/act/assert, mocks e ejemplo de excepción de dominio. |
| `IntegrationTestTemplate.java` | Integración HTTP | `@SpringBootTest`, `MockMvc`, JWT real y casos base con/sin token. |
| `JsonTestTemplate.java` | Serialización DTO | `@JsonTest`, `JacksonTester`, deserialize/serialize con formato esperado. |

## Notas técnicas

- Mantener las plantillas deshabilitadas para que no entren en Maven Surefire.
- Al copiar una plantilla, moverla al package espejo de `src/main` y renombrar clase/métodos.
- Las plantillas son guía de estructura, no reemplazan casos concretos del dominio.

## Convención de uso

1. Copiar la plantilla al package de feature.
2. Renombrar clase y archivo.
3. Reemplazar TODOs por dependencias reales.
4. Agregar datos con builders de `support/` cuando aplique.
