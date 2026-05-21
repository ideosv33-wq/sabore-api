#!/usr/bin/env bash
# Smoke tests HTTPS post-deploy. Ejecutar desde laptop con acceso a Internet.
# Uso: bash docs/infra/templates/smoke-https.sh
#
# Reemplazar API_DOMAIN antes de ejecutar (o exportar API_DOMAIN=...).

set -euo pipefail

API_DOMAIN="${API_DOMAIN:-__HST_API_DOMAIN__}"
BASE="https://${API_DOMAIN}"

if [[ "${API_DOMAIN}" == "__HST_API_DOMAIN__" ]]; then
	echo "Definí API_DOMAIN (ej. export API_DOMAIN=api.ejemplo.com) antes de ejecutar." >&2
	exit 1
fi

echo "== Smoke HTTPS: ${BASE}"

echo -n "OPTIONS /login: "
curl -sI "${BASE}/login" -X OPTIONS | head -1

echo -n "POST /login (body vacío): "
curl -s -o /dev/null -w "%{http_code}\n" -X POST "${BASE}/login" \
	-H "Content-Type: application/json" -d '{}'

echo -n "GET /openapi.json: "
curl -sI "${BASE}/openapi.json" | head -1

echo -n "GET /swagger-ui.html: "
curl -sI "${BASE}/swagger-ui.html" | head -1

echo ""
echo "Códigos 4xx en /login son aceptables (API viva). /openapi.json y swagger deben ser 200 o 301→200."
echo "Si ves 502/504, revisá logs: docker compose ... logs sabore-app sabore-proxy"
