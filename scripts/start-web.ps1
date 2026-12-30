$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$webDir = Join-Path $root 'SafetyMonitorVue'
$webPort = if ($env:WEB_PORT) { $env:WEB_PORT } else { '5180' }
$env:WEB_PORT = $webPort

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
    Write-Host "[web] Node.js: $node (v$nodeVersion)" -ForegroundColor Green
    $distIndex = Join-Path $webDir 'dist\index.html'

    if (Test-Path -LiteralPath $distIndex) {
        Write-Host "[web] Serving prebuilt dist with zero-dependency Node server at http://127.0.0.1:$webPort/login" -ForegroundColor Cyan
        Write-Host '[web] Default frontend mode is Mock data (no backend API calls required for the main demo).' -ForegroundColor DarkGray
        Push-Location $webDir
        try {
            $oldEap = $ErrorActionPreference
            try {
                $ErrorActionPreference = 'Continue'
                & $node 'tools\serve-dist.cjs'
                $code = $LASTEXITCODE
            } finally {
                $ErrorActionPreference = $oldEap
            }
            if ($code -ne 0) { throw "Frontend static server exited with code $code." }
        } finally { Pop-Location }
    } else {
        Write-Host '[web] dist not found. Falling back to Vite dev server (requires npm install).' -ForegroundColor Yellow
        if (-not (Test-Path -LiteralPath (Join-Path $webDir 'node_modules'))) {
            $npmCmd = Get-Command npm.cmd -ErrorAction SilentlyContinue
            if (-not $npmCmd) { $npmCmd = Get-Command npm -ErrorAction SilentlyContinue }
            if (-not $npmCmd) { throw 'node_modules missing and npm not found.' }
            Push-Location $webDir
            try {
                $oldEap = $ErrorActionPreference
                try {
                    $ErrorActionPreference = 'Continue'
                    & $npmCmd.Source install --no-audit --no-fund
                    $code = $LASTEXITCODE
                } finally {
                    $ErrorActionPreference = $oldEap
                }
                if ($code -ne 0) { throw 'npm install failed.' }
            } finally { Pop-Location }
        }
        $npm2 = Get-Command npm.cmd -ErrorAction SilentlyContinue
        if (-not $npm2) { $npm2 = Get-Command npm -ErrorAction SilentlyContinue }
        if (-not $npm2) { throw 'npm not found. Install Node.js 18+ with npm to run Vite dev server.' }
        Push-Location $webDir
        try {
            $oldEap = $ErrorActionPreference
            try {
                $ErrorActionPreference = 'Continue'
                & $npm2.Source run dev -- --host 127.0.0.1 --port $webPort
                $code = $LASTEXITCODE
            } finally {
                $ErrorActionPreference = $oldEap
            }
            if ($code -ne 0) { throw "Vite dev server exited with code $code." }
        } finally { Pop-Location }
    }
} catch {
    Write-Host ('[web] ERROR: ' + $_.Exception.Message) -ForegroundColor Red
    if ($env:NO_PAUSE -ne '1') { Read-Host 'Press Enter to close this window' }
    exit 1
}