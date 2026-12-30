$ErrorActionPreference = 'Continue'
$backendPort = if ($env:BACKEND_PORT) { [int]$env:BACKEND_PORT } else { 8081 }
$backendTcpPort = if ($env:BACKEND_TCP_PORT) { [int]$env:BACKEND_TCP_PORT } else { 9099 }
$tcpClientPort = if ($env:TCP_CLIENT_PORT) { [int]$env:TCP_CLIENT_PORT } elseif ($env:PORT) { [int]$env:PORT } else { 3000 }
$webPort = if ($env:WEB_PORT) { [int]$env:WEB_PORT } else { 5180 }
$ports = @($backendPort, $backendTcpPort, 5000, $tcpClientPort, $webPort)
$ports = $ports | Select-Object -Unique
$allowed = @('java', 'javaw', 'node', 'python', 'pythonw')
$stopped = 0

foreach ($port in $ports) {
    $conns = @()
    try {
        $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    } catch {}
    if (-not $conns) { continue }
    $pids = $conns | Select-Object -ExpandProperty OwningProcess -Unique
    foreach ($ownerPid in $pids) {
        if (-not $ownerPid -or $ownerPid -eq $PID -or $ownerPid -eq 0) { continue }
        $proc = Get-Process -Id $ownerPid -ErrorAction SilentlyContinue
        if (-not $proc) { continue }
        $name = $proc.ProcessName.ToLower()
        if ($allowed -notcontains $name) {
            Write-Host "[stop] Port $port is used by $($proc.ProcessName) (PID $ownerPid), not a project runtime process. Skipped." -ForegroundColor Yellow
            continue
        }
        try {
            Stop-Process -Id $ownerPid -Force -ErrorAction Stop
            Write-Host "[stop] Stopped $($proc.ProcessName) (PID $ownerPid) on port $port." -ForegroundColor Green
            $stopped++
        } catch {
            Write-Host "[stop] Failed to stop PID ${ownerPid} on port ${port}: $($_.Exception.Message)" -ForegroundColor Red
        }
    }
}

if ($stopped -eq 0) {
    Write-Host '[stop] No project service processes were found on the configured ports.' -ForegroundColor Cyan
} else {
    Write-Host "[stop] Done. Stopped $stopped process(es)." -ForegroundColor Cyan
}
if ($env:NO_PAUSE -ne '1') { Read-Host 'Press Enter to close this window' }