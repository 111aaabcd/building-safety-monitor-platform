param(
    [switch]$NoPause,
    [switch]$NoBrowser
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot

if (-not $env:BACKEND_PORT) { $env:BACKEND_PORT = '8081' }
if (-not $env:BACKEND_TCP_PORT) { $env:BACKEND_TCP_PORT = '9099' }
if (-not $env:TCP_CLIENT_PORT) { $env:TCP_CLIENT_PORT = '3000' }
if (-not $env:WEB_PORT) { $env:WEB_PORT = '5180' }
if (-not $env:TCP_SERVER_HOST) { $env:TCP_SERVER_HOST = '127.0.0.1' }
if (-not $env:TCP_SERVER_PORT) { $env:TCP_SERVER_PORT = $env:BACKEND_TCP_PORT }
if (-not $env:TCP_FRAMING) { $env:TCP_FRAMING = 'newline' }
if ($NoPause) { $env:NO_PAUSE = '1' }

function Test-PortListening([int]$port) {
    try {
        $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
        return [bool]$conn
    } catch { return $false }
}

function Start-PowerShellWindow([string]$scriptPath) {
    $argLine = '-NoProfile -ExecutionPolicy Bypass -File "' + $scriptPath + '"'
    Start-Process -FilePath 'powershell.exe' -ArgumentList $argLine -WorkingDirectory $root | Out-Null
}

try {
    $requiredPorts = @(
        [int]$env:BACKEND_PORT,
        [int]$env:BACKEND_TCP_PORT,
        [int]$env:TCP_CLIENT_PORT,
        [int]$env:WEB_PORT,
        5000
    ) | Select-Object -Unique
    $busy = @()
    foreach ($port in $requiredPorts) {
        if (Test-PortListening $port) { $busy += $port }
    }
    if ($busy.Count -gt 0) {
        throw ("Port(s) already in use: " + ($busy -join ', ') + ". Run stop-all.bat first, or change BACKEND_PORT / BACKEND_TCP_PORT / TCP_CLIENT_PORT / WEB_PORT. (端口被占用，请先运行一键停止，或改用其他端口)")
    }

    Write-Host '============================================================' -ForegroundColor DarkCyan
    Write-Host '  Building Safety Intelligent Monitoring Platform - Launcher' -ForegroundColor Cyan
    Write-Host '============================================================' -ForegroundColor DarkCyan
    Write-Host "[1/4] Starting backend (HTTP $($env:BACKEND_PORT), TCP $($env:BACKEND_TCP_PORT)) ..." -ForegroundColor Cyan
    Start-PowerShellWindow (Join-Path $PSScriptRoot 'start-backend.ps1')

    $healthUrl = "http://127.0.0.1:$($env:BACKEND_PORT)/api/health"
    $healthy = $false
    for ($i = 0; $i -lt 90; $i++) {
        Start-Sleep -Seconds 1
        try {
            $resp = Invoke-RestMethod -Uri $healthUrl -TimeoutSec 2
            if ($null -ne $resp) { $healthy = $true; break }
        } catch {}
    }
    if (-not $healthy) {
        throw "Backend did not become healthy at $healthUrl within 90 seconds. Check the backend window for errors. (后端未就绪，请查看后端窗口日志)"
    }
    Write-Host '[backend] Health check passed.' -ForegroundColor Green

    Write-Host '[2/4] Starting AIRecognize (stub mode, port 5000) ...' -ForegroundColor Cyan
    Start-PowerShellWindow (Join-Path $PSScriptRoot 'start-ai.ps1')

    Write-Host "[3/4] Starting tcpClient (UI port $($env:TCP_CLIENT_PORT)) ..." -ForegroundColor Cyan
    Start-PowerShellWindow (Join-Path $PSScriptRoot 'start-tcp.ps1')

    Write-Host "[4/4] Starting frontend (port $($env:WEB_PORT)) ..." -ForegroundColor Cyan
    Start-PowerShellWindow (Join-Path $PSScriptRoot 'start-web.ps1')

    Start-Sleep -Seconds 3
    if (-not $NoBrowser) {
        try { Start-Process "http://127.0.0.1:$($env:WEB_PORT)/login" | Out-Null } catch {}
    }

    Write-Host ''
    Write-Host 'All services have been launched.' -ForegroundColor Green
    Write-Host "  Frontend (Mock data by default): http://127.0.0.1:$($env:WEB_PORT)/login   login: admin / qst123456" -ForegroundColor White
    Write-Host "  Backend API / health:            http://127.0.0.1:$($env:BACKEND_PORT)/api/health   login: admin / admin123" -ForegroundColor White
    Write-Host "  AIRecognize (stub):              http://127.0.0.1:5000/health" -ForegroundColor White
    Write-Host "  tcpClient UI:                    http://127.0.0.1:$($env:TCP_CLIENT_PORT)/" -ForegroundColor White
    Write-Host '  Stop everything: double-click 一键停止.bat (or run scripts\stop-all.ps1)' -ForegroundColor Yellow
    Write-Host ''
} catch {
    Write-Host ('[start-all] ERROR: ' + $_.Exception.Message) -ForegroundColor Red
    if (-not $NoPause) { Read-Host 'Press Enter to close this window' }
    exit 1
}
if (-not $NoPause) { Read-Host 'Press Enter to close this window (services keep running in their own windows)' }