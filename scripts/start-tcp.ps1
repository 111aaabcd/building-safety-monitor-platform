$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$tcpDir = Join-Path $root 'tcpClient'

function Find-Node {
    if ($env:NODE_EXE -and (Test-Path -LiteralPath $env:NODE_EXE)) { return $env:NODE_EXE }
    $bundled = Join-Path $root 'runtime\node\node.exe'
    if (Test-Path -LiteralPath $bundled) { return $bundled }
    $cmd = Get-Command node -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    return $null
}

try {
    $node = Find-Node
    if (-not $node) {
        throw 'Node.js not found. Please install Node.js 18+ first. (未找到 Node.js 18+，请先安装，或确认 runtime\node\node.exe 存在)'
    }
    $nodeVersion = (& $node -v) -replace '^v', ''
    Write-Host "[tcpClient] Node.js: $node (v$nodeVersion)" -ForegroundColor Green

    if (-not (Test-Path -LiteralPath (Join-Path $tcpDir 'node_modules'))) {
        $npmCmd = Get-Command npm.cmd -ErrorAction SilentlyContinue
        if (-not $npmCmd) { $npmCmd = Get-Command npm -ErrorAction SilentlyContinue }
        if (-not $npmCmd) { throw 'node_modules missing and npm not found. Please install Node.js 18+ with npm.' }
        Write-Host '[tcpClient] node_modules missing. Running npm install --omit=dev ...' -ForegroundColor Yellow
        Push-Location $tcpDir
        try {
            $oldEap = $ErrorActionPreference
            try {
                $ErrorActionPreference = 'Continue'
                & $npmCmd.Source install --omit=dev --no-audit --no-fund
                $code = $LASTEXITCODE
            } finally {
                $ErrorActionPreference = $oldEap
            }
            if ($code -ne 0) { throw 'npm install failed. Please check network access.' }
        } finally { Pop-Location }
    }

    $tcpClientPort = if ($env:TCP_CLIENT_PORT) { $env:TCP_CLIENT_PORT } elseif ($env:PORT) { $env:PORT } else { '3000' }
    $env:PORT = $tcpClientPort
    if (-not $env:TCP_SERVER_HOST) { $env:TCP_SERVER_HOST = '127.0.0.1' }
    if (-not $env:TCP_SERVER_PORT) {
        if ($env:BACKEND_TCP_PORT) { $env:TCP_SERVER_PORT = $env:BACKEND_TCP_PORT } else { $env:TCP_SERVER_PORT = '9099' }
    }
    if (-not $env:TCP_FRAMING) { $env:TCP_FRAMING = 'newline' }

    Write-Host "[tcpClient] UI: http://127.0.0.1:$tcpClientPort" -ForegroundColor Cyan
    Write-Host "[tcpClient] Target backend TCP: $($env:TCP_SERVER_HOST):$($env:TCP_SERVER_PORT), framing=$($env:TCP_FRAMING)" -ForegroundColor Cyan
    Write-Host '[tcpClient] Click a device on the page to connect and send simulated data.' -ForegroundColor DarkGray
    Push-Location $tcpDir
    try {
        $oldEap = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            & $node server.js
            $code = $LASTEXITCODE
        } finally {
            $ErrorActionPreference = $oldEap
        }
        if ($code -ne 0) { throw "tcpClient exited with code $code." }
    } finally { Pop-Location }
} catch {
    Write-Host ('[tcpClient] ERROR: ' + $_.Exception.Message) -ForegroundColor Red
    if ($env:NO_PAUSE -ne '1') { Read-Host 'Press Enter to close this window' }
    exit 1
}