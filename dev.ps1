<#
.SYNOPSIS
  Sobe e derruba o ambiente local do elifee (Postgres, S3 local, API Quarkus e web React).

.EXAMPLE
  .\dev.ps1            # o mesmo que "up"
  .\dev.ps1 up         # Postgres + S3 local (LocalStack) + API + web (API e web abrem em janelas próprias)
  .\dev.ps1 status     # o que está rodando
  .\dev.ps1 down       # para API, web, Postgres e S3 local (os dados ficam guardados)
  .\dev.ps1 reset-db   # para tudo e APAGA o banco local (volume do Docker)
  .\dev.ps1 test       # roda os testes da API
#>
param(
    [ValidateSet("up", "down", "status", "reset-db", "test")]
    [string]$Comando = "up"
)

$ErrorActionPreference = "Stop"
$Raiz = $PSScriptRoot
$Compose = Join-Path $Raiz "infra\docker-compose.yml"
$PortaDb = 5434
$PortaApi = 8085
$PortaWeb = 5175

function Write-Passo($msg) { Write-Host "`n> $msg" -ForegroundColor Magenta }
function Write-Ok($msg) { Write-Host "  ok  $msg" -ForegroundColor Green }
function Write-Aviso($msg) { Write-Host "  !!  $msg" -ForegroundColor Yellow }

function Test-Porta([int]$porta) {
    $c = Get-NetTCPConnection -LocalPort $porta -State Listen -ErrorAction SilentlyContinue
    return $null -ne $c
}

function Wait-Url([string]$url, [int]$segundos, [string]$nome) {
    $fim = (Get-Date).AddSeconds($segundos)
    while ((Get-Date) -lt $fim) {
        try {
            $r = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3
            if ($r.StatusCode -lt 500) { Write-Ok "$nome respondendo em $url"; return $true }
        } catch { }
        Start-Sleep -Seconds 2
    }
    Write-Aviso "$nome não respondeu em ${segundos}s. Veja a janela dele."
    return $false
}

function Find-Jdk21 {
    # Usa o JAVA_HOME se for um JDK 21+; senão procura nos lugares comuns.
    $candidatos = @()
    if ($env:JAVA_HOME) { $candidatos += $env:JAVA_HOME }
    foreach ($base in @("$env:USERPROFILE\.jdks", "$env:ProgramFiles\Java", "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Microsoft")) {
        if (Test-Path $base) {
            $candidatos += Get-ChildItem $base -Directory | Sort-Object Name -Descending | ForEach-Object { $_.FullName }
        }
    }
    foreach ($dir in $candidatos) {
        $release = Join-Path $dir "release"
        if ((Test-Path (Join-Path $dir "bin\java.exe")) -and (Test-Path $release)) {
            $linha = Select-String -Path $release -Pattern 'JAVA_VERSION="(\d+)' | Select-Object -First 1
            if ($linha) {
                $maior = [int]$linha.Matches[0].Groups[1].Value
                if ($maior -ge 21) { return $dir }
            }
        }
    }
    throw "Nenhum JDK 21+ encontrado. Instale um JDK 21 ou defina JAVA_HOME."
}

function Stop-Porta([int]$porta, [string]$nome) {
    $conns = Get-NetTCPConnection -LocalPort $porta -State Listen -ErrorAction SilentlyContinue
    if (-not $conns) { Write-Ok "$nome já estava parado"; return }
    foreach ($procId in ($conns | Select-Object -ExpandProperty OwningProcess -Unique)) {
        # Para a árvore toda (gradle/quarkus ou node/vite) que segura a porta.
        & taskkill /PID $procId /T /F | Out-Null
    }
    Write-Ok "$nome parado (porta $porta)"
}

function Assert-Docker {
    docker info --format "{{.ServerVersion}}" *> $null
    if ($LASTEXITCODE -ne 0) { throw "O Docker não está rodando. Abra o Docker Desktop e tente de novo." }
}

function Start-Db {
    Write-Passo "Postgres (porta $PortaDb) e S3 local das fotos (porta 4567)"
    Assert-Docker
    docker compose -f $Compose up -d --wait
    if ($LASTEXITCODE -ne 0) { throw "Falha ao subir o Postgres ou o S3 local." }
    Write-Ok "Postgres e S3 local prontos"
}

function Start-Api {
    Write-Passo "API Quarkus (porta $PortaApi)"
    if (Test-Porta $PortaApi) { Write-Ok "API já está rodando"; return }
    $jdk = Find-Jdk21
    Write-Ok "JDK: $jdk"
    $cmd = "`$host.UI.RawUI.WindowTitle = 'elifee API'; `$env:JAVA_HOME = '$jdk'; Set-Location '$Raiz\api'; .\gradlew.bat quarkusDev"
    Start-Process powershell -ArgumentList "-NoExit", "-Command", $cmd | Out-Null
    Write-Ok "Abrindo em outra janela (a primeira vez demora para baixar dependências)"
}

function Start-Web {
    Write-Passo "Web React (porta $PortaWeb)"
    if (Test-Porta $PortaWeb) { Write-Ok "Web já está rodando"; return }
    if (-not (Test-Path "$Raiz\web\node_modules")) {
        Write-Ok "Instalando dependências da web (npm install)"
        Push-Location "$Raiz\web"
        try { npm install --no-fund --no-audit } finally { Pop-Location }
    }
    $cmd = "`$host.UI.RawUI.WindowTitle = 'elifee Web'; Set-Location '$Raiz\web'; npm run dev"
    Start-Process powershell -ArgumentList "-NoExit", "-Command", $cmd | Out-Null
    Write-Ok "Abrindo em outra janela"
}

function Show-Status {
    Write-Passo "Status"
    $itens = @(
        @{ Nome = "Postgres"; Porta = $PortaDb; Url = ""; Container = "elife-postgres" },
        @{ Nome = "S3 local"; Porta = 4567; Url = "bucket elife-fotos"; Container = "elife-localstack" },
        @{ Nome = "API"; Porta = $PortaApi; Url = "http://localhost:$PortaApi/q/swagger-ui" },
        @{ Nome = "Web"; Porta = $PortaWeb; Url = "http://localhost:$PortaWeb" }
    )
    foreach ($i in $itens) {
        if ($i.Container) {
            # O proxy do Docker Desktop pode segurar a porta; o estado do container é a fonte certa.
            $rodando = (docker inspect -f "{{.State.Running}}" $i.Container 2>$null) -eq "true"
        } else {
            $rodando = Test-Porta $i.Porta
        }
        if ($rodando) {
            Write-Host ("  {0,-9} rodando  porta {1}  {2}" -f $i.Nome, $i.Porta, $i.Url) -ForegroundColor Green
        } else {
            Write-Host ("  {0,-9} parado" -f $i.Nome) -ForegroundColor DarkGray
        }
    }
}

switch ($Comando) {
    "up" {
        Start-Db
        Start-Api
        Start-Web
        Write-Passo "Aguardando os serviços"
        $apiOk = Wait-Url "http://localhost:$PortaApi/q/health/ready" 240 "API"
        $webOk = Wait-Url "http://localhost:$PortaWeb" 60 "Web"
        Show-Status
        if ($apiOk -and $webOk) {
            Start-Process "http://localhost:$PortaWeb"
            Write-Host "`nPronto. Crie uma conta ou use uma conta de demonstração na tela de entrada." -ForegroundColor Magenta
        }
    }
    "down" {
        Write-Passo "Parando"
        Stop-Porta $PortaWeb "Web"
        Stop-Porta $PortaApi "API"
        docker compose -f $Compose stop
        Write-Ok "Postgres e S3 local parados (dados mantidos)"
    }
    "reset-db" {
        Write-Passo "Apagando o banco local"
        Stop-Porta $PortaApi "API"
        docker compose -f $Compose down -v
        Write-Ok "Banco apagado. Rode .\dev.ps1 up para recriar (o salão demo volta sozinho)."
    }
    "status" { Show-Status }
    "test" {
        $env:JAVA_HOME = Find-Jdk21
        Assert-Docker
        Push-Location "$Raiz\api"
        try { .\gradlew.bat test --console=plain } finally { Pop-Location }
    }
}
