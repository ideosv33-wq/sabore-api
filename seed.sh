#!/usr/bin/env bash
# Carga datos de prueba usando endpoints REST de Sabore API.
#
# PostgreSQL solo vía docker exec (contenedor sabore-db):
#   - leer códigos de verificación (codigo_verificacion)
#
# Bloqueo de cuentas vía API (JWT admin):
#   GET /administradores/clientes|locales?email=… → id
#   PUT /administradores/usuarios/{id}/bloquear
#
# Prerrequisitos: bash, curl, docker, contenedor sabore-db corriendo,
# API levantada, APP_TOMTOM_API_KEY válida en .env.
#
# Uso:
#   ./seed.sh --env .env
#   ./seed.sh --email mauricio@gmail.com --env .env

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SEED_IMAGES_DIR="${SCRIPT_DIR}/docs/seed"

PASSWORD="Secret1!"
DB_CONTAINER="sabore-db"

# Menú seed por local aprobado: nombre|descripcion|precio|categoriaId|disponible
# Categorías al arranque (ids 1–6): Carnes, Pastas, Pizzas, Hamburguesas, Ensaladas, Postres
# Cada local tiene 30 nombres distintos (120 platos únicos en total).

SEED_PLATOS_MENU_A=(
  "Chivito al plato|Jamón, queso, huevo frito, lechuga, tomate y papas fritas|480|1|true"
  "Entraña a la parrilla|Corte premium con chimichurri casero y guarnición|520|1|true"
  "Milanesa napolitana|Con salsa de tomate, jamón y mozzarella gratinada|390|1|true"
  "Costillar de cerdo ahumado|Costillas lentas 8 h con salsa BBQ ahumada|460|1|false"
  "Suprema rellena|Rellena de jamón y queso con puré de papas|410|1|false"
  "Ravioles de ricota|Con salsa fileto y albahaca fresca|340|2|true"
  "Ñoquis del 29|Con salsa bolognesa de la casa|320|2|true"
  "Canelones de espinaca|Gratinados con bechamel y queso parmesano|350|2|true"
  "Tagliatelle al pesto|Albahaca, piñones, ajo y aceite de oliva|330|2|false"
  "Lasagna bolognesa|Capas de pasta, ragú y bechamel al horno|370|2|false"
  "Margherita clásica|Salsa de tomate, mozzarella y albahaca|290|3|true"
  "Fugazzeta rellena|Cebolla caramelizada y queso provolone|310|3|true"
  "Cuatro quesos|Provolone, roquefort, parmesano y mozzarella|330|3|true"
  "Napolitana especial|Jamón, morrones y aceitunas verdes|300|3|false"
  "Muzzarella con aceitunas|Clásica muzza con orégano y aceitunas negras|270|3|false"
  "Clásica Sabore|Carne 150 g, lechuga, tomate, cebolla morada y papas|280|4|true"
  "Doble cheddar|Doble carne con cheddar fundido y bacon crocante|340|4|true"
  "Bacon y cebolla caramelizada|Cebolla en miel, bacon ahumado y queso|320|4|true"
  "Veggie con hummus|Medallón de garbanzos, hummus, rúcula y tomate|260|4|false"
  "BBQ ahumada|Carne con salsa BBQ, aros de cebolla y cheddar|310|4|false"
  "César con pollo|Lechuga romana, crutones, parmesano y aderezo casero|250|5|true"
  "Caprese fresca|Tomate, mozzarella de búfala, albahaca y aceite de oliva|230|5|true"
  "Quinoa y aguacate|Quinoa tibia, palta, cherry y vinagreta de limón|240|5|true"
  "Mixta de estación|Verdes de hoja, zanahoria, remolacha y semillas|220|5|false"
  "Atún mediterránea|Atún, huevo, aceitunas, tomate y cebolla morada|260|5|false"
  "Chocotorta casera|Galletas de chocolate, dulce de leche y crema|180|6|true"
  "Flan con dulce de leche|Flan casero con dulce de leche y crema|160|6|true"
  "Brownie con helado|Brownie tibio con helado de vainilla|190|6|true"
  "Panqueques de manzana|Con manzanas caramelizadas y crema|170|6|false"
  "Tiramisú clásico|Bizcocho, mascarpone, café y cacao amargo|200|6|false"
)

SEED_PLATOS_MENU_B=(
  "Picanha con chimichurri|Corte brasileño a la parrilla con yuca frita|510|1|true"
  "Bife de chorizo|400 g con papas rústicas y ensalada criolla|490|1|true"
  "Pollo al disco|Pollo desmenuzado con verduras al disco|380|1|true"
  "Asado de tira|Corte parrillero lento con sal gruesa|470|1|false"
  "Matambre a la pizza|Matambre relleno gratinado con mozarella|430|1|false"
  "Sorrentinos de jamón|Rellenos de jamón y queso con crema de puerro|360|2|true"
  "Capeletis en salsa rosé|De cordero con salsa tomate y crema|340|2|true"
  "Spaghetti carbonara|Guanciale, huevo, pecorino y pimienta negra|350|2|true"
  "Fetuccini Alfredo|Crema, parmesano y mantequilla|330|2|false"
  "Raviolones de cordero|Grandes ravioles con menta y ricota|390|2|false"
  "Romana con anchoas|Tomate, mozzarella, anchoas y aceitunas|300|3|true"
  "Calabresa con morrones|Salame calabresa, morrones asados y orégano|310|3|true"
  "Prosciutto e rúcula|Jamón crudo, rúcula y parmesano en láminas|340|3|true"
  "Champiñones gratinada|Champiñones salteados, ajo y queso fundido|290|3|false"
  "Palmitos con salsa golf|Palmitos, jamón cocido y salsa golf|280|3|false"
  "Uruguaya con frita|Carne, jamón, queso, huevo y papas fritas|320|4|true"
  "Triple bacon|Triple carne, triple bacon y cheddar|360|4|true"
  "Pollo crispy|Suprema empanizada, coleslaw y mayo de ajo|300|4|true"
  "Portobello grillada|Hongo portobello, pesto y queso de cabra|270|4|false"
  "Cordero patagónico|Carne de cordero, menta y cebolla morada|350|4|false"
  "Griega con feta|Tomate, pepino, aceitunas, cebolla y queso feta|240|5|true"
  "Tibet con salmón|Salmón ahumado, arroz integral y sésamo|270|5|true"
  "Waldorf clásica|Manzana, apio, nueces y mayonesa suave|230|5|true"
  "Verde detox|Espinaca, kale, pepino y vinagreta cítrica|210|5|false"
  "Poke bowl de atún|Atún marinado, arroz, edamame y palta|290|5|false"
  "Alfajor de maicena|Dulce de leche artesanal y coco rallado|170|6|true"
  "Torta Rogel|Capas de hojaldre, dulce de leche y merengue|190|6|true"
  "Helado de dulce de leche|Dos bochas con salsa de frutos rojos|160|6|true"
  "Budín de pan|Con salsa inglesa y crema chantilly|150|6|false"
  "Copa suiza|Helado, crema, frutas y salsa de chocolate|180|6|false"
)

SEED_PLATOS_MENU_C=(
  "Osobuco braseado|Con puré de zapallo y reducción de vino tinto|450|1|true"
  "Bondiola glaseada|Bondiola de cerdo con miel y mostaza|420|1|true"
  "Vacío a las brasas|Vacío uruguayo con chimichurri picante|500|1|true"
  "Pollo al horno con limón|Pollo entero con hierbas y papas|400|1|false"
  "Carre de cerdo|Carre glaseado con salsa de naranja|440|1|false"
  "Gnocchi gorgonzola|Ñoquis de papa con crema de gorgonzola|340|2|true"
  "Pappardelle al ragú|Cinta ancha con ragú de ternera|370|2|true"
  "Lasaña de berenjena|Berenjena, ricota, tomate y albahaca|330|2|true"
  "Tallarines saltados|Con verduras, salsa de soja y jengibre|310|2|false"
  "Agnolottis de calabaza|Rellenos de calabaza asada y amaretto|360|2|false"
  "Muzza con orégano|Clásica muzzarella con salsa de tomate|260|3|true"
  "Pizza blanca|Base con ricotta, ajo confitado y rúcula|290|3|true"
  "Barbacoa con carne|Carne desmechada, cebolla y salsa BBQ|320|3|true"
  "Veggie mediterránea|Berenjena, zucchini, tomate y aceitunas|280|3|false"
  "Fainá al molde|Base de garbanzo crujiente para compartir|240|3|false"
  "Manhattan cebolla crujiente|Carne, cebolla empanizada y salsa especial|310|4|true"
  "BBQ Texana|Carne ahumada, aros de cebolla y jalapeños|330|4|true"
  "Mediterránea tzatziki|Pollo, tzatziki, tomate seco y rúcula|300|4|true"
  "Queso azul y pera|Carne, queso azul, pera caramelizada|340|4|false"
  "Smash simple|Carne prensada, cheddar y pepinillos|290|4|false"
  "César de camarones|Lechuga romana, camarones grillados y crutones|280|5|true"
  "Endivia con pera|Endivia, pera, nueces y queso azul|250|5|true"
  "Rúcula parmesano|Rúcula, parmesano, tomates cherry y limón|220|5|true"
  "Mix de granos|Quinoa, lentejas, garbanzos y vinagreta|230|5|false"
  "Coleslaw cremosa|Repollo, zanahoria y aderezo casero|200|5|false"
  "Lemon pie|Tarta de limón con merengue italiano|180|6|true"
  "Cheesecake frutos rojos|Base de galleta y coulis de berries|200|6|true"
  "Profiteroles|Con crema pastelera y chocolate|190|6|true"
  "Mousse de chocolate|Amargo 70 % con crocante de almendras|170|6|false"
  "Arroz con leche|Con canela, ralladura de limón y dulce de leche|160|6|false"
)

SEED_PLATOS_MENU_D=(
  "Pamplona de pollo|Rollo de pollo relleno con jamón y queso|410|1|true"
  "T bone parrillera|Corte T-bone con sal parrillera y papas|540|1|true"
  "Lomo envuelto en panceta|Lomo de cerdo con hierbas y reducción|480|1|true"
  "Chori parrillero|Chorizo artesanal con pan criollo|350|1|false"
  "Pechuga a la plancha|Con verduras grilladas y limón|370|1|false"
  "Malfatti de espinaca|Bolitas de ricota y espinaca con manteca|330|2|true"
  "Capeletis de carne|Rellenos de carne con caldo de verduras|340|2|true"
  "Tallarines verdes|Con pesto, crema y parmesano|320|2|true"
  "Rigatoni amatriciana|Tomate, guanciale y pecorino romano|350|2|false"
  "Canelones de pollo|Gratinados con bechamel y jamón|360|2|false"
  "Pizza Detroiter|Base crujiente, pepperoni y queso hasta el borde|310|3|true"
  "Pepperoni doble|Doble pepperoni y extra mozzarella|300|3|true"
  "Bianca con ricotta|Ricotta, ajo, espinaca y aceite de trufa|320|3|true"
  "Capresse al horno|Tomate, mozzarella fresca y albahaca|290|3|false"
  "Jamón crudo y rúcula|Jamón serrano, rúcula y parmesano|340|3|false"
  "Onion smash|Carne prensada, cebolla a la plancha y cheddar|300|4|true"
  "Triple queso provolone|Triple carne con provolone fundido|350|4|true"
  "Pollo buffalo|Pollo picante, blue cheese y apio|310|4|true"
  "Vegetariana de lentejas|Medallón de lentejas, rúcula y tomate|270|4|false"
  "Americana XL|Carne XL, lechuga, tomate, cebolla y salsas|330|4|false"
  "Niçoise clásica|Atún, huevo, papa, aceitunas y alcaparras|270|5|true"
  "Burrata y tomate|Burrata fresca, tomate heirloom y pesto|260|5|true"
  "Espinaca con berries|Espinaca baby, frutos rojos y nueces|240|5|true"
  "Choclo y palta|Choclo, palta, tomate cherry y cilantro|230|5|false"
  "Salmón ahumado|Mix verde, salmón, alcaparras y huevo|290|5|false"
  "Selva negra|Torta de chocolate, crema y cerezas|200|6|true"
  "Budín inglés|Con crema inglesa y pasas de uva|170|6|true"
  "Helado trilogía|Chocolate, vainilla y dulce de leche|160|6|true"
  "Postre Vigilante|Queso y dulce de batata o membrillo|140|6|false"
  "Rogel de coco|Capas finas con dulce de leche y coco|190|6|false"
)

EMAIL_BASE=""
USE_PLUS_EMAIL=""
SEED_EMAIL_DOMAIN="sabore.com"
ENV_FILE=""
BASE_URL=""
ADMIN_EMAIL=""
ADMIN_INITIAL_PASSWORD=""
DB_USER=""
DB_NAME=""

TMPDIR_SEED=""
RESULT_FILE=""
HTTP_LAST_BODY=""
LOGIN_LAST_TOKEN=""
SEED_PLATOS_COUNT=0
SEED_PEDIDOS_COUNT=0
QUICK_MODE=""

# ── UI / Progreso ─────────────────────────────────────────────────────

_SPINNER_PID=""
_PASO_ACTUAL=0
_PASO_TOTAL=0

_do_spin() {
  local label="$1" paso="$2" total="$3"
  local i=0
  local -a frames=('⠋' '⠙' '⠹' '⠸' '⠼' '⠴' '⠦' '⠧' '⠇' '⠏')
  while true; do
    printf '\r  \033[36m%s\033[0m  \033[90m[%d/%d]\033[0m  %s\033[K' \
      "${frames[$(( i % 10 ))]}" "$paso" "$total" "$label"
    sleep 0.08
    i=$(( i + 1 ))
  done
}

spinner_start() {
  _do_spin "$1" "$(( _PASO_ACTUAL + 1 ))" "$_PASO_TOTAL" &
  _SPINNER_PID=$!
}

spinner_stop() {
  [[ -n "$_SPINNER_PID" ]] || return 0
  kill "$_SPINNER_PID" 2>/dev/null || true
  wait "$_SPINNER_PID" 2>/dev/null || true
  _SPINNER_PID=""
  printf '\r\033[K'
}

paso_ok() {
  spinner_stop
  _PASO_ACTUAL=$(( _PASO_ACTUAL + 1 ))
  local label="$1" detalle="${2:-}"
  if [[ -n "$detalle" ]]; then
    printf '  \033[32m✓\033[0m  %-46s \033[90m%s\033[0m\n' "$label" "$detalle"
  else
    printf '  \033[32m✓\033[0m  %s\n' "$label"
  fi
}

ui_seccion() {
  printf '\n  \033[1m%s\033[0m\n' "$1"
}

# ──────────────────────────────────────────────────────────────────────

die() {
  spinner_stop
  printf '\n  \033[31m✗\033[0m  %s\n\n' "$*" >&2
  exit 1
}

usage() {
  cat <<'EOF'
Uso: seed.sh --env RUTA_ENV [opciones]

Opciones obligatorias:
  --env RUTA             Ruta al .env del repo (credenciales BD y admin)

Opciones:
  --quick                Seed mínimo: solo c-habilitado y l-aprobado-hab-disp
                         con sus pedidos. Ideal para desarrollo rápido.
  --email EMAIL          Email base para plus-addressing (default: <slug>@sabore.com)
  --base-url URL         API base (default: APP_BASE_URL del .env o http://localhost:8080)
  --admin-email EMAIL         Admin (default: APP_ADMIN_EMAIL o admin@sabore.com)
  --admin-initial-password P  Contraseña actual del admin para el primer login
                              (default: APP_ADMIN_INITIAL_PASSWORD o sabore).
                              Tras autenticarse, el script la cambia a Secret1!
                              vía PUT /administradores/yo si aún no lo está.
  --db-container NAME         Contenedor Postgres (default: sabore-db)
  -h, --help             Ayuda
EOF
}

cleanup() {
  spinner_stop
  if [[ -n "$TMPDIR_SEED" && -d "$TMPDIR_SEED" ]]; then
    rm -rf "$TMPDIR_SEED"
  fi
}
trap cleanup EXIT

parse_args() {
  while [[ $# -gt 0 ]]; do
    case "$1" in
      --email)
        EMAIL_BASE="${2:-}"
        USE_PLUS_EMAIL=1
        shift 2
        ;;
      --env)
        ENV_FILE="${2:-}"
        shift 2
        ;;
      --base-url)
        BASE_URL="${2:-}"
        shift 2
        ;;
      --admin-email)
        ADMIN_EMAIL="${2:-}"
        shift 2
        ;;
      --admin-initial-password | --admin-password)
        ADMIN_INITIAL_PASSWORD="${2:-}"
        shift 2
        ;;
      --quick)
        QUICK_MODE=1
        shift
        ;;
      --db-container)
        DB_CONTAINER="${2:-}"
        shift 2
        ;;
      -h | --help)
        usage
        exit 0
        ;;
      *)
        die "Opción desconocida: $1"
        ;;
    esac
  done
  [[ -n "$ENV_FILE" ]] || die "Falta --env"
  [[ -f "$ENV_FILE" ]] || die "No existe el archivo .env: $ENV_FILE"
}

env_get() {
  local key="$1"
  local default="${2:-}"
  local line
  line="$(grep -E "^${key}=" "$ENV_FILE" | tail -1 || true)"
  if [[ -z "$line" ]]; then
    echo "$default"
    return
  fi
  local val="${line#*=}"
  val="${val%\"}"
  val="${val#\"}"
  val="${val%\'}"
  val="${val#\'}"
  echo "$val"
}

load_config() {
  if [[ -n "$USE_PLUS_EMAIL" ]]; then
    EMAIL_BASE="$(echo "$EMAIL_BASE" | tr '[:upper:]' '[:lower:]' | xargs)"
    [[ "$EMAIL_BASE" == *@* ]] || die "Email base inválido: $EMAIL_BASE"
  fi

  BASE_URL="${BASE_URL:-$(env_get APP_BASE_URL http://localhost:8080)}"
  BASE_URL="${BASE_URL%/}"

  DB_USER="$(env_get SPRING_DATASOURCE_USERNAME "$(env_get POSTGRES_USER sabore_db)")"
  DB_NAME="$(env_get POSTGRES_DB "$(env_get SPRING_DATASOURCE_URL jdbc:postgresql://localhost:5432/sabore | sed -n 's|.*/\([^/?]*\).*|\1|p')")"
  [[ -z "$DB_NAME" ]] && DB_NAME="sabore"

  ADMIN_EMAIL="${ADMIN_EMAIL:-$(env_get APP_ADMIN_EMAIL admin@sabore.com)}"
  ADMIN_INITIAL_PASSWORD="${ADMIN_INITIAL_PASSWORD:-$(env_get APP_ADMIN_INITIAL_PASSWORD sabore)}"
  ADMIN_EMAIL="$(echo "$ADMIN_EMAIL" | tr '[:upper:]' '[:lower:]' | xargs)"
}

require_docker_running() {
  command -v curl >/dev/null 2>&1 || die "curl no está instalado"
  command -v docker >/dev/null 2>&1 || die "docker no está instalado"
  if ! docker info >/dev/null 2>&1; then
    die "Docker no está corriendo. Iniciá el daemon de Docker antes de ejecutar el seed."
  fi
  docker ps --format '{{.Names}}' | grep -qx "$DB_CONTAINER" \
    || die "El contenedor $DB_CONTAINER no está corriendo. Levantá docker compose."
}

psql_query() {
  docker exec -i "$DB_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -t -A -v ON_ERROR_STOP=1 -c "$1"
}

sql_escape() {
  echo "${1//\'/\'\'}"
}

json_escape() {
  local s="$1"
  s="${s//\\/\\\\}"
  s="${s//\"/\\\"}"
  echo "$s"
}

url_encode() {
  local s="$1" out="" i c hex
  for ((i = 0; i < ${#s}; i++)); do
    c="${s:i:1}"
    case "$c" in
      [a-zA-Z0-9.~_-]) out+="$c" ;;
      *)
        printf -v hex '%%%02X' "'$c"
        out+="$hex"
        ;;
    esac
  done
  echo "$out"
}

json_field() {
  local json="$1"
  local field="$2"
  echo "$json" | sed -n "s/.*\"${field}\":\"\\([^\"]*\\)\".*/\\1/p" | head -1
}

json_num_field() {
  local json="$1"
  local field="$2"
  echo "$json" | sed -n "s/.*\"${field}\":\([0-9][0-9]*\).*/\1/p" | head -1
}

json_page_first_id() {
  local json="$1"
  echo "$json" | sed -n 's/.*"content":\[{"id":\([0-9][0-9]*\).*/\1/p' | head -1
}

problem_detail() {
  local body="$1"
  local detail title
  detail="$(json_field "$body" "detail")"
  title="$(json_field "$body" "title")"
  if [[ -n "$detail" ]]; then
    echo "$detail"
  elif [[ -n "$title" ]]; then
    echo "$title"
  else
    echo "$body"
  fi
}

build_email() {
  local slug="$1"
  if [[ -n "$USE_PLUS_EMAIL" ]]; then
    local local_part="${EMAIL_BASE%@*}"
    local domain="${EMAIL_BASE#*@}"
    echo "${local_part}+${slug}@${domain}"
  else
    echo "${slug}@${SEED_EMAIL_DOMAIN}"
  fi
}

seed_email_namespace() {
  if [[ -n "$USE_PLUS_EMAIL" ]]; then
    echo "$EMAIL_BASE"
  else
    echo "$SEED_EMAIL_DOMAIN"
  fi
}

hash_num() {
  echo -n "$1" | cksum | awk '{print $1}'
}

ci_from_slug() {
  local slug="$1"
  local h
  h="$(hash_num "$(seed_email_namespace):${slug}")"
  echo $((10000000 + h % 89999999))
}

rut_from_slug() {
  local slug="$1"
  local h
  h="$(hash_num "$(seed_email_namespace):${slug}")"
  printf "%012d" $((200000000000 + h % 799999999999))
}

slug_legible() {
  echo "${1#l-}" | tr '-' ' '
}

slug_safe() {
  echo "${1//-/}"
}

uppercase() {
  echo "$1" | tr '[:lower:]' '[:upper:]'
}

append_result() {
  local email="$1" rol="$2" platos="$3" detalle="$4"
  printf '%s\t%s\t%s\t%s\n' "$email" "$rol" "$platos" "$detalle" >>"$RESULT_FILE"
}

http_request() {
  local method="$1"
  local path="$2"
  local expected="${3:-200}"
  local token="${4:-}"
  local body_file="${5:-}"
  local content_type="${6:-application/json}"
  local query="${7:-}"
  local imagen_file="${8:-}"

  local url="${BASE_URL}${path}"
  [[ -n "$query" ]] && url="${url}?${query}"

  local curl_args=(-sS -w "\n%{http_code}" -X "$method" "$url")
  [[ -n "$token" ]] && curl_args+=(-H "Authorization: Bearer $token")

  if [[ -n "$body_file" ]]; then
    if [[ "$content_type" == multipart* ]]; then
      curl_args+=(-F "datos=@${body_file};type=application/json")
      [[ -n "$imagen_file" ]] && curl_args+=(-F "imagen=@${imagen_file};type=image/jpeg")
    else
      curl_args+=(-H "Content-Type: $content_type" -d @"$body_file")
    fi
  fi

  local response http_code body
  response="$(curl "${curl_args[@]}")"
  http_code="${response##*$'\n'}"
  body="${response%$'\n'$http_code}"

  local -a expected_codes=()
  IFS=',' read -ra expected_codes <<<"$expected"
  local ok=0 code
  for code in "${expected_codes[@]}"; do
    if [[ "$http_code" == "$code" ]]; then
      ok=1
      break
    fi
  done
  if [[ "$ok" -eq 0 ]]; then
    die "$method $path → HTTP $http_code: $(problem_detail "$body")"
  fi
  HTTP_LAST_BODY="$body"
  echo "$body"
}

write_login_json() {
  local file="$1"
  local email="$2"
  local password="$3"
  cat >"$file" <<EOF
{"email":"$(json_escape "$email")","password":"$(json_escape "$password")"}
EOF
}

try_login_with_password() {
  local path="$1"
  local email="$2"
  local password="$3"
  local tmp url response http_code body token
  tmp="$(mktemp "$TMPDIR_SEED/trylogin.XXXXXX")"
  write_login_json "$tmp" "$email" "$password"
  url="${BASE_URL}${path}"
  response="$(curl -sS -w "\n%{http_code}" -X POST "$url" \
    -H "Content-Type: application/json" -d @"$tmp")"
  http_code="${response##*$'\n'}"
  body="${response%$'\n'$http_code}"
  if [[ "$http_code" != "200" ]]; then
    return 1
  fi
  HTTP_LAST_BODY="$body"
  token="$(json_field "$body" "accessToken")"
  [[ -n "$token" ]] || return 1
  LOGIN_LAST_TOKEN="$token"
  return 0
}

login_with_password() {
  local path="$1"
  local email="$2"
  local password="$3"
  local token
  try_login_with_password "$path" "$email" "$password" \
    || die "Login fallido para $email"
  token="$(json_field "$HTTP_LAST_BODY" "accessToken")"
  LOGIN_LAST_TOKEN="$token"
}

login() {
  login_with_password "$1" "$2" "$PASSWORD"
}

ensure_admin_session() {
  local tmp
  if try_login_with_password "/login-admin" "$ADMIN_EMAIL" "$PASSWORD"; then
    ADMIN_TOKEN="$LOGIN_LAST_TOKEN"
    return
  fi

  login_with_password "/login-admin" "$ADMIN_EMAIL" "$ADMIN_INITIAL_PASSWORD"
  ADMIN_TOKEN="$LOGIN_LAST_TOKEN"

  tmp="$(mktemp "$TMPDIR_SEED/admin-pass.XXXXXX.json")"
  cat >"$tmp" <<EOF
{"password":"$(json_escape "$PASSWORD")"}
EOF
  http_request PUT "/administradores/yo" "200" "$ADMIN_TOKEN" "$tmp" >/dev/null

  login_with_password "/login-admin" "$ADMIN_EMAIL" "$PASSWORD"
  ADMIN_TOKEN="$LOGIN_LAST_TOKEN"
}

registrar_cliente() {
  local email="$1"
  local apellido="$2"
  local ci="$3"
  local tmp
  tmp="$(mktemp "$TMPDIR_SEED/cliente.XXXXXX.json")"
  cat >"$tmp" <<EOF
{
  "email": "$(json_escape "$email")",
  "password": "$(json_escape "$PASSWORD")",
  "nombre": "Cliente",
  "apellido": "$(json_escape "$apellido")",
  "ci": ${ci},
  "direccion": {
    "departamento": "MONTEVIDEO",
    "localidad": "Centro",
    "calle": "18 de Julio",
    "numero": 100,
    "apto": 1
  },
  "fechaNacimiento": "15/05/1990"
}
EOF
  http_request POST "/registrar-cliente" "200" "" "$tmp" "multipart" "" "${SEED_IMAGES_DIR}/avatar-cliente.jpg" >/dev/null
}

registrar_local() {
  local email="$1"
  local slug="$2"
  local rut="$3"
  local legible nombre razon tmp
  legible="$(slug_legible "$slug")"
  nombre="$(echo "$legible" | awk '{for(i=1;i<=NF;i++) $i=toupper(substr($i,1,1)) tolower(substr($i,2));}1' | cut -c1-20)"
  razon="Local ${nombre} SRL"
  tmp="$(mktemp "$TMPDIR_SEED/local.XXXXXX.json")"
  cat >"$tmp" <<EOF
{
  "email": "$(json_escape "$email")",
  "password": "$(json_escape "$PASSWORD")",
  "nombre": "$(json_escape "$nombre")",
  "direccion": {
    "departamento": "MONTEVIDEO",
    "localidad": "Centro",
    "calle": "18 de Julio",
    "numero": 100,
    "apto": 1
  },
  "razonSocial": "$(json_escape "$razon")",
  "rut": "${rut}",
  "nombreBanco": "BROU",
  "cuentaBancaria": "1234567890",
  "metodosDePago": ["DEBITO", "CREDITO", "EFECTIVO", "MERCADO_PAGO"],
  "rangoKM": 5,
  "precioKM": 25.5,
  "descripcion": "Descripcion gastronomica de prueba para ${slug}"
}
EOF
  http_request POST "/registrar-local" "200" "" "$tmp" "multipart" "" "${SEED_IMAGES_DIR}/avatar-local.jpg" >/dev/null
}

codigo_verificacion() {
  local email="$1"
  local esc token
  esc="$(sql_escape "$email")"
  token="$(psql_query "SELECT cv.token FROM codigo_verificacion cv JOIN usuarios u ON cv.usuario_id = u.id WHERE u.email = '${esc}' ORDER BY cv.expiracion DESC LIMIT 1;")"
  [[ -n "$token" ]] || die "No se encontró código de verificación para $email"
  echo "$token"
}

usuario_id_por_email() {
  local rol="$1"
  local email="$2"
  local path encoded body id
  case "$rol" in
    CLIENTE) path="/administradores/clientes" ;;
    LOCAL) path="/administradores/locales" ;;
    *) die "Rol inválido para búsqueda admin: $rol" ;;
  esac
  encoded="$(url_encode "$email")"
  body="$(http_request GET "$path" "200" "$ADMIN_TOKEN" "" "application/json" \
    "email=${encoded}&size=1&incluirFoto=false")"
  id="$(json_page_first_id "$body")"
  [[ -n "$id" ]] || die "No se encontró usuario $rol con email $email en listado admin"
  echo "$id"
}

bloquear_usuario() {
  local rol="$1"
  local email="$2"
  local id
  id="$(usuario_id_por_email "$rol" "$email")"
  http_request PUT "/administradores/usuarios/${id}/bloquear" "200" "$ADMIN_TOKEN" "" \
    "application/json" "incluirFoto=false" >/dev/null
}

solicitud_id_por_email() {
  local email="$1"
  local esc
  esc="$(sql_escape "$email")"
  psql_query "SELECT s.id FROM solicitudes s JOIN locales l ON s.local_id = l.id JOIN usuarios u ON u.id = l.id WHERE u.email = '${esc}' LIMIT 1;"
}

resolver_solicitud_id() {
  local email="$1"
  local id
  id="$(solicitud_id_por_email "$email")"
  [[ -n "$id" ]] || die "No se encontró solicitud PENDIENTE para $email"
  echo "$id"
}

crear_plato() {
  local local_token="$1"
  local nombre="$2"
  local descripcion="$3"
  local precio="$4"
  local disponible="$5"
  local categoria_id="${6:-1}"
  local tmp
  tmp="$(mktemp "$TMPDIR_SEED/plato.XXXXXX.json")"
  cat >"$tmp" <<EOF
{
  "nombre": "$(json_escape "$nombre")",
  "descripcion": "$(json_escape "$descripcion")",
  "precio": ${precio},
  "estaDisponible": ${disponible},
  "categoriaIds": [${categoria_id}]
}
EOF
  http_request POST "/locales/yo/platos" "201" "$local_token" "$tmp" "multipart" "" "${SEED_IMAGES_DIR}/plato.jpg" >/dev/null
}

crear_pedido_api() {
  local token="$1" local_id="$2" plato_id="$3" metodo="$4"
  local tmp body
  tmp="$(mktemp "$TMPDIR_SEED/pedido.XXXXXX.json")"
  cat >"$tmp" <<EOF
{"localId":${local_id},"metodoPago":"${metodo}","items":[{"platoId":${plato_id},"cantidad":1}]}
EOF
  body="$(http_request POST "/clientes/yo/pedidos" "201" "$token" "$tmp")"
  json_num_field "$body" "pedidoId"
}

insertar_pedido_sql() {
  local email_cliente="$1" email_local="$2"
  local costo_envio="$3" propina="$4" metodo="$5" estado="$6" plato_offset="${7:-0}"
  local esc_cli esc_loc
  esc_cli="$(sql_escape "$email_cliente")"
  esc_loc="$(sql_escape "$email_local")"
  psql_query "
WITH platos_sel AS (
    SELECT p.id, p.precio
    FROM platos p
    JOIN usuarios u ON u.id = p.local_id
    WHERE u.email = '${esc_loc}' AND p.esta_disponible = true
    ORDER BY p.id OFFSET ${plato_offset} LIMIT 2
),
subtotal_calc AS (SELECT COALESCE(SUM(precio), 0) AS v FROM platos_sel),
nuevo AS (
    INSERT INTO pedidos (cliente_id, local_id, fecha, subtotal, costo_envio, total,
                         cupon_aplicado, propina, metodo_pago, estado_pedido, estado_pago)
    SELECT
        (SELECT id FROM usuarios WHERE email = '${esc_cli}'),
        (SELECT id FROM usuarios WHERE email = '${esc_loc}'),
        NOW(),
        subtotal_calc.v, ${costo_envio}, subtotal_calc.v + ${costo_envio} + ${propina},
        0, ${propina}, '${metodo}', '${estado}', 'APROBADO'
    FROM subtotal_calc
    RETURNING id
)
INSERT INTO items_pedido (pedido_id, plato_id, cantidad, precio_unitario)
SELECT nuevo.id, platos_sel.id, 1, platos_sel.precio
FROM nuevo, platos_sel;" >/dev/null
}

seed_platos() {
  local local_token="$1"
  local slug="$2"
  local -n menu
  case "$slug" in
    l-aprobado-hab-disp) menu=SEED_PLATOS_MENU_A ;;
    l-aprobado-hab-nodisp) menu=SEED_PLATOS_MENU_B ;;
    l-aprobado-bloq-disp) menu=SEED_PLATOS_MENU_C ;;
    l-aprobado-bloq-nodisp) menu=SEED_PLATOS_MENU_D ;;
    *) die "Menú seed no definido para local: $slug" ;;
  esac
  local entry nombre descripcion precio categoria disponible creados=0
  for entry in "${menu[@]}"; do
    IFS='|' read -r nombre descripcion precio categoria disponible <<<"$entry"
    crear_plato "$local_token" "$nombre" "$descripcion" "$precio" "$disponible" "$categoria"
    creados=$((creados + 1))
  done
  SEED_PLATOS_COUNT=$creados
}

seed_cliente() {
  local slug="$1"
  local verificado="$2"
  local bloqueado="$3"
  local email apellido ci detalle verif_txt cuenta_txt tmp codigo encoded
  email="$(build_email "$slug")"
  apellido="${slug#c-}"
  apellido="${apellido//-/}"
  ci="$(ci_from_slug "$slug")"

  registrar_cliente "$email" "$apellido" "$ci"

  if [[ "$verificado" == "true" ]]; then
    encoded="$(url_encode "$email")"
    http_request POST "/mail-verificacion" "200" "" "" "application/json" \
      "emailDestino=${encoded}" >/dev/null
    codigo="$(codigo_verificacion "$email")"
    tmp="$(mktemp "$TMPDIR_SEED/verificar.XXXXXX.json")"
    cat >"$tmp" <<EOF
{"email":"$(json_escape "$email")","codigo":"$(json_escape "$codigo")"}
EOF
    http_request POST "/verificar-usuario" "200" "" "$tmp" >/dev/null
  fi

  if [[ "$bloqueado" == "true" ]]; then
    bloquear_usuario "CLIENTE" "$email"
  fi

  if [[ "$verificado" == "true" ]]; then verif_txt="verificado"; else verif_txt="no verificado"; fi
  if [[ "$bloqueado" == "true" ]]; then cuenta_txt="BLOQUEADO"; else cuenta_txt="HABILITADO"; fi
  detalle="${verif_txt}, cuenta ${cuenta_txt}"
  append_result "$email" "CLIENTE" "0" "$detalle"
}

seed_local() {
  local slug="$1"
  local solicitud="$2"
  local bloqueado="$3"
  local disp="$4"
  local email rut platos=0 detalle operativo cuenta_txt local_token solicitud_id

  SEED_PLATOS_COUNT=0
  email="$(build_email "$slug")"
  rut="$(rut_from_slug "$slug")"

  registrar_local "$email" "$slug" "$rut"

  if [[ "$solicitud" == "rechazado" || "$solicitud" == "aprobado" ]]; then
    solicitud_id="$(resolver_solicitud_id "$email")"
    if [[ "$solicitud" == "rechazado" ]]; then
      http_request PUT "/locales/solicitudes/${solicitud_id}/rechazar" "200" "$ADMIN_TOKEN" >/dev/null
    else
      http_request PUT "/locales/solicitudes/${solicitud_id}/aprobar" "200" "$ADMIN_TOKEN" >/dev/null
      login "/login-local" "$email"
      local_token="$LOGIN_LAST_TOKEN"
      if [[ "$disp" == "true" ]]; then
        http_request PUT "/locales/yo/disponibilidad/activar" "200" "$local_token" >/dev/null
      fi
      seed_platos "$local_token" "$slug"
      platos=$SEED_PLATOS_COUNT
    fi
  fi

  if [[ "$bloqueado" == "true" ]]; then
    bloquear_usuario "LOCAL" "$email"
  fi

  if [[ "$bloqueado" == "true" ]]; then cuenta_txt="BLOQUEADO"; else cuenta_txt="HABILITADO"; fi
  if [[ "$solicitud" == "aprobado" && "$disp" == "true" ]]; then
    operativo="DISPONIBLE"
  elif [[ "$solicitud" == "aprobado" ]]; then
    operativo="NO_DISPONIBLE"
  else
    operativo="NO_DISPONIBLE (admin)"
  fi
  detalle="solicitud $(uppercase "$solicitud"), cuenta ${cuenta_txt}, operativo ${operativo}"
  append_result "$email" "LOCAL" "$platos" "$detalle"
}

seed_pedidos() {
  local email_c_hab email_local_a email_local_b
  email_c_hab="$(build_email "c-habilitado")"
  email_local_a="$(build_email "l-aprobado-hab-disp")"
  email_local_b="$(build_email "l-aprobado-hab-nodisp")"

  login "/login" "$email_c_hab"
  local TOKEN_C_HAB="$LOGIN_LAST_TOKEN"
  login "/login-local" "$email_local_a"
  local TOKEN_LOCAL_A="$LOGIN_LAST_TOKEN"
  login "/login-local" "$email_local_b"
  local TOKEN_LOCAL_B="$LOGIN_LAST_TOKEN"

  local LOCAL_A_ID LOCAL_B_ID
  LOCAL_A_ID="$(psql_query "SELECT id FROM usuarios WHERE email = '$(sql_escape "$email_local_a")';")"
  LOCAL_B_ID="$(psql_query "SELECT id FROM usuarios WHERE email = '$(sql_escape "$email_local_b")';")"

  local PLATO_A1 PLATO_A2 PLATO_A3 PLATO_B1 PLATO_B2 PLATO_B3
  PLATO_A1="$(psql_query "SELECT id FROM platos WHERE local_id = ${LOCAL_A_ID} AND esta_disponible = true ORDER BY id OFFSET 0 LIMIT 1;")"
  PLATO_A2="$(psql_query "SELECT id FROM platos WHERE local_id = ${LOCAL_A_ID} AND esta_disponible = true ORDER BY id OFFSET 1 LIMIT 1;")"
  PLATO_A3="$(psql_query "SELECT id FROM platos WHERE local_id = ${LOCAL_A_ID} AND esta_disponible = true ORDER BY id OFFSET 2 LIMIT 1;")"
  PLATO_B1="$(psql_query "SELECT id FROM platos WHERE local_id = ${LOCAL_B_ID} AND esta_disponible = true ORDER BY id OFFSET 0 LIMIT 1;")"
  PLATO_B2="$(psql_query "SELECT id FROM platos WHERE local_id = ${LOCAL_B_ID} AND esta_disponible = true ORDER BY id OFFSET 1 LIMIT 1;")"
  PLATO_B3="$(psql_query "SELECT id FROM platos WHERE local_id = ${LOCAL_B_ID} AND esta_disponible = true ORDER BY id OFFSET 2 LIMIT 1;")"

  # ─── Pedidos TEST: c-habilitado en l-aprobado-hab-disp (vía API) ───
  # Un pedido en cada uno de los 5 estados posibles.
  local ID_PE ID_PP ID_PEN ID_PR ID_PC
  ID_PE="$(crear_pedido_api  "$TOKEN_C_HAB" "$LOCAL_A_ID" "$PLATO_A1" "EFECTIVO")"  # → EN_ESPERA
  ID_PP="$(crear_pedido_api  "$TOKEN_C_HAB" "$LOCAL_A_ID" "$PLATO_A2" "DEBITO")"    # → ENVIADO (accept)
  ID_PEN="$(crear_pedido_api "$TOKEN_C_HAB" "$LOCAL_A_ID" "$PLATO_A3" "CREDITO")"   # → ENTREGADO
  ID_PR="$(crear_pedido_api  "$TOKEN_C_HAB" "$LOCAL_A_ID" "$PLATO_A1" "EFECTIVO")"  # → RECHAZADO
  ID_PC="$(crear_pedido_api  "$TOKEN_C_HAB" "$LOCAL_A_ID" "$PLATO_A2" "DEBITO")"    # → CANCELADO (cliente cancela)
  http_request PATCH "/clientes/yo/pedidos/${ID_PC}/cancelar" "200" "$TOKEN_C_HAB" >/dev/null

  # ─── Pedidos c-habilitado en l-aprobado-hab-nodisp (activar disponibilidad temporalmente) ───
  http_request PUT "/locales/yo/disponibilidad/activar" "200" "$TOKEN_LOCAL_B" >/dev/null
  local B_ID1 B_ID2 B_ID3 B_ID4 B_ID5
  B_ID1="$(crear_pedido_api "$TOKEN_C_HAB" "$LOCAL_B_ID" "$PLATO_B1" "EFECTIVO")"
  B_ID2="$(crear_pedido_api "$TOKEN_C_HAB" "$LOCAL_B_ID" "$PLATO_B2" "DEBITO")"
  B_ID3="$(crear_pedido_api "$TOKEN_C_HAB" "$LOCAL_B_ID" "$PLATO_B3" "CREDITO")"
  B_ID4="$(crear_pedido_api "$TOKEN_C_HAB" "$LOCAL_B_ID" "$PLATO_B1" "EFECTIVO")"
  B_ID5="$(crear_pedido_api "$TOKEN_C_HAB" "$LOCAL_B_ID" "$PLATO_B2" "DEBITO")"
  http_request PUT "/locales/yo/disponibilidad/cerrar" "200" "$TOKEN_LOCAL_B" >/dev/null

  # ─── SQL: actualizar estados de pedidos API ───
  http_request POST "/locales/yo/pedidos/${ID_PP}/accept?demoraEstimada=30" "200" "$TOKEN_LOCAL_A" >/dev/null
  psql_query "UPDATE pedidos SET estado_pedido = 'ENTREGADO'      WHERE id = ${ID_PEN};" >/dev/null
  psql_query "UPDATE pedidos SET estado_pedido = 'RECHAZADO'      WHERE id = ${ID_PR};"  >/dev/null
  psql_query "UPDATE pedidos SET estado_pedido = 'ENTREGADO'      WHERE id = ${B_ID1};"  >/dev/null
  psql_query "UPDATE pedidos SET estado_pedido = 'ENTREGADO'      WHERE id = ${B_ID2};"  >/dev/null
  psql_query "UPDATE pedidos SET estado_pedido = 'RECHAZADO'      WHERE id = ${B_ID3};"  >/dev/null
  psql_query "UPDATE pedidos SET estado_pedido = 'CANCELADO'      WHERE id = ${B_ID4};"  >/dev/null

  # ─── SQL: bulk insert para los otros 3 clientes (30 pedidos) ───
  local email_c_noveri email_c_bloq email_c_bloq_noveri
  email_c_noveri="$(build_email "c-noverificado")"
  email_c_bloq="$(build_email "c-bloqueado")"
  email_c_bloq_noveri="$(build_email "c-bloqueado-noverificado")"

  # c-noverificado — local A (5)
  insertar_pedido_sql "$email_c_noveri"      "$email_local_a" 35.5 0  "EFECTIVO" "ENTREGADO"       0
  insertar_pedido_sql "$email_c_noveri"      "$email_local_a" 42.0 0  "DEBITO"   "ENTREGADO"       2
  insertar_pedido_sql "$email_c_noveri"      "$email_local_a" 28.5 0  "CREDITO"  "RECHAZADO"       4
  insertar_pedido_sql "$email_c_noveri"      "$email_local_a" 50.0 30 "EFECTIVO" "CANCELADO"       6
  insertar_pedido_sql "$email_c_noveri"      "$email_local_a" 33.0 0  "DEBITO"   "EN_ESPERA"       8
  # c-noverificado — local B (5)
  insertar_pedido_sql "$email_c_noveri"      "$email_local_b" 40.0 0  "EFECTIVO" "ENTREGADO"       0
  insertar_pedido_sql "$email_c_noveri"      "$email_local_b" 45.5 0  "CREDITO"  "ENTREGADO"       2
  insertar_pedido_sql "$email_c_noveri"      "$email_local_b" 32.0 0  "DEBITO"   "RECHAZADO"       4
  insertar_pedido_sql "$email_c_noveri"      "$email_local_b" 55.0 0  "EFECTIVO" "CANCELADO"       6
  insertar_pedido_sql "$email_c_noveri"      "$email_local_b" 38.0 0  "CREDITO"  "EN_ESPERA"       8
  # c-bloqueado — local A (5)
  insertar_pedido_sql "$email_c_bloq"        "$email_local_a" 30.0 0  "EFECTIVO" "ENTREGADO"       0
  insertar_pedido_sql "$email_c_bloq"        "$email_local_a" 48.0 0  "DEBITO"   "ENTREGADO"       2
  insertar_pedido_sql "$email_c_bloq"        "$email_local_a" 35.0 0  "CREDITO"  "RECHAZADO"       4
  insertar_pedido_sql "$email_c_bloq"        "$email_local_a" 42.5 50 "EFECTIVO" "RECHAZADO"       6
  insertar_pedido_sql "$email_c_bloq"        "$email_local_a" 28.0 0  "DEBITO"   "CANCELADO"       8
  # c-bloqueado — local B (5)
  insertar_pedido_sql "$email_c_bloq"        "$email_local_b" 37.5 0  "EFECTIVO" "ENTREGADO"       0
  insertar_pedido_sql "$email_c_bloq"        "$email_local_b" 43.0 0  "CREDITO"  "RECHAZADO"       2
  insertar_pedido_sql "$email_c_bloq"        "$email_local_b" 31.0 0  "DEBITO"   "RECHAZADO"       4
  insertar_pedido_sql "$email_c_bloq"        "$email_local_b" 52.0 0  "EFECTIVO" "CANCELADO"       6
  insertar_pedido_sql "$email_c_bloq"        "$email_local_b" 36.0 0  "CREDITO"  "EN_ESPERA"       8
  # c-bloqueado-noverificado — local A (5)
  insertar_pedido_sql "$email_c_bloq_noveri" "$email_local_a" 32.0 0  "EFECTIVO" "ENTREGADO"       0
  insertar_pedido_sql "$email_c_bloq_noveri" "$email_local_a" 46.5 0  "DEBITO"   "ENTREGADO"       2
  insertar_pedido_sql "$email_c_bloq_noveri" "$email_local_a" 29.0 0  "CREDITO"  "ENTREGADO"       4
  insertar_pedido_sql "$email_c_bloq_noveri" "$email_local_a" 41.0 0  "EFECTIVO" "RECHAZADO"       6
  insertar_pedido_sql "$email_c_bloq_noveri" "$email_local_a" 26.5 0  "DEBITO"   "CANCELADO"       8
  # c-bloqueado-noverificado — local B (5)
  insertar_pedido_sql "$email_c_bloq_noveri" "$email_local_b" 39.0 0  "EFECTIVO" "ENTREGADO"       0
  insertar_pedido_sql "$email_c_bloq_noveri" "$email_local_b" 44.0 0  "CREDITO"  "RECHAZADO"       2
  insertar_pedido_sql "$email_c_bloq_noveri" "$email_local_b" 33.5 0  "DEBITO"   "CANCELADO"       4
  insertar_pedido_sql "$email_c_bloq_noveri" "$email_local_b" 48.0 0  "EFECTIVO" "CANCELADO"       6
  insertar_pedido_sql "$email_c_bloq_noveri" "$email_local_b" 37.0 0  "CREDITO"  "EN_ESPERA"       8

  SEED_PEDIDOS_COUNT=40
}

seed_pedidos_quick() {
  local email_c_hab email_local_a
  email_c_hab="$(build_email "c-habilitado")"
  email_local_a="$(build_email "l-aprobado-hab-disp")"

  login "/login" "$email_c_hab"
  local TOKEN_C_HAB="$LOGIN_LAST_TOKEN"
  login "/login-local" "$email_local_a"
  local TOKEN_LOCAL_A="$LOGIN_LAST_TOKEN"

  local LOCAL_A_ID
  LOCAL_A_ID="$(psql_query "SELECT id FROM usuarios WHERE email = '$(sql_escape "$email_local_a")';")"

  local PLATO_A1 PLATO_A2 PLATO_A3
  PLATO_A1="$(psql_query "SELECT id FROM platos WHERE local_id = ${LOCAL_A_ID} AND esta_disponible = true ORDER BY id OFFSET 0 LIMIT 1;")"
  PLATO_A2="$(psql_query "SELECT id FROM platos WHERE local_id = ${LOCAL_A_ID} AND esta_disponible = true ORDER BY id OFFSET 1 LIMIT 1;")"
  PLATO_A3="$(psql_query "SELECT id FROM platos WHERE local_id = ${LOCAL_A_ID} AND esta_disponible = true ORDER BY id OFFSET 2 LIMIT 1;")"

  local ID_PE ID_PP ID_PEN ID_PR ID_PC
  ID_PE="$(crear_pedido_api  "$TOKEN_C_HAB" "$LOCAL_A_ID" "$PLATO_A1" "EFECTIVO")"  # → EN_ESPERA
  ID_PP="$(crear_pedido_api  "$TOKEN_C_HAB" "$LOCAL_A_ID" "$PLATO_A2" "DEBITO")"    # → ENVIADO (accept)
  ID_PEN="$(crear_pedido_api "$TOKEN_C_HAB" "$LOCAL_A_ID" "$PLATO_A3" "CREDITO")"   # → ENTREGADO
  ID_PR="$(crear_pedido_api  "$TOKEN_C_HAB" "$LOCAL_A_ID" "$PLATO_A1" "EFECTIVO")"  # → RECHAZADO
  ID_PC="$(crear_pedido_api  "$TOKEN_C_HAB" "$LOCAL_A_ID" "$PLATO_A2" "DEBITO")"    # → CANCELADO (cliente cancela)
  http_request PATCH "/clientes/yo/pedidos/${ID_PC}/cancelar" "200" "$TOKEN_C_HAB" >/dev/null

  http_request POST "/locales/yo/pedidos/${ID_PP}/accept?demoraEstimada=30" "200" "$TOKEN_LOCAL_A" >/dev/null
  psql_query "UPDATE pedidos SET estado_pedido = 'ENTREGADO'      WHERE id = ${ID_PEN};" >/dev/null
  psql_query "UPDATE pedidos SET estado_pedido = 'RECHAZADO'      WHERE id = ${ID_PR};"  >/dev/null

  SEED_PEDIDOS_COUNT=5
}

assert_prerrequisitos() {
  local esquema_listo
  esquema_listo="$(docker exec -i "$DB_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -t -A \
    -c "SELECT 1 FROM information_schema.tables WHERE table_schema='public' AND table_name='usuarios';" \
    2>/dev/null || true)"
  if [[ "$esquema_listo" != "1" ]]; then
    die "El esquema de la base de datos aún no existe. Levantá la API primero para que inicialice las tablas:
       ./mvnw spring-boot:run
       (o docker compose up si usás la pila completa)"
  fi

  local pattern esc existentes count
  if [[ -n "$USE_PLUS_EMAIL" ]]; then
    local local_part domain
    local_part="${EMAIL_BASE%@*}"
    domain="${EMAIL_BASE#*@}"
    pattern="${local_part}+%@${domain}"
    esc="$(sql_escape "$pattern")"
    existentes="$(psql_query "SELECT email FROM usuarios WHERE email LIKE '${esc}';")"
  else
    existentes="$(psql_query "SELECT email FROM usuarios WHERE email LIKE 'c-%@${SEED_EMAIL_DOMAIN}' OR email LIKE 'l-%@${SEED_EMAIL_DOMAIN}';")"
  fi
  if [[ -n "$existentes" ]]; then
    count="$(echo "$existentes" | grep -c . || true)"
    die "Ya existen usuarios seed (${count}): $(echo "$existentes" | head -3 | tr '\n' ', ' | sed 's/, $//'). Abortando."
  fi
  http_request GET "/openapi.json" "200" >/dev/null
}

print_resumen() {
  local total_usuarios=0 total_platos=0
  local sep
  sep="$(printf '%.0s─' {1..96})"
  printf '\n  \033[90m%s\033[0m\n' "$sep"
  printf '  \033[90m%-50s %-10s %-8s %s\033[0m\n' "Email" "Rol" "Platos" "Detalle"
  printf '  \033[90m%s\033[0m\n' "$sep"
  while IFS=$'\t' read -r email rol platos detalle; do
    printf '  %-50s %-10s %-8s %s\n' "$email" "$rol" "$platos" "$detalle"
    total_usuarios=$(( total_usuarios + 1 ))
    total_platos=$(( total_platos + platos ))
  done <"$RESULT_FILE"
  printf '  \033[90m%s\033[0m\n\n' "$sep"
  printf '  \033[32m✓\033[0m  Seed completado · \033[1m%d\033[0m usuarios · \033[1m%d\033[0m platos · \033[1m%d\033[0m pedidos\n\n' \
    "$total_usuarios" "$total_platos" "$SEED_PEDIDOS_COUNT"
}

ADMIN_TOKEN=""

main() {
  parse_args "$@"
  load_config
  require_docker_running

  if [[ -n "$QUICK_MODE" ]]; then
    _PASO_TOTAL=4   # admin + cliente + local + pedidos
  else
    _PASO_TOTAL=18  # admin + 4 clientes + 12 locales + pedidos
  fi

  TMPDIR_SEED="$(mktemp -d)"
  RESULT_FILE="$(mktemp "$TMPDIR_SEED/results.XXXXXX")"

  assert_prerrequisitos

  printf '\n  \033[1mSabore · Seed de datos\033[0m\n'
  printf '  API   %s\n' "$BASE_URL"
  [[ -n "$QUICK_MODE" ]] && printf '  Modo  rápido\n'

  # ── Admin ──────────────────────────────────────────────────────────
  ui_seccion "Admin"
  spinner_start "$ADMIN_EMAIL"
  ensure_admin_session
  paso_ok "$ADMIN_EMAIL"

  if [[ -n "$QUICK_MODE" ]]; then

    # ── Clientes (quick) ─────────────────────────────────────────────
    local _em
    ui_seccion "Clientes"
    _em="$(build_email 'c-habilitado')"
    spinner_start "$_em"
    seed_cliente "c-habilitado" true false
    paso_ok "$_em"

    # ── Locales (quick) ──────────────────────────────────────────────
    ui_seccion "Locales"
    _em="$(build_email 'l-aprobado-hab-disp')"
    spinner_start "$_em"
    seed_local "l-aprobado-hab-disp" aprobado false true
    local _det=""
    [[ $SEED_PLATOS_COUNT -gt 0 ]] && _det="${SEED_PLATOS_COUNT} platos"
    paso_ok "$_em" "$_det"

    # ── Pedidos (quick) ──────────────────────────────────────────────
    ui_seccion "Pedidos"
    spinner_start "Creando pedidos..."
    seed_pedidos_quick
    paso_ok "${SEED_PEDIDOS_COUNT} pedidos  ·  EN_ESPERA, ENVIADO, ENTREGADO, RECHAZADO, CANCELADO"

  else

    # ── Clientes (completo) ──────────────────────────────────────────
    ui_seccion "Clientes"
    local _clientes=(
      "c-habilitado:true:false"
      "c-noverificado:false:false"
      "c-bloqueado:true:true"
      "c-bloqueado-noverificado:false:true"
    )
    local _entry _slug _verif _bloq _em2
    for _entry in "${_clientes[@]}"; do
      IFS=: read -r _slug _verif _bloq <<< "$_entry"
      _em2="$(build_email "$_slug")"
      spinner_start "$_em2"
      seed_cliente "$_slug" "$_verif" "$_bloq"
      paso_ok "$_em2"
    done

    # ── Locales (completo) ───────────────────────────────────────────
    ui_seccion "Locales"
    local _locales=(
      "l-pendiente-hab-nodisp:pendiente:false:false"
      "l-pendiente-hab-disp:pendiente:false:true"
      "l-pendiente-bloq-nodisp:pendiente:true:false"
      "l-pendiente-bloq-disp:pendiente:true:true"
      "l-rechazado-hab-nodisp:rechazado:false:false"
      "l-rechazado-hab-disp:rechazado:false:true"
      "l-rechazado-bloq-nodisp:rechazado:true:false"
      "l-rechazado-bloq-disp:rechazado:true:true"
      "l-aprobado-hab-disp:aprobado:false:true"
      "l-aprobado-hab-nodisp:aprobado:false:false"
      "l-aprobado-bloq-disp:aprobado:true:true"
      "l-aprobado-bloq-nodisp:aprobado:true:false"
    )
    local _sol _disp _det2 _em3
    for _entry in "${_locales[@]}"; do
      IFS=: read -r _slug _sol _bloq _disp <<< "$_entry"
      _em3="$(build_email "$_slug")"
      spinner_start "$_em3"
      seed_local "$_slug" "$_sol" "$_bloq" "$_disp"
      _det2=""
      [[ $SEED_PLATOS_COUNT -gt 0 ]] && _det2="${SEED_PLATOS_COUNT} platos"
      paso_ok "$_em3" "$_det2"
    done

    # ── Pedidos (completo) ───────────────────────────────────────────
    ui_seccion "Pedidos"
    spinner_start "Creando pedidos..."
    seed_pedidos
    paso_ok "${SEED_PEDIDOS_COUNT} pedidos"

  fi

  print_resumen
}

main "$@"
