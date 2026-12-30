$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
Write-Host '=== Environment Check ===' -ForegroundColor Cyan
foreach ($name in @('java', 'node', 'npm', 'python')) {
    $cmd = Get-Command $name -ErrorAction SilentlyContinue
    if ($cmd) { Write-Host ("[ok] {0}: {1}" -f $name, $cmd.Source) } else { Write-Host ("[missing] {0}" -f $name) -ForegroundColor Yellow }
}
if ($env:JAVA_HOME) { Write-Host "[info] JAVA_HOME=$($env:JAVA_HOME)" }
$jar = Join-Path $root 'backend\release\safety-taskbook-1.0.0.jar'
$dist = Join-Path $root 'SafetyMonitorVue\dist\index.html'
$tcpModules = Join-Path $root 'tcpClient\node_modules'
$aiReq = Join-Path $root 'AIRecognize\requirements-lite.txt'
Write-Host ("[file] backend JAR: " + (Test-Path -LiteralPath $jar))
Write-Host ("[file] frontend dist: " + (Test-Path -LiteralPath $dist))
Write-Host ("[dir ] tcpClient node_modules: " + (Test-Path -LiteralPath $tcpModules))
Write-Host ("[file] AIRecognize requirements-lite.txt: " + (Test-Path -LiteralPath $aiReq))
foreach ($port in @(8081, 9099, 5000, 3000, 5180)) {
    $used = $false
    try { $used = [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) } catch {}
    if ($used) { Write-Host ("[port] {0} in use" -f $port) -ForegroundColor Yellow } else { Write-Host ("[port] {0} free" -f $port) }
}