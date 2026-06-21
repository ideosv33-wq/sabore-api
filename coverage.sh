#!/usr/bin/env bash
# Cobertura de tests con JaCoCo + resumen estilo front (coverage-summary.json) y
# tabla en consola ordenada de menor a mayor cobertura (los huecos primero).
#
# Los tests usan H2 en memoria: NO requieren Docker ni PostgreSQL.
#
# Uso:
#   ./coverage.sh            corre tests con cobertura y muestra el resumen
#   ./coverage.sh --report   solo regenera el resumen desde el último jacoco.csv
#                            (no re-ejecuta los tests)
#
# Salida:
#   target/site/jacoco/index.html            reporte HTML navegable
#   target/site/jacoco/jacoco.csv            datos crudos (por clase)
#   target/site/jacoco/coverage-summary.json resumen estilo front (total + por clase)
set -euo pipefail

cd "$(dirname "$0")"

CSV="target/site/jacoco/jacoco.csv"
HTML="target/site/jacoco/index.html"
SUMMARY="target/site/jacoco/coverage-summary.json"

run_tests=true
[[ "${1:-}" == "--report" ]] && run_tests=false

if $run_tests; then
	echo "▶ Corriendo tests con cobertura (JaCoCo)…"
	./mvnw -B -ntp test
fi

if [[ ! -f "$CSV" ]]; then
	echo "✖ No se encontró $CSV. Corré primero: ./coverage.sh" >&2
	exit 1
fi

# ── coverage-summary.json (formato estilo front: total + por clase) ───────────
# Columnas JaCoCo CSV: 1 GROUP,2 PACKAGE,3 CLASS,4 INSTR_M,5 INSTR_C,6 BRANCH_M,
# 7 BRANCH_C,8 LINE_M,9 LINE_C,10 CXTY_M,11 CXTY_C,12 METHOD_M,13 METHOD_C
awk -F',' -v out="$SUMMARY" '
	function pct(c, m,   t) { t = c + m; return (t == 0) ? 100 : (c * 100.0 / t) }
	NR == 1 { next }
	{
		key = $2 "/" $3; gsub(/\./, "/", key);
		lc=$9; lm=$8; bc=$7; bm=$6; fc=$13; fm=$12; sc=$5; sm=$4;
		n++; K[n]=key;
		LC[n]=lc; LT[n]=lc+lm; SC[n]=sc; ST[n]=sc+sm; FC[n]=fc; FT[n]=fc+fm; BC[n]=bc; BT[n]=bc+bm;
		TLC+=lc; TLM+=lm; TSC+=sc; TSM+=sm; TFC+=fc; TFM+=fm; TBC+=bc; TBM+=bm;
	}
	function obj(lc, lt, sc, st, fc, ft, bc, bt) {
		return sprintf("{\"lines\":{\"covered\":%d,\"total\":%d,\"pct\":%.2f},\"statements\":{\"covered\":%d,\"total\":%d,\"pct\":%.2f},\"functions\":{\"covered\":%d,\"total\":%d,\"pct\":%.2f},\"branches\":{\"covered\":%d,\"total\":%d,\"pct\":%.2f}}",
			lc, lt, (lt? lc*100.0/lt:100), sc, st, (st? sc*100.0/st:100), fc, ft, (ft? fc*100.0/ft:100), bc, bt, (bt? bc*100.0/bt:100));
	}
	END {
		printf("{\n  \"total\": %s", obj(TLC,TLC+TLM,TSC,TSC+TSM,TFC,TFC+TFM,TBC,TBC+TBM)) > out;
		for (i = 1; i <= n; i++)
			printf("\n  ,\"%s\": %s", K[i], obj(LC[i],LT[i],SC[i],ST[i],FC[i],FT[i],BC[i],BT[i])) >> out;
		printf("\n}\n") >> out;
	}
' "$CSV"

# ── Tabla en consola: peor cobertura de líneas primero ────────────────────────
echo
echo "Cobertura por clase (líneas / ramas) — huecos primero:"
echo "  ────────────────────────────────────────────────────────────────────"
awk -F',' '
	function pct(c, m,   t) { t = c + m; return (t == 0) ? -1 : (c * 100.0 / t) }
	NR == 1 { next }
	{
		key = $2 "/" $3; gsub(/\./, "/", key);
		lp = pct($9, $8); bp = pct($7, $6);
		printf("%7.1f\t%7.1f\t%s\n", (lp < 0 ? 100 : lp), (bp < 0 ? 100 : bp), key);
	}
' "$CSV" | sort -n | awk -F'\t' '
	{
		flag = ($1 + 0 == 0) ? "✗" : (($1 + 0 < 50) ? "⚠" : "✓");
		printf("  %s  líneas %6.1f%%   ramas %6.1f%%   %s\n", flag, $1, $2, $3);
	}
'

# ── Total ─────────────────────────────────────────────────────────────────────
echo "  ────────────────────────────────────────────────────────────────────"
awk -F',' '
	NR == 1 { next }
	{ lc+=$9; lm+=$8; bc+=$7; bm+=$6 }
	END {
		lt = lc + lm; bt = bc + bm;
		printf("  TOTAL  líneas %.2f%% (%d/%d)   ramas %.2f%% (%d/%d)\n",
			(lt? lc*100.0/lt:100), lc, lt, (bt? bc*100.0/bt:100), bc, bt);
	}
' "$CSV"

echo
echo "✔ Reporte HTML:   $HTML"
echo "✔ Resumen JSON:   $SUMMARY"
echo "  Leyenda: ✗ sin cobertura · ⚠ <50% · ✓ ≥50%"
