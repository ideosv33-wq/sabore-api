# Firewall Hostinger (plantilla)

Reglas en **hPanel → VPS → Firewall** para el VPS `__HST_VPS_NAME__`. Complementa UFW en el host: [`ufw-rules.sh`](ufw-rules.sh).

## Inbound

| Puerto | Protocolo | Fuentes | Notas |
|--------|-----------|---------|--------|
| 22 | TCP | `0.0.0.0/0` o IP fija admin | SSH; GitHub Actions necesita 22 si usás deploy por SSH (solo clave, sin password) |
| 80 | TCP | All | ACME (Let's Encrypt) vía Caddy |
| 443 | TCP | All | API HTTPS |

**No abrir:** 5432, 8080.

## Outbound

Permitir TCP/UDP saliente (imágenes Docker, `git`, DNS). Restringir solo si tu política lo exige.

## GitHub Actions y puerto 22

Los runners de GitHub tienen IPs dinámicas. Opciones: (1) puerto 22 abierto con autenticación solo por clave dedicada a CI; (2) restringir a [rangos de GitHub](https://api.github.com/meta) y actualizarlos cuando cambien.

## Comprobación

Desde fuera del VPS:

```bash
nc -zv __HST_VPS_IPV4__ 5432   # debe fallar
nc -zv __HST_VPS_IPV4__ 8080   # debe fallar
nc -zv __HST_VPS_IPV4__ 443    # debe conectar
```

## Placeholders

| Token | Ejemplo |
|-------|---------|
| `__HST_VPS_NAME__` | `sabore-api-prod` |
| `__HST_VPS_IPV4__` | `203.0.113.10` |
