# Cloud Firewall de DigitalOcean (plantilla)

Reglas sugeridas para el Droplet de Sabore API. Crear el firewall en el panel DO (**Networking → Firewalls**) y asignarlo al Droplet `__DO_DROPLET_NAME__`.

Complementa (no reemplaza) UFW en el host: [`ufw-rules.sh`](ufw-rules.sh).

## Inbound

| Tipo | Protocolo | Puerto | Fuentes | Notas |
|------|-----------|--------|---------|--------|
| SSH | TCP | 22 | `__DO_ADMIN_IP_CIDR__` | Restringir a IPs del SysAdmin; evitar `0.0.0.0/0` en prod |
| HTTP | TCP | 80 | All IPv4, All IPv6 | Necesario para ACME (Let's Encrypt vía Caddy) |
| HTTPS | TCP | 443 | All IPv4, All IPv6 | Tráfico API público |

**No abrir:** 5432 (PostgreSQL), 8080 (JVM directa).

## Outbound

| Tipo | Protocolo | Puerto | Destinos | Notas |
|------|-----------|--------|----------|--------|
| All TCP | TCP | All | All IPv4, All IPv6 | Pull de imágenes Docker, `git`, certificados |
| All UDP | UDP | All | All IPv4, All IPv6 | DNS, NTP |

Ajustá outbound si la política de seguridad del equipo exige lista blanca.

## Comprobación

Desde una máquina **fuera** del VPS:

```bash
nc -zv __DO_DROPLET_IPV4__ 5432   # debe fallar o timeout
nc -zv __DO_DROPLET_IPV4__ 8080   # debe fallar o timeout
nc -zv __DO_DROPLET_IPV4__ 443    # debe conectar
```

## Placeholders a completar

| Token | Ejemplo |
|-------|---------|
| `__DO_DROPLET_NAME__` | `sabore-api-prod` |
| `__DO_DROPLET_IPV4__` | `203.0.113.10` |
| `__DO_ADMIN_IP_CIDR__` | `198.51.100.0/24` o IP fija `/32` |
