# Cobertura de tests

Medimos cobertura con **JaCoCo** (instrumenta el bytecode al correr los tests) y un
script que resume el resultado en consola y en un JSON al estilo del front.

> Los tests usan **H2 en memoria**: correr cobertura **no requiere Docker ni PostgreSQL**.

## Cómo correr

```bash
./coverage.sh            # corre los tests con cobertura y muestra el resumen
./coverage.sh --report   # solo regenera el resumen desde el último jacoco.csv (no re-corre tests)
```

Equivale a `./mvnw -B -ntp test` (el plugin de JaCoCo está bindeado a la fase `test`)
más el parseo del CSV. Si preferís Maven directo: `./mvnw test` ya genera el reporte HTML.

## Qué produce

Todo bajo `target/` (gitignoreado — son artefactos generados, no se versionan):

| Archivo | Qué es |
|---------|--------|
| `target/site/jacoco/index.html` | Reporte HTML navegable (línea por línea, coloreado). |
| `target/site/jacoco/jacoco.csv` | Datos crudos por clase (lo que parsea el script). |
| `target/site/jacoco/coverage-summary.json` | Resumen estilo front: `total` + una entrada por clase con `lines/statements/functions/branches` (`covered`, `total`, `pct`). |

## Cómo leer la tabla de consola

Se ordena de **menor a mayor cobertura de líneas** (los huecos primero), para ver
de un vistazo qué clase conviene testear próxima:

```
  ✗  líneas    0.0%   ramas  100.0%   com/sabore/exception/LocalNotFoundException
  ⚠  líneas    6.8%   ramas    0.0%   com/sabore/promocion/PromocionService
  ✓  líneas  100.0%   ramas  100.0%   com/sabore/validation/PasswordSeguraValidator
  ──────────────────────────────────────────────────────────────────
  TOTAL  líneas 61.94% (2109/3405)   ramas 42.32% (358/846)
```

| Flag | Significado |
|------|-------------|
| `✗` | Sin cobertura de líneas (0%). |
| `⚠` | Cobertura parcial (<50%). |
| `✓` | Cobertura ≥50%. |

**Nota sobre ramas (`branches`):** una clase sin lógica (DTOs, records, excepciones)
suele dar `ramas 100%` porque no tiene ramas que cubrir — no significa que esté testeada.
Mirá la columna de **líneas** para saber si la clase se ejecutó en algún test.

## El flujo: del reporte a los tests

La tabla y el HTML se organizan **por package**, igual que `src/main`. Por eso los
tests nuevos **espejan el path de `main`** (ver [`src/test/.../TEST_TREE.md`](src/test/java/com/sabore/TEST_TREE.md)):
ves el hueco en `com.sabore.pedido` → escribís el test en `com.sabore.pedido`.

## Baseline y umbral

- **Al incorporar la herramienta:** líneas **61.94%**, ramas **42.32%** (193 clases).
- **Actual (01/07/2026):** líneas **77.85%** (3575/4592), ramas **55.65%** (611/1098),
  métodos **77.14%** (993/1286) — 238 clases, 540 tests.
- **Actual (13/07/2026):** líneas **82.31%** (4149/5041), ramas **61.80%** (812/1314),
  métodos **80.51%** (1107/1375), instrucciones **80.33%** (17342/21589) — 257 clases,
  660 tests detectados (659 ejecutados y 1 omitido por dependencia del classpath de Firebase).

El build aplica `jacoco:check` en `prepare-package`, con mínimos globales de **80% de líneas**
y **60% de ramas**. La fase permite ejecutar tests focalizados con `-Dtest=...` sin medirlos
contra el bundle completo, mientras `./mvnw package` (CI) sí bloquea regresiones globales.

El salto del 13/07 se concentra en suites unitarias sin red para `FavoritoService`,
`PagoService` y `RoutingAPIsService`. Los clientes construidos internamente por Mercado Pago
y `HttpClient` se interceptan sólo en tests; no se modificó código de producción.

## Versión de JaCoCo

La versión la gestiona el parent de Spring Boot (hoy **0.8.15**, compatible con Java 25).
Si una futura versión de Java rompe la instrumentación (`Unsupported class file major
version`), fijá una versión más nueva de `jacoco-maven-plugin` en el `pom.xml`.
