param(
  [Alias("Env")]
  [string]$EnvPath,
  [switch]$Quick,
  [string]$Email,
  [string]$BaseUrl,
  [string]$AdminEmail,
  [string]$AdminInitialPassword,
  [string]$DbContainer = "sabore-db",
  [switch]$Help
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Net.Http

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$SeedImagesDir = Join-Path $ScriptDir "docs\seed"
$SeedAvataresDir = Join-Path $SeedImagesDir "avatares"
$SeedPlatosDir = Join-Path $SeedImagesDir "platos"
$SeedShPath = Join-Path $ScriptDir "seed.sh"
$Password = "Secret1!"
$SeedEmailDomain = "sabore.com"
$MinPedidosSeed = 5
$Results = [System.Collections.Generic.List[object]]::new()
$HttpClient = [System.Net.Http.HttpClient]::new()
$AdminToken = $null
$LoginLastBody = $null
$LoginLastToken = $null
$HttpLastStatus = $null
$HttpLastBody = $null
$SeedPlatosImages = @()
$SeedFavoritosCount = 0
$SeedPedidosCount = 0
$SeedCalificacionesCount = 0
$SeedReclamosCount = 0
$SeedQuickPedidoEnEsperaId = $null

function Show-Usage {
  @"
Uso: .\seed.ps1 -Env .env -Quick [opciones]

Opciones:
  -Quick                     Seed minimo para desarrollo rapido.
  -Env RUTA                  Ruta al .env del repo.
  -Email EMAIL               Email base para plus-addressing.
  -BaseUrl URL               API base.
  -AdminEmail EMAIL          Admin.
  -AdminInitialPassword P    Password inicial del admin.
  -DbContainer NAME          Contenedor Postgres (default: sabore-db).
  -Help                      Ayuda.

Nota: el modo completo sigue disponible en .\seed.sh mientras se porta por etapas.
"@ | Write-Host
}

function Fail([string]$Message) {
  throw $Message
}

function Read-DotEnv([string]$Path) {
  $values = @{}
  if (-not $Path) { return $values }
  if (-not (Test-Path -LiteralPath $Path)) { Fail "No existe el archivo env: $Path" }
  foreach ($line in Get-Content -LiteralPath $Path -Encoding UTF8) {
    $trimmed = $line.Trim()
    if (-not $trimmed -or $trimmed.StartsWith("#")) { continue }
    $idx = $trimmed.IndexOf("=")
    if ($idx -lt 1) { continue }
    $key = $trimmed.Substring(0, $idx).Trim()
    $value = $trimmed.Substring($idx + 1).Trim()
    if (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'"))) {
      $value = $value.Substring(1, $value.Length - 2)
    }
    $values[$key] = $value
  }
  return $values
}

function Env-Get([hashtable]$Values, [string]$Key, [string]$Default = "") {
  if ($Values.ContainsKey($Key) -and $Values[$Key]) { return $Values[$Key] }
  return $Default
}

function Initialize-Config {
  $script:EnvValues = Read-DotEnv $EnvPath
  if ($Email) {
    $script:EmailBase = $Email.Trim().ToLowerInvariant()
    if ($script:EmailBase -notmatch "@") { Fail "Email base invalido: $script:EmailBase" }
    $script:UsePlusEmail = $true
  } else {
    $script:EmailBase = $null
    $script:UsePlusEmail = $false
  }

  if (-not $BaseUrl) { $script:BaseUrl = Env-Get $script:EnvValues "APP_BASE_URL" "http://localhost:8080" }
  $script:BaseUrl = $script:BaseUrl.TrimEnd("/")

  $dbUrl = Env-Get $script:EnvValues "SPRING_DATASOURCE_URL" "jdbc:postgresql://localhost:5432/sabore"
  $dbNameFromUrl = if ($dbUrl -match "/([^/?]+)") { $Matches[1] } else { "sabore" }
  $script:DbUser = Env-Get $script:EnvValues "SPRING_DATASOURCE_USERNAME" (Env-Get $script:EnvValues "POSTGRES_USER" "sabore_db")
  $script:DbName = Env-Get $script:EnvValues "POSTGRES_DB" $dbNameFromUrl
  $script:AdminEmailValue = if ($AdminEmail) { $AdminEmail } else { Env-Get $script:EnvValues "APP_ADMIN_EMAIL" "admin@sabore.com" }
  $script:AdminEmailValue = $script:AdminEmailValue.Trim().ToLowerInvariant()
  $script:AdminInitialPasswordValue = if ($AdminInitialPassword) { $AdminInitialPassword } else { Env-Get $script:EnvValues "APP_ADMIN_INITIAL_PASSWORD" "sabore" }
}

function Require-Command([string]$Name) {
  if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) { Fail "Dependencia faltante: $Name" }
}

function Require-DockerRunning {
  Require-Command "docker"
  & docker info *> $null
  if ($LASTEXITCODE -ne 0) { Fail "Docker no esta corriendo. Inicia el daemon de Docker antes de ejecutar el seed." }
  $names = & docker ps --format "{{.Names}}"
  if ($names -notcontains $DbContainer) { Fail "El contenedor $DbContainer no esta corriendo. Levanta docker compose." }
}

function Invoke-Psql([string]$Sql) {
  $output = & docker exec $DbContainer psql -U $script:DbUser -d $script:DbName -t -A -v ON_ERROR_STOP=1 -c $Sql
  if ($LASTEXITCODE -ne 0) { Fail "Error ejecutando SQL: $Sql" }
  return (($output -join "`n").Trim())
}

function Sql-Escape([string]$Value) {
  return $Value.Replace("'", "''")
}

function ConvertTo-SeedJson($Value) {
  return ($Value | ConvertTo-Json -Depth 20 -Compress)
}

function Get-ProblemDetail([string]$Body) {
  try {
    $json = $Body | ConvertFrom-Json
    if ($json.errors) {
      $pairs = foreach ($prop in $json.errors.PSObject.Properties) {
        "$($prop.Name): $($prop.Value)"
      }
      if ($pairs) {
        return "$($json.detail) ($($pairs -join '; '))"
      }
    }
    if ($json.detail) { return $json.detail }
    if ($json.title) { return $json.title }
  } catch {}
  return $Body
}

function New-QueryString($Query) {
  if (-not $Query) { return "" }
  if ($Query -is [string]) { return $Query }
  $pairs = foreach ($key in $Query.Keys) {
    "{0}={1}" -f [uri]::EscapeDataString([string]$key), [uri]::EscapeDataString([string]$Query[$key])
  }
  return ($pairs -join "&")
}

function Invoke-SeedRequest {
  param(
    [string]$Method,
    [string]$Path,
    [int[]]$Expected = @(200),
    [string]$Token,
    $Body,
    [string]$ContentType = "application/json",
    $Query,
    [string]$ImagePath
  )

  $queryString = New-QueryString $Query
  $url = "$script:BaseUrl$Path"
  if ($queryString) { $url = "$url`?$queryString" }

  $request = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($Method), $url)
  if ($Token) { $request.Headers.Authorization = [System.Net.Http.Headers.AuthenticationHeaderValue]::new("Bearer", $Token) }

  $contentToDispose = $null
  $fileStream = $null
  try {
    if ($null -ne $Body) {
      if ($ContentType -like "multipart*") {
        $multi = [System.Net.Http.MultipartFormDataContent]::new()
        $json = if ($Body -is [string]) { $Body } else { ConvertTo-SeedJson $Body }
        $jsonContent = [System.Net.Http.StringContent]::new($json, [System.Text.Encoding]::UTF8, "application/json")
        $multi.Add($jsonContent, "datos", "datos.json")
        if ($ImagePath) {
          if (-not (Test-Path -LiteralPath $ImagePath)) { Fail "No existe la imagen: $ImagePath" }
          $fileStream = [System.IO.File]::OpenRead((Resolve-Path -LiteralPath $ImagePath))
          $imageContent = [System.Net.Http.StreamContent]::new($fileStream)
          $imageContent.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse("image/jpeg")
          $multi.Add($imageContent, "imagen", [System.IO.Path]::GetFileName($ImagePath))
        }
        $request.Content = $multi
        $contentToDispose = $multi
      } else {
        $json = if ($Body -is [string]) { $Body } else { ConvertTo-SeedJson $Body }
        $request.Content = [System.Net.Http.StringContent]::new($json, [System.Text.Encoding]::UTF8, $ContentType)
        $contentToDispose = $request.Content
      }
    }

    $response = $HttpClient.SendAsync($request).GetAwaiter().GetResult()
    $responseBody = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    $status = [int]$response.StatusCode
    $script:HttpLastStatus = $status
    $script:HttpLastBody = $responseBody
    if ($Expected -notcontains $status) {
      Fail "$Method $Path -> HTTP ${status}: $(Get-ProblemDetail $responseBody)"
    }
    return $responseBody
  } finally {
    if ($contentToDispose) { $contentToDispose.Dispose() }
    if ($fileStream) { $fileStream.Dispose() }
    $request.Dispose()
  }
}

function ConvertFrom-BodyJson([string]$Body) {
  if (-not $Body) { return $null }
  return ($Body | ConvertFrom-Json)
}

function Get-ResponseId($Body, [string]$Context) {
  if ($null -eq $Body) { Fail "No se recibio body para obtener id: $Context" }
  if ($Body.PSObject.Properties.Name -contains "id" -and $null -ne $Body.id) {
    return [int]$Body.id
  }
  if ($Body.PSObject.Properties.Name -contains "usuario" -and $null -ne $Body.usuario) {
    $usuario = $Body.usuario
    if ($usuario.PSObject.Properties.Name -contains "id" -and $null -ne $usuario.id) {
      return [int]$usuario.id
    }
  }
  Fail "No se encontro id en la respuesta de $Context."
}

function Build-Email([string]$Slug) {
  if ($script:UsePlusEmail) {
    $at = $script:EmailBase.IndexOf("@")
    $localPart = $script:EmailBase.Substring(0, $at)
    $domain = $script:EmailBase.Substring($at + 1)
    return "$localPart+$Slug@$domain"
  }
  return "$Slug@$SeedEmailDomain"
}

function Seed-EmailNamespace {
  if ($script:UsePlusEmail) { return $script:EmailBase }
  return $SeedEmailDomain
}

function Get-StableNumber([string]$Value) {
  $bytes = [System.Text.Encoding]::UTF8.GetBytes($Value)
  $sha = [System.Security.Cryptography.SHA256]::Create()
  try {
    $hash = $sha.ComputeHash($bytes)
    return [System.BitConverter]::ToUInt32($hash, 0)
  } finally {
    $sha.Dispose()
  }
}

function Get-CiFromSlug([string]$Slug) {
  $h = Get-StableNumber "$(Seed-EmailNamespace):$Slug"
  return 10000000 + ($h % 89999999)
}

function Get-RutFromSlug([string]$Slug) {
  $h = [uint64](Get-StableNumber "$(Seed-EmailNamespace):$Slug")
  return "{0:D12}" -f (200000000000 + ($h % 799999999999))
}

function Get-NombreLocal([string]$Slug) {
  $map = @{
    "l-aprobado-hab-disp" = "Chivito y Cia"
    "l-aprobado-hab-disp-2" = "Don Bistro"
    "l-aprobado-hab-disp-3" = "Sabores del Rio"
  }
  if (-not $map.ContainsKey($Slug)) { Fail "Nombre seed no definido para local: $Slug" }
  return $map[$Slug]
}

function Load-PlatoImages {
  if (-not (Test-Path -LiteralPath $SeedPlatosDir)) { Fail "No existe $SeedPlatosDir" }
  $script:SeedPlatosImages = @(Get-ChildItem -LiteralPath $SeedPlatosDir -Filter "*.jpg" | Sort-Object FullName | ForEach-Object FullName)
  if ($script:SeedPlatosImages.Count -eq 0) { Fail "No hay imagenes en $SeedPlatosDir" }
}

function Get-RandomPlatoImage {
  return ($script:SeedPlatosImages | Get-Random)
}

function Load-MenuFromSeedSh([string]$Name) {
  if (-not (Test-Path -LiteralPath $SeedShPath)) { Fail "No existe seed.sh para leer $Name" }
  $text = Get-Content -LiteralPath $SeedShPath -Raw -Encoding UTF8
  $pattern = "(?s)$Name=\(`r?`n(?<body>.*?)`r?`n\)"
  if ($text -notmatch $pattern) { Fail "No se encontro $Name en seed.sh" }
  $entries = [System.Collections.Generic.List[object]]::new()
  foreach ($match in [regex]::Matches($Matches["body"], '^\s*"([^"]+)"', [System.Text.RegularExpressions.RegexOptions]::Multiline)) {
    $parts = $match.Groups[1].Value.Split("|")
    $entries.Add([pscustomobject]@{
      nombre = $parts[0]
      descripcion = $parts[1]
      precio = [decimal]$parts[2]
      categoriaId = [int]$parts[3]
      disponible = [bool]::Parse($parts[4])
    })
  }
  if ($entries.Count -eq 0) { Fail "Menu vacio: $Name" }
  return $entries
}

function Get-MenuNameForSlug([string]$Slug) {
  switch ($Slug) {
    "l-aprobado-hab-disp" { "SEED_PLATOS_MENU_A"; break }
    "l-aprobado-hab-disp-2" { "SEED_PLATOS_MENU_E"; break }
    "l-aprobado-hab-disp-3" { "SEED_PLATOS_MENU_F"; break }
    default { Fail "Menu seed no definido para local: $Slug" }
  }
}

function Add-Result($Email, $Rol, $Estado, $Verificado, $Solicitud, $Habilitado, $Disponible, $Platos, $Promociones) {
  $Results.Add([pscustomobject]@{
    email = $Email
    rol = $Rol
    estado = $Estado
    verificado = $Verificado
    solicitud = $Solicitud
    habilitado = $Habilitado
    disponible = $Disponible
    platos = [int]$Platos
    promociones = [int]$Promociones
  })
}

function Try-LoginWithPassword([string]$Path, [string]$Email, [string]$PasswordValue) {
  try {
    $body = Invoke-SeedRequest -Method "POST" -Path $Path -Expected @(200) -Body @{ email = $Email; password = $PasswordValue }
    $json = ConvertFrom-BodyJson $body
    if (-not $json.accessToken) { return $false }
    $script:LoginLastBody = $json
    $script:LoginLastToken = $json.accessToken
    return $true
  } catch {
    return $false
  }
}

function Login-WithPassword([string]$Path, [string]$Email, [string]$PasswordValue) {
  if (-not (Try-LoginWithPassword $Path $Email $PasswordValue)) { Fail "Login fallido para $Email" }
}

function Login([string]$Path, [string]$Email) {
  Login-WithPassword $Path $Email $Password
}

function Ensure-AdminSession {
  if (Try-LoginWithPassword "/login-admin" $script:AdminEmailValue $Password) {
    $script:AdminToken = $script:LoginLastToken
    return
  }
  Login-WithPassword "/login-admin" $script:AdminEmailValue $script:AdminInitialPasswordValue
  $script:AdminToken = $script:LoginLastToken
  Invoke-SeedRequest -Method "PUT" -Path "/administradores/yo" -Expected @(200) -Token $script:AdminToken -Body @{ password = $Password } | Out-Null
  Login-WithPassword "/login-admin" $script:AdminEmailValue $Password
  $script:AdminToken = $script:LoginLastToken
}

function Get-UsuarioIdSql([string]$Email) {
  $esc = Sql-Escape $Email
  return Invoke-Psql "SELECT id FROM usuarios WHERE email = '$esc';"
}

function Get-ScalarSql([string]$Sql) {
  $value = Invoke-Psql $Sql
  return (($value -split "`r?`n") | Where-Object { $_ -match "\S" } | Select-Object -First 1)
}

function Test-HttpLastErrorEsCorreo {
  if ($script:HttpLastStatus -ne 500 -or -not $script:HttpLastBody) { return $false }
  try {
    $json = $script:HttpLastBody | ConvertFrom-Json
    $title = if ($json.title) { [string]$json.title } else { "" }
    $detail = if ($json.detail) { [string]$json.detail } else { "" }
    return ($title -like "*correo*" -or $detail -like "*mail*" -or $detail -like "*correo*")
  } catch {
    return ($script:HttpLastBody -like "*mail*" -or $script:HttpLastBody -like "*correo*")
  }
}

function Insert-ClienteSeedSql([string]$Email, [string]$Nombre, [string]$Apellido, [int]$Ci, [string]$Calle, [int]$Numero) {
  $emailEsc = Sql-Escape $Email
  $nombreEsc = Sql-Escape $Nombre
  $apellidoEsc = Sql-Escape $Apellido
  $calleEsc = Sql-Escape $Calle

  $usuarioId = Get-ScalarSql "SELECT id FROM usuarios WHERE email = '$emailEsc';"
  if ($usuarioId) {
    $clienteExiste = Get-ScalarSql "SELECT COUNT(*) FROM clientes WHERE id = $usuarioId;"
    if ([int]$clienteExiste -gt 0) { return }
  } else {
    $adminEsc = Sql-Escape $script:AdminEmailValue
    $passwordHash = Get-ScalarSql "SELECT contrasena_hash FROM usuarios WHERE email = '$adminEsc' LIMIT 1;"
    if (-not $passwordHash) { Fail "No se pudo obtener hash de password seed desde el admin." }
    $hashEsc = Sql-Escape $passwordHash
    $usuarioId = Get-ScalarSql "INSERT INTO usuarios (email, contrasena_hash, estado, rol, creado_en) VALUES ('$emailEsc', '$hashEsc', 'HABILITADO', 'CLIENTE', NOW()) RETURNING id;"
  }

  if (-not $usuarioId) { Fail "No se pudo insertar usuario seed para $Email." }

  Invoke-Psql "INSERT INTO clientes (id, nombre, apellido, ci, cupon, departamento, localidad, calle, numero, apto, lat, lon, fecha_nacimiento, verificado) VALUES ($usuarioId, '$nombreEsc', '$apellidoEsc', $Ci, 0, 'MONTEVIDEO', 'Centro', '$calleEsc', $Numero, 1, -34.9059, -56.1914, DATE '1990-05-15', false);" | Out-Null
}

function Seed-CodigoVerificacion([string]$Email) {
  $uid = Get-UsuarioIdSql $Email
  if (-not $uid) { Fail "No se encontro usuario para sembrar codigo: $Email" }
  $token = "{0:D6}" -f (Get-Random -Minimum 0 -Maximum 1000000)
  Invoke-Psql "DELETE FROM codigo_verificacion WHERE usuario_id = $uid;" | Out-Null
  Invoke-Psql "INSERT INTO codigo_verificacion (token, expiracion, usuario_id) VALUES ('$token', NOW() + INTERVAL '15 minutes', $uid);" | Out-Null
  return $token
}

function Verify-Cliente([string]$Email) {
  $codigo = Seed-CodigoVerificacion $Email
  Invoke-SeedRequest -Method "POST" -Path "/verificar-usuario" -Expected @(200) -Body @{ email = $Email; codigo = $codigo } | Out-Null
}

function Registrar-Cliente([string]$Email, [string]$Nombre, [string]$Apellido, [int]$Ci, [string]$Calle, [int]$Numero) {
  $body = @{
    email = $Email
    password = $Password
    nombre = $Nombre
    apellido = $Apellido
    ci = $Ci
    direccion = @{
      departamento = "MONTEVIDEO"
      localidad = "Centro"
      calle = $Calle
      numero = $Numero
      apto = 1
    }
    fechaNacimiento = "15/05/1990"
  }
  try {
    Invoke-SeedRequest -Method "POST" -Path "/registrar-cliente" -Expected @(200) -Body $body -ContentType "multipart" -ImagePath (Join-Path $SeedAvataresDir "avatar-cliente.jpg") | Out-Null
  } catch {
    if (-not (Test-HttpLastErrorEsCorreo)) { throw }
    Insert-ClienteSeedSql $Email $Nombre $Apellido $Ci $Calle $Numero
  }
}

function Registrar-Local([string]$Email, [string]$Slug, [string]$Rut, [string]$Calle, [int]$Numero) {
  $nombre = Get-NombreLocal $Slug
  $body = @{
    email = $Email
    password = $Password
    nombre = $nombre
    direccion = @{
      departamento = "MONTEVIDEO"
      localidad = "Centro"
      calle = $Calle
      numero = $Numero
      apto = 1
    }
    razonSocial = "$nombre SRL"
    rut = $Rut
    nombreBanco = "BROU"
    cuentaBancaria = "1234567890"
    metodosDePago = @("DEBITO", "CREDITO", "EFECTIVO", "MERCADO_PAGO")
    rangoKM = 5
    precioKM = 25.5
    descripcion = "Descripcion gastronomica de prueba para $Slug"
  }
  Invoke-SeedRequest -Method "POST" -Path "/registrar-local" -Expected @(200) -Body $body -ContentType "multipart" -ImagePath (Join-Path $SeedAvataresDir "avatar-local.jpg") | Out-Null
}

function Get-SolicitudIdByEmail([string]$Email) {
  $esc = Sql-Escape $Email
  $id = Invoke-Psql "SELECT s.id FROM solicitudes s JOIN locales l ON s.local_id = l.id JOIN usuarios u ON u.id = l.id WHERE u.email = '$esc' LIMIT 1;"
  if (-not $id) { Fail "No se encontro solicitud para $Email" }
  return $id
}

function Crear-Plato($Token, $Plato) {
  $body = @{
    nombre = $Plato.nombre
    descripcion = $Plato.descripcion
    precio = $Plato.precio
    estaDisponible = $Plato.disponible
    categoriaIds = @($Plato.categoriaId)
  }
  Invoke-SeedRequest -Method "POST" -Path "/locales/yo/platos" -Expected @(201) -Token $Token -Body $body -ContentType "multipart" -ImagePath (Get-RandomPlatoImage) | Out-Null
}

function Seed-Platos([string]$Token, [string]$Slug) {
  $menuName = Get-MenuNameForSlug $Slug
  $menu = Load-MenuFromSeedSh $menuName
  foreach ($plato in $menu) { Crear-Plato $Token $plato }
  return $menu.Count
}

function Get-PlatosDisponiblesIds([string]$Token) {
  $body = Invoke-SeedRequest -Method "GET" -Path "/locales/yo/platos" -Expected @(200) -Token $Token -Query @{ estaDisponible = "true" }
  $json = ConvertFrom-BodyJson $body
  $items = if ($json.PSObject.Properties.Name -contains "content") { @($json.content) } else { @($json) }
  return @($items | ForEach-Object { [int]$_.id })
}

function Get-PlatoDisponibleId([string]$Token, [int]$Offset = 0) {
  $ids = Get-PlatosDisponiblesIds $Token
  if ($ids.Count -le $Offset) { Fail "No hay plato disponible en offset $Offset" }
  return $ids[$Offset]
}

function New-RandomFecha([int]$Month, [int]$MaxDay) {
  $day = Get-Random -Minimum 1 -Maximum ($MaxDay + 1)
  return ("{0:D2}/{1:D2}/2026" -f $day, $Month)
}

function Crear-Promocion([string]$Token, [string]$FechaInicio, [string]$FechaFin, $DiaAplica, [int]$Porcentaje) {
  $body = @{
    fechaInicio = $FechaInicio
    fechaFin = $FechaFin
    diaAplica = $DiaAplica
    porcentajeDescuento = $Porcentaje
  }
  $response = Invoke-SeedRequest -Method "POST" -Path "/locales/yo/promociones" -Expected @(201) -Token $Token -Body $body
  return [int](ConvertFrom-BodyJson $response).id
}

function Asociar-PromocionAPlato([string]$Token, [int]$PlatoId, [int]$PromocionId) {
  Invoke-SeedRequest -Method "PUT" -Path "/locales/yo/platos/$PlatoId" -Expected @(200) -Token $Token -Body @{ promocionIds = @($PromocionId) } -ContentType "multipart" | Out-Null
}

function Seed-PromocionesLocal([string]$Token) {
  $dias = @("LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES", "SABADO", "DOMINGO")
  $count = 0
  for ($i = 0; $i -lt 5; $i++) {
    $platoId = Get-PlatoDisponibleId $Token $i
    $dia = if ((Get-Random -Minimum 0 -Maximum 3) -eq 0) { $null } else { $dias | Get-Random }
    $promoId = Crear-Promocion $Token (New-RandomFecha 6 30) (New-RandomFecha 8 31) $dia (Get-Random -Minimum 5 -Maximum 51)
    Asociar-PromocionAPlato $Token $platoId $promoId
    $count++
  }
  return $count
}

function Seed-Cliente([string]$Slug) {
  $email = Build-Email $Slug
  Registrar-Cliente $email "Lucas" "Fernandez" (Get-CiFromSlug $Slug) "18 de Julio" 1360
  Verify-Cliente $email
  Add-Result $email "CLIENTE" "HABILITADO" "SI" "N/A" "N/A" "N/A" 0 0
}

function Seed-Local([string]$Slug) {
  $email = Build-Email $Slug
  $rut = Get-RutFromSlug $Slug
  $direccion = @{
    "l-aprobado-hab-disp" = @("18 de Julio", 1568)
    "l-aprobado-hab-disp-2" = @("Soriano", 1056)
    "l-aprobado-hab-disp-3" = @("Andes", 1421)
  }[$Slug]
  if (-not $direccion) { Fail "Direccion seed no definida para local: $Slug" }

  Registrar-Local $email $Slug $rut $direccion[0] $direccion[1]
  $solicitudId = Get-SolicitudIdByEmail $email
  Invoke-SeedRequest -Method "PUT" -Path "/locales/solicitudes/$solicitudId/aprobar" -Expected @(200) -Token $script:AdminToken | Out-Null
  Login "/login-local" $email
  $localToken = $script:LoginLastToken
  Invoke-SeedRequest -Method "PUT" -Path "/locales/yo/disponibilidad/activar" -Expected @(200) -Token $localToken | Out-Null
  $platos = Seed-Platos $localToken $Slug
  Login "/login-local" $email
  $promociones = Seed-PromocionesLocal $script:LoginLastToken
  Add-Result $email "LOCAL" "HABILITADO" "N/A" "APROBADO" "HABILITADO" "SI" $platos $promociones
}

function Crear-Pedido([string]$Token, [int]$LocalId, [int]$PlatoId, [string]$Metodo, [int]$Propina = 0) {
  $body = @{
    localId = $LocalId
    metodoPago = $Metodo
    items = @(@{ platoId = $PlatoId; cantidad = 1 })
  }
  if ($Propina -gt 0) { $body.propina = $Propina }
  $response = Invoke-SeedRequest -Method "POST" -Path "/clientes/yo/pedidos" -Expected @(201) -Token $Token -Body $body
  return [int](ConvertFrom-BodyJson $response).pedidoId
}

function Marcar-PedidoEntregado([int]$PedidoId) {
  Invoke-Psql "UPDATE pedidos SET estado_pedido = 'ENTREGADO' WHERE id = $PedidoId;" | Out-Null
}

function Rechazar-Pedido([string]$TokenLocal, [int]$PedidoId) {
  Invoke-SeedRequest -Method "POST" -Path "/locales/yo/pedidos/$PedidoId/reject" -Expected @(200) -Token $TokenLocal | Out-Null
}

function Cancelar-Pedido([string]$TokenCliente, [int]$PedidoId) {
  Invoke-SeedRequest -Method "PATCH" -Path "/clientes/yo/pedidos/$PedidoId/cancelar" -Expected @(200) -Token $TokenCliente | Out-Null
}

function Seed-PedidosQuick {
  $emailCliente = Build-Email "c-habilitado"
  $emailLocal = Build-Email "l-aprobado-hab-disp"
  Login "/login" $emailCliente
  $tokenCliente = $script:LoginLastToken
  Login "/login-local" $emailLocal
  $tokenLocal = $script:LoginLastToken
  $localId = Get-ResponseId $script:LoginLastBody "login-local $emailLocal"
  $plato1 = Get-PlatoDisponibleId $tokenLocal 0
  $plato2 = Get-PlatoDisponibleId $tokenLocal 1
  $plato3 = Get-PlatoDisponibleId $tokenLocal 2
  $idEnEspera = Crear-Pedido $tokenCliente $localId $plato1 "EFECTIVO"
  $idEntregado = Crear-Pedido $tokenCliente $localId $plato3 "CREDITO"
  $idRechazado = Crear-Pedido $tokenCliente $localId $plato1 "EFECTIVO"
  $idCancelado = Crear-Pedido $tokenCliente $localId $plato2 "DEBITO"
  Marcar-PedidoEntregado $idEntregado
  Rechazar-Pedido $tokenLocal $idRechazado
  Cancelar-Pedido $tokenCliente $idCancelado
  $script:SeedQuickPedidoEnEsperaId = $idEnEspera
}

function Count-PedidosUsuario([string]$Email, [string]$Rol) {
  $col = if ($Rol -eq "CLIENTE") { "cliente_id" } else { "local_id" }
  $esc = Sql-Escape $Email
  return [int](Invoke-Psql "SELECT COUNT(*) FROM pedidos WHERE $col = (SELECT id FROM usuarios WHERE email = '$esc');")
}

function Count-TotalPedidos {
  return [int](Invoke-Psql "SELECT COUNT(*) FROM pedidos;")
}

function Rellenar-PedidosCliente([string]$EmailCliente, [int]$Faltan) {
  $emailLocal = Build-Email "l-aprobado-hab-disp"
  Login "/login" $EmailCliente
  $tokenCliente = $script:LoginLastToken
  Login "/login-local" $emailLocal
  $tokenLocal = $script:LoginLastToken
  $localId = Get-ResponseId $script:LoginLastBody "login-local $emailLocal"
  $ids = Get-PlatosDisponiblesIds $tokenLocal
  for ($i = 0; $i -lt $Faltan; $i++) {
    Crear-Pedido $tokenCliente $localId $ids[$i % $ids.Count] "EFECTIVO" | Out-Null
  }
}

function Rellenar-PedidosLocal([string]$EmailLocal, [int]$Faltan) {
  $emailCliente = Build-Email "c-habilitado"
  Login "/login" $emailCliente
  $tokenCliente = $script:LoginLastToken
  Login "/login-local" $EmailLocal
  $tokenLocal = $script:LoginLastToken
  $localId = Get-ResponseId $script:LoginLastBody "login-local $EmailLocal"
  $ids = Get-PlatosDisponiblesIds $tokenLocal
  for ($i = 0; $i -lt $Faltan; $i++) {
    Crear-Pedido $tokenCliente $localId $ids[$i % $ids.Count] "EFECTIVO" | Out-Null
  }
}

function Asegurar-PedidosMinimos {
  foreach ($row in $Results) {
    $actual = Count-PedidosUsuario $row.email $row.rol
    $faltan = $MinPedidosSeed - $actual
    if ($faltan -le 0) { continue }
    if ($row.rol -eq "CLIENTE") {
      Rellenar-PedidosCliente $row.email $faltan
    } else {
      Rellenar-PedidosLocal $row.email $faltan
    }
  }
  $script:SeedPedidosCount = Count-TotalPedidos
}

function Agregar-Favorito([string]$Token, [int]$PlatoId) {
  Invoke-SeedRequest -Method "POST" -Path "/clientes/favoritos" -Expected @(200) -Token $Token -Query @{ platoId = $PlatoId } | Out-Null
}

function Eliminar-Favorito([string]$Token, [int]$PlatoId) {
  Invoke-SeedRequest -Method "DELETE" -Path "/clientes/favoritos" -Expected @(200) -Token $Token -Query @{ platoId = $PlatoId } | Out-Null
}

function Seed-FavoritosQuick {
  Login "/login" (Build-Email "c-habilitado")
  $tokenCliente = $script:LoginLastToken
  Login "/login-local" (Build-Email "l-aprobado-hab-disp")
  $tokenA = $script:LoginLastToken
  Login "/login-local" (Build-Email "l-aprobado-hab-disp-2")
  $tokenB = $script:LoginLastToken
  Login "/login-local" (Build-Email "l-aprobado-hab-disp-3")
  $tokenC = $script:LoginLastToken
  $platoA1 = Get-PlatoDisponibleId $tokenA 0
  $platoA2 = Get-PlatoDisponibleId $tokenA 1
  $platoB1 = Get-PlatoDisponibleId $tokenB 0
  $platoC1 = Get-PlatoDisponibleId $tokenC 0
  Agregar-Favorito $tokenCliente $platoA1
  Agregar-Favorito $tokenCliente $platoA2
  Agregar-Favorito $tokenCliente $platoB1
  Agregar-Favorito $tokenCliente $platoC1
  Eliminar-Favorito $tokenCliente $platoA2
  $script:SeedFavoritosCount = 3
}

function Get-PedidoParaLocal([string]$EmailLocal, [string]$EmailCliente, [string]$ExtraWhere = "") {
  $escLocal = Sql-Escape $EmailLocal
  $escCliente = Sql-Escape $EmailCliente
  $where = if ($ExtraWhere) { "AND $ExtraWhere" } else { "" }
  return Invoke-Psql "SELECT p.id FROM pedidos p JOIN usuarios lu ON lu.id = p.local_id JOIN usuarios cu ON cu.id = p.cliente_id WHERE lu.email = '$escLocal' AND cu.email = '$escCliente' $where ORDER BY p.id LIMIT 1;"
}

function Crear-Calificacion([string]$Token, [string]$Path, [int]$Puntaje, [string]$Comentario) {
  Invoke-SeedRequest -Method "POST" -Path $Path -Expected @(200) -Token $Token -Body @{ puntaje = $Puntaje; comentario = $Comentario } | Out-Null
}

function Seed-CalificacionesReclamosQuick {
  $emailCliente = Build-Email "c-habilitado"
  $emailA = Build-Email "l-aprobado-hab-disp"
  $emailB = Build-Email "l-aprobado-hab-disp-2"
  $emailC = Build-Email "l-aprobado-hab-disp-3"
  Login "/login" $emailCliente
  $tokenCliente = $script:LoginLastToken
  Login "/login-local" $emailA
  $tokenA = $script:LoginLastToken
  $localAId = Get-ResponseId $script:LoginLastBody "login-local $emailA"
  Login "/login-local" $emailB
  $tokenB = $script:LoginLastToken
  $localBId = Get-ResponseId $script:LoginLastBody "login-local $emailB"
  Login "/login-local" $emailC
  $tokenC = $script:LoginLastToken
  $localCId = Get-ResponseId $script:LoginLastBody "login-local $emailC"
  $clienteId = [int](Get-UsuarioIdSql $emailCliente)

  Crear-Calificacion $tokenCliente "/calificacion/local/$localAId" 5 "Excelente comida y muy buena atencion"
  Crear-Calificacion $tokenA "/calificacion/cliente/$clienteId" 4 "Cliente puntual y muy amable con el repartidor"

  $pedidoB = [int](Get-PedidoParaLocal $emailB $emailCliente)
  Marcar-PedidoEntregado $pedidoB
  Crear-Calificacion $tokenCliente "/calificacion/local/$localBId" 4 "Buena atencion y comida muy fresca"
  Crear-Calificacion $tokenB "/calificacion/cliente/$clienteId" 5 "Siempre puntual y muy agradable con el repartidor"

  $pedidoC = [int](Get-PedidoParaLocal $emailC $emailCliente)
  Marcar-PedidoEntregado $pedidoC
  Crear-Calificacion $tokenCliente "/calificacion/local/$localCId" 3 "Comida correcta aunque la entrega fue algo lenta"
  Crear-Calificacion $tokenC "/calificacion/cliente/$clienteId" 4 "Buen cliente sin inconvenientes en la entrega"

  $body = Invoke-SeedRequest -Method "POST" -Path "/clientes/yo/reclamos" -Expected @(200) -Token $tokenCliente -Body @{ idPedido = [int]$script:SeedQuickPedidoEnEsperaId; motivo = "El pedido demora mas de lo indicado" }
  $reclamoId = [int](ConvertFrom-BodyJson $body).id
  Invoke-SeedRequest -Method "PUT" -Path "/reclamos/$reclamoId/estado" -Expected @(200) -Token $tokenA -Body @{ estadoReclamo = "PROCESADO"; respuestaLocal = "Pedido en camino, disculpe la demora" } | Out-Null

  $pedidoEsperaB = [int](Get-PedidoParaLocal $emailB $emailCliente "p.estado_pedido = 'EN_ESPERA'")
  Invoke-SeedRequest -Method "POST" -Path "/clientes/yo/reclamos" -Expected @(200) -Token $tokenCliente -Body @{ idPedido = $pedidoEsperaB; motivo = "Recibi el pedido equivocado" } | Out-Null

  $script:SeedCalificacionesCount = 6
  $script:SeedReclamosCount = 2
}

function Assert-Prerrequisitos {
  try {
    Invoke-SeedRequest -Method "GET" -Path "/openapi.json" -Expected @(200) | Out-Null
  } catch {
    Fail "La API no responde en $script:BaseUrl. Levanta la API antes de ejecutar el seed."
  }

  $schema = & docker exec -i $DbContainer psql -U $script:DbUser -d $script:DbName -t -A -c "SELECT 1 FROM information_schema.tables WHERE table_schema='public' AND table_name='usuarios';"
  if ($LASTEXITCODE -ne 0 -or (($schema -join "").Trim()) -ne "1") { Fail "El esquema de la base de datos aun no existe. Levanta la API para inicializar las tablas." }

  $namespace = Seed-EmailNamespace
  if ($script:UsePlusEmail) {
    $at = $script:EmailBase.IndexOf("@")
    $prefix = $script:EmailBase.Substring(0, $at)
    $domain = $script:EmailBase.Substring($at + 1)
    $like = "$(Sql-Escape $prefix)+%@$(Sql-Escape $domain)"
    $existing = Invoke-Psql "SELECT email FROM usuarios WHERE email LIKE '$like';"
  } else {
    $domain = Sql-Escape $SeedEmailDomain
    $existing = Invoke-Psql "SELECT email FROM usuarios WHERE email LIKE 'c-%@$domain' OR email LIKE 'l-%@$domain';"
  }
  if ($existing) {
    $first = (($existing -split "`n") | Select-Object -First 3) -join ", "
    Fail "Ya existen usuarios seed ($namespace): $first. Abortando."
  }
}

function Print-Resumen {
  Write-Host ""
  Write-Host "  Email`tRol`tEstado`tVerificado`tSolicitud`tDisponible`tPlatos`tPromos"
  foreach ($row in $Results) {
    Write-Host ("  {0}`t{1}`t{2}`t{3}`t{4}`t{5}`t{6}`t{7}" -f $row.email, $row.rol, $row.estado, $row.verificado, $row.solicitud, $row.disponible, $row.platos, $row.promociones)
  }
  Write-Host ""
  Write-Host ("  Seed completado: {0} clientes, {1} locales, {2} pedidos, {3} favoritos, {4} calificaciones, {5} reclamos" -f `
    (@($Results | Where-Object rol -eq "CLIENTE").Count), `
    (@($Results | Where-Object rol -eq "LOCAL").Count), `
    $script:SeedPedidosCount, $script:SeedFavoritosCount, $script:SeedCalificacionesCount, $script:SeedReclamosCount)
}

function Run-QuickSeed {
  Write-Host ""
  Write-Host "  Sabore - Seed de datos (PowerShell)"
  Write-Host "  API   $script:BaseUrl"
  Write-Host "  Modo  rapido"

  Write-Host "`n== Admin =="
  Ensure-AdminSession
  Write-Host "OK $script:AdminEmailValue"

  Write-Host "`n== Clientes =="
  Seed-Cliente "c-habilitado"
  Write-Host "OK $(Build-Email "c-habilitado")"

  Write-Host "`n== Locales =="
  foreach ($slug in @("l-aprobado-hab-disp", "l-aprobado-hab-disp-2", "l-aprobado-hab-disp-3")) {
    Seed-Local $slug
    Write-Host "OK $(Build-Email $slug)"
  }

  Write-Host "`n== Pedidos =="
  Seed-PedidosQuick
  Asegurar-PedidosMinimos
  Write-Host "OK $script:SeedPedidosCount pedidos"

  Write-Host "`n== Favoritos =="
  Seed-FavoritosQuick
  Write-Host "OK $script:SeedFavoritosCount favoritos"

  Write-Host "`n== Calificaciones y reclamos =="
  Seed-CalificacionesReclamosQuick
  Write-Host "OK $script:SeedCalificacionesCount calificaciones - $script:SeedReclamosCount reclamos"

  Print-Resumen
}

try {
  if ($Help) {
    Show-Usage
    exit 0
  }
  if (-not $EnvPath) {
    Show-Usage
    Fail "Falta -Env RUTA."
  }
  if (-not $Quick) {
    Show-Usage
    Fail "seed.ps1 porta por ahora el modo -Quick. Probalo con: powershell -NoProfile -ExecutionPolicy Bypass -File .\seed.ps1 -Env .env -Quick"
  }
  Initialize-Config
  Require-DockerRunning
  Load-PlatoImages
  Assert-Prerrequisitos
  Run-QuickSeed
} catch {
  Write-Host $_.Exception.Message -ForegroundColor Red
  exit 1
} finally {
  $HttpClient.Dispose()
}
