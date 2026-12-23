<#
.SYNOPSIS
  Cria (ou confere) no Casdoor a organization, o cert JWT e a application do
  elifee, a partir de infra/casdoor/elifee.json. O client id é fixo
  (elifee-dev / elifee-prod), já é o padrão da API e da web: não há .env a gravar.

.DESCRIPTION
  Idempotente: cada passo consulta antes de criar. O que já existe não é
  alterado, a menos que se passe -Atualizar (aí os campos do JSON sobrescrevem
  os do Casdoor; o resto fica como está).

  Autenticação na API admin do Casdoor: Basic com clientId:clientSecret de uma
  application com permissão de admin. Use a "app-built-in" (Casdoor > Applications
  > app-built-in). Passe por parâmetro ou pelas variáveis CASDOOR_ADMIN_CLIENT_ID
  e CASDOOR_ADMIN_CLIENT_SECRET.

.EXAMPLE
  $env:CASDOOR_ADMIN_CLIENT_ID = '...'; $env:CASDOOR_ADMIN_CLIENT_SECRET = '...'
  .\infra\casdoor\provisionar.ps1 -SoConferir     # só mostra o que faria
  .\infra\casdoor\provisionar.ps1                 # cria o que faltar (ambiente dev)
  .\infra\casdoor\provisionar.ps1 -Ambiente prod
  .\infra\casdoor\provisionar.ps1 -Ambiente prod -GoogleJson C:\caminho\client_secret.json   # liga o "Entrar com Google"
#>
[CmdletBinding()]
param(
    [ValidateSet('dev', 'prod')]
    [string]$Ambiente = 'dev',
    [string]$Config,
    [string]$Endpoint,
    [string]$AdminClientId = $env:CASDOOR_ADMIN_CLIENT_ID,
    [string]$AdminClientSecret = $env:CASDOOR_ADMIN_CLIENT_SECRET,
    # Sobrescreve no Casdoor os campos do JSON quando o objeto já existe.
    [switch]$Atualizar,
    # Só consulta e mostra o que faria; não cria nada.
    [switch]$SoConferir,
    # JSON do OAuth client baixado do Google Cloud. Cria ou atualiza o provedor e liga na application.
    [string]$GoogleJson
)

$ErrorActionPreference = 'Stop'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$aqui = if ($PSScriptRoot) { $PSScriptRoot } else { Split-Path -Parent $MyInvocation.MyCommand.Path }
if (-not $Config) { $Config = Join-Path $aqui 'elifee.json' }
$cfg = Get-Content -Raw -Encoding UTF8 $Config | ConvertFrom-Json
if (-not $Endpoint) { $Endpoint = $cfg.endpoint }
$Endpoint = $Endpoint.TrimEnd('/')

if (-not $AdminClientId -or -not $AdminClientSecret) {
    throw 'Faltam as credenciais de admin do Casdoor: passe -AdminClientId/-AdminClientSecret ou defina CASDOOR_ADMIN_CLIENT_ID/CASDOOR_ADMIN_CLIENT_SECRET.'
}
$google = $null
if ($GoogleJson) {
    $google = (Get-Content -Raw -Encoding UTF8 $GoogleJson | ConvertFrom-Json).web
    if (-not $google.client_id -or -not $google.client_secret) { throw 'O JSON não é de um OAuth client do tipo "Aplicativo da Web".' }
    if ($google.redirect_uris -notcontains "$Endpoint/callback") {
        Write-Host "AVISO: cadastre $Endpoint/callback nos URIs de redirecionamento do client no Google, senão o login falha." -ForegroundColor Yellow
    }
}
$basic = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("${AdminClientId}:${AdminClientSecret}"))

# ---------------------------------------------------------------- HTTP

function Invoke-Casdoor([string]$Metodo, [string]$Caminho, $Corpo) {
    $req = @{
        Uri             = "$Endpoint$Caminho"
        Method          = $Metodo
        Headers         = @{ Authorization = "Basic $basic"; Accept = 'application/json' }
        UseBasicParsing = $true
    }
    if ($null -ne $Corpo) {
        $json = $Corpo | ConvertTo-Json -Depth 30 -Compress
        $req.Body = [Text.Encoding]::UTF8.GetBytes($json)
        $req.ContentType = 'application/json; charset=utf-8'
    }
    try {
        $r = Invoke-WebRequest @req
        $texto = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
    } catch {
        $resp = $_.Exception.Response
        if ($null -eq $resp) { throw }
        # PowerShell 7 (container no servidor) entrega o corpo em ErrorDetails; o 5.1, no stream.
        $texto = if ($_.ErrorDetails) { "$($_.ErrorDetails.Message)" } else { (New-Object IO.StreamReader($resp.GetResponseStream())).ReadToEnd() }
        throw "$Metodo $Caminho -> HTTP $([int]$resp.StatusCode): $($texto.Substring(0, [Math]::Min(300, $texto.Length)))"
    }
    $obj = $texto | ConvertFrom-Json
    if ($obj.status -ne 'ok') { throw "$Metodo $Caminho -> $($obj.msg)" }
    return $obj
}

function Get-Objeto([string]$Tipo, [string]$Nome) {
    $id = [Uri]::EscapeDataString("admin/$Nome")
    $r = Invoke-Casdoor GET "/api/get-$Tipo`?id=$id" $null
    if ($null -eq $r.data -or -not $r.data.name) { return $null }
    return $r.data
}

function Send-Objeto([string]$Acao, [string]$Tipo, $Obj) {
    $caminho = "/api/$Acao-$Tipo"
    if ($Acao -eq 'update') { $caminho += '?id=' + [Uri]::EscapeDataString("$($Obj.owner)/$($Obj.name)") }
    if ($SoConferir) { Write-Host "  [só conferindo] faria $Acao-$Tipo $($Obj.name)" -ForegroundColor Yellow; return }
    $r = Invoke-Casdoor POST $caminho $Obj
    # add-* com "Unaffected" = não gravou (nome duplicado, validação).
    if ($Acao -eq 'add' -and $r.data -eq 'Unaffected') { throw "add-$Tipo $($Obj.name) não gravou (Unaffected)" }
    Write-Host "  $Acao-$Tipo $($Obj.name): $($r.data)" -ForegroundColor Green
}

# ---------------------------------------------------------------- objetos

function Copy-Objeto($o) { return ($o | ConvertTo-Json -Depth 30 | ConvertFrom-Json) }

function Set-Campos($Alvo, $Fonte) {
    foreach ($p in $Fonte.PSObject.Properties) {
        $Alvo | Add-Member -NotePropertyName $p.Name -NotePropertyValue $p.Value -Force
    }
    return $Alvo
}

function Confirm-Objeto([string]$Tipo, $Desejado) {
    $atual = Get-Objeto $Tipo $Desejado.name
    if ($null -eq $atual) {
        Write-Host "$Tipo $($Desejado.name): não existe, criando"
        Send-Objeto 'add' $Tipo $Desejado
        if ($SoConferir) { return $Desejado }
        $atual = Get-Objeto $Tipo $Desejado.name
        if ($null -eq $atual) { throw "$Tipo $($Desejado.name) não apareceu depois do add" }
        return $atual
    }
    if ($Atualizar) {
        Write-Host "$Tipo $($Desejado.name): já existe, atualizando com o JSON"
        $novo = Set-Campos (Copy-Objeto $atual) $Desejado
        Send-Objeto 'update' $Tipo $novo
        if ($SoConferir) { return $novo }
        return Get-Objeto $Tipo $Desejado.name
    }
    Write-Host "$Tipo $($Desejado.name): já existe (use -Atualizar para aplicar o JSON)"
    return $atual
}

function Set-EnvValor([string]$Arquivo, [string]$Chave, [string]$Valor) {
    $linhas = @()
    if (Test-Path $Arquivo) { $linhas = @([IO.File]::ReadAllLines($Arquivo, [Text.Encoding]::UTF8)) }
    $achou = $false
    for ($i = 0; $i -lt $linhas.Count; $i++) {
        if ($linhas[$i] -match "^\s*$([Regex]::Escape($Chave))\s*=") { $linhas[$i] = "$Chave=$Valor"; $achou = $true }
    }
    if (-not $achou) { $linhas += "$Chave=$Valor" }
    [IO.File]::WriteAllLines($Arquivo, [string[]]$linhas, (New-Object Text.UTF8Encoding($false)))
}

# ---------------------------------------------------------------- execução

$appCfg = $cfg.applications.$Ambiente
if ($null -eq $appCfg) { throw "applications.$Ambiente não existe em $Config" }
$orgNome = $cfg.organization.name

Write-Host "Casdoor: $Endpoint | organization: $orgNome | application: $($appCfg.name) ($Ambiente)" -ForegroundColor Cyan

# 0) As credenciais têm acesso de admin? (get-organization devolve "Unauthorized operation" se não)
try { $null = Get-Objeto 'organization' $orgNome }
catch { throw "Credenciais sem acesso de admin no Casdoor ($($_.Exception.Message)). Use a app-built-in." }

# 1) Organization (defaultApplication é ajustada no fim, quando a application existir)
$orgDesejada = Copy-Objeto $cfg.organization
$orgDesejada | Add-Member -NotePropertyName createdTime -NotePropertyValue '' -Force
$org = Confirm-Objeto 'organization' $orgDesejada

# 2) Cert próprio (certificate/privateKey vazios => o Casdoor gera o par de chaves)
$certDesejado = Copy-Objeto $cfg.cert
$certDesejado | Add-Member -NotePropertyName createdTime -NotePropertyValue '' -Force
$certDesejado | Add-Member -NotePropertyName certificate -NotePropertyValue '' -Force
$certDesejado | Add-Member -NotePropertyName privateKey -NotePropertyValue '' -Force
# Nunca atualiza um cert que já existe: mandar as chaves vazias faria o Casdoor trocar a
# chave de assinatura e derrubar todas as sessões.
$cert = Get-Objeto 'cert' $certDesejado.name
if ($null -eq $cert) { $cert = Confirm-Objeto 'cert' $certDesejado }
else { Write-Host "cert $($certDesejado.name): já existe, mantido" }

# 3) Application do ambiente
$appDesejada = Set-Campos (Copy-Objeto $cfg.applicationDefaults) $appCfg
$appDesejada | Add-Member -NotePropertyName organization -NotePropertyValue $orgNome -Force
$appDesejada | Add-Member -NotePropertyName cert -NotePropertyValue $cfg.cert.name -Force
$appDesejada | Add-Member -NotePropertyName createdTime -NotePropertyValue '' -Force
$existente = Get-Objeto 'application' $appCfg.name
if ($null -eq $existente) {
    # vazio => o Casdoor gera (a web usa PKCE e não precisa dele)
    $appDesejada | Add-Member -NotePropertyName clientSecret -NotePropertyValue '' -Force
}
else {
    # Os provedores (Google, e-mail) são ligados depois da criação: -Atualizar não pode apagá-los.
    $appDesejada.PSObject.Properties.Remove('providers')
}
$app = Confirm-Objeto 'application' $appDesejada

# 3b) Login com Google
if ($google) {
    $provedor = [pscustomobject]@{
        owner = 'admin'; name = 'elifee-google'; displayName = 'elifee Google'; category = 'OAuth'; type = 'Google'
        clientId = $google.client_id; clientSecret = $google.client_secret
    }
    $atual = Get-Objeto 'provider' $provedor.name
    if ($null -eq $atual) { Send-Objeto 'add' 'provider' $provedor }
    else { Send-Objeto 'update' 'provider' (Set-Campos (Copy-Objeto $atual) $provedor) }

    $ligados = @($app.providers | Where-Object { $_ })
    if (-not ($ligados | Where-Object { $_.name -eq $provedor.name })) {
        $ligados += [pscustomobject]@{ owner = 'admin'; name = $provedor.name; canSignUp = $true; canSignIn = $true; canUnlink = $true; prompted = $false; rule = 'None' }
        $app = Copy-Objeto $app
        $app | Add-Member -NotePropertyName providers -NotePropertyValue $ligados -Force
        Send-Objeto 'update' 'application' $app
    }
}

# 4) Organization aponta pra application (tela de login/cadastro padrão da org)
if (-not $SoConferir -and $org.defaultApplication -ne $appCfg.name) {
    $org = Get-Objeto 'organization' $orgNome
    $org | Add-Member -NotePropertyName defaultApplication -NotePropertyValue $appCfg.name -Force
    Send-Objeto 'update' 'organization' $org
}

if ($SoConferir) { Write-Host 'Só conferência: nada foi criado.' -ForegroundColor Yellow; return }

if (-not $app.clientId) { throw "application $($appCfg.name) sem clientId no Casdoor" }

Write-Host ''
Write-Host "Pronto. organization=$orgNome application=$($appCfg.name) clientId=$($app.clientId) cert=$($cert.name)" -ForegroundColor Cyan
Write-Host "Login de teste: $Endpoint/login/$orgNome"
