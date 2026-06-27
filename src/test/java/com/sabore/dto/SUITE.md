# Suite — DTO Promoción

Testea serialización y deserialización JSON de DTOs de promoción con `@JsonTest`.
La suite se concentra en fechas `dd/MM/yyyy` y en la semántica de `diaAplica`.

## Archivos

| Archivo | Función(es) | Casos clave |
|---|---|---|
| `NewPromocionDtoJsonTest.java` | `NewPromocionDTO` | Deserializa `fechaInicio`/`fechaFin` en formato `dd/MM/yyyy`; permite omitir `diaAplica` y dejarlo en `null`. |
| `UpdatePromocionDtoJsonTest.java` | `UpdatePromocionDTO` | Distingue `diaAplica` omitido, `diaAplica: null` para "todos los días" y día explícito como `MARTES`. |

## Notas técnicas

- Usa `JacksonTester` para probar la misma configuración Jackson de producción.
- `UpdatePromocionDTO` necesita distinguir campo omitido de campo enviado como `null`; esa diferencia es relevante para updates parciales.

## Convención de casos

Los nombres describen el matiz JSON que se protege:

```text
deserializeFechasEnFormatoDdMmYyyy
omitDiaAplica_noMarcaSpecified
diaAplicaNull_marcaSpecifiedParaTodosLosDias
```
