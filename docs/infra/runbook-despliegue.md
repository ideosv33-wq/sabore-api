# Runbook de despliegue MVP

Pasos técnicos en el **VPS Hostinger** (Ubuntu 24.04). Provision y DNS: [hostinger-vps.md](hostinger-vps.md).

## 1. Servidor

- Plan KVM: [requisitos-servidor.md](requisitos-servidor.md) (KVM 2 recomendado).
- Firewall: [templates/hostinger-firewall.md](templates/hostinger-firewall.md) + UFW.

## 2. Instalar Docker

```bash
# Ejemplo Ubuntu (documentación oficial de Docker)
sudo apt-get update
sudo apt-get install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "${VERSION_CODENAME:-$VERSION_ID}") stable" | sudo tee /etc/apt/sources.list.d/docker.list > /dev/null
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin
sudo usermod -aG docker "$USER"
# Cerrar sesión SSH y volver a entrar para aplicar el grupo docker
```

## 3. DNS

Registro **A** (o **AAAA**) de `api.tudominio.com` → IP pública del VPS.

Comprobación:

```bash
dig +short api.tudominio.com
```

## 4. Clonar el repositorio

```bash
sudo mkdir -p /opt/sabore
sudo chown "$USER:$USER" /opt/sabore
cd /opt/sabore
git clone https://github.com/mauricio-uy/sabore-api.git
cd sabore-api
git checkout main   # o un tag de release
```

## 5. Configurar entorno

```bash
cp docs/infra/templates/.env.prod.example .env.prod
chmod 600 .env.prod
nano .env.prod   # o vim: rellenar secretos y API_DOMAIN
```

Obligatorio: `JWT_SECRET`, contraseñas Postgres, `SPRING_PROFILES_ACTIVE=prod`, `APP_CORS_ALLOWED_ORIGINS`, `API_DOMAIN`.

Ver [variables-entorno.md](variables-entorno.md) y [esquema-bd.md](esquema-bd.md) si la BD está vacía.

## 6. Firewall (UFW)

Revisá y ejecutá con cuidado [`templates/ufw-rules.sh`](templates/ufw-rules.sh):

```bash
sudo bash docs/infra/templates/ufw-rules.sh
```

## 7. Levantar la pila

```bash
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod up -d --build
```

Primera ejecución: el build de `sabore-app` puede tardar varios minutos (Maven dentro de Docker).

## 8. Verificar contenedores

```bash
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod ps
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod logs sabore-proxy
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod logs sabore-app
```

Estado esperado: `sabore-db` healthy, `sabore-app` running, `sabore-proxy` running.

## 9. Smoke tests (HTTPS)

Sustituí `https://api.tudominio.com` por tu `API_DOMAIN`.

```bash
# Caddy y certificado
curl -sI "https://api.tudominio.com/login" -X OPTIONS

# Login (payload inválido → 4xx es suficiente para comprobar que la API responde)
curl -s -o /dev/null -w "%{http_code}" -X POST "https://api.tudominio.com/login" \
  -H "Content-Type: application/json" -d '{}'

# Registro cliente (validación → 4xx sin body completo)
curl -s -o /dev/null -w "%{http_code}" -X POST "https://api.tudominio.com/registrar-cliente" \
  -H "Content-Type: application/json" -d '{}'
```

Códigos `400`, `401`, `422` o similares indican que la petición llegó a Spring; `502`/`504` suelen indicar proxy o app caída.

```bash
# Contrato OpenAPI y Swagger UI (perfil prod los deja habilitados)
curl -sI "https://api.tudominio.com/openapi.json" | head -1
curl -sI "https://api.tudominio.com/swagger-ui.html" | head -1
```

Respuesta esperada: `HTTP/2 200` (o `301` seguido de 200).

## 10. Comprobar que la BD no es pública

Desde **otra máquina** (no el VPS):

```bash
nc -zv IP_PUBLICA_VPS 5432
nc -zv IP_PUBLICA_VPS 8080
```

Ambos deben fallar o quedar filtrados.

## 11. Post-despliegue

- Rotar contraseña del administrador inicial si usaste `APP_ADMIN_*`.
- Configurar backups: [operaciones.md](operaciones.md).
- Anotar commit desplegado: `git rev-parse HEAD`.

## Actualizar a una nueva versión

```bash
cd /opt/sabore/sabore-api
git fetch origin
git checkout main && git pull
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod up -d --build
```

Sin `down -v`. Ver [operaciones.md](operaciones.md) si hay cambios de esquema.

## Rollback rápido

```bash
git checkout <commit-anterior>
docker compose -f docker-compose.yml -f docs/infra/templates/docker-compose.prod.yml --env-file .env.prod up -d --build
```
