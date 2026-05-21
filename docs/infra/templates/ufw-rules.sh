#!/usr/bin/env bash
# Reglas UFW sugeridas para MVP Sabore API.
# Revisar antes de ejecutar. Requiere sudo.
# Uso: sudo bash docs/infra/templates/ufw-rules.sh
#
# Abre: SSH (22), HTTP (80), HTTPS (443).
# No abre 5432 ni 8080.

set -euo pipefail

if [[ "${EUID:-}" -ne 0 ]]; then
	echo "Ejecutá con sudo." >&2
	exit 1
fi

ufw --force reset
ufw default deny incoming
ufw default allow outgoing
ufw allow OpenSSH
ufw allow 80/tcp
ufw allow 443/tcp
ufw --force enable
ufw status verbose

echo ""
echo "Comprobá desde fuera: nc -zv TU_IP 5432 y nc -zv TU_IP 8080 deben fallar."
