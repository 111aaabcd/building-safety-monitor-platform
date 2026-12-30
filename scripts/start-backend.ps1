$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$backendDir = Join-Path $root 'backend'
$backendPort = if ($env:BACKEND_PORT) { $env:BACKEND_PORT } else { '8081' }
$tcpPort = if ($env:BACKEND_TCP_PORT) { $env:BACKEND_TCP_PORT } else { '9099' }

function Get-JavaMajor([string]$exe) {
    $oldEap = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $output = & $exe -version 2>&1 | Out-String
        if ($output -match 'version\s+"(\d+)(?:\.(\d+))?') {
            $major = [int]$Matches[1]
            if ($major -eq 1) { return [int]$Matches[2] }
            return $major
        }
    } catch {
    } finally {
        $ErrorActionPreference = $oldEap
    }
    return 0
}

function Find-Java17 {
    $candidates = New-Object System.Collections.Generic.List[string]
    if ($env:JAVA_HOME) { $candidates.Add((Join-Path $env:JAVA_HOME 'bin\java.exe')) }
    $cmd = Get-Command java -ErrorAction SilentlyContinue
    if ($cmd) { $candidates.Add($cmd.Source) }
    $patterns = @(
        (Join-Path $root 'runtime\jdk17\bin\java.exe'),
        (Join-Path $root 'runtime\jdk*\bin\java.exe'),
        (Join-Path $env:ProgramFiles 'Java\jdk-17*\bin\java.exe'),
        (Join-Path $env:ProgramFiles 'Eclipse Adoptium\jdk-17*\bin\java.exe'),
        (Join-Path $env:ProgramFiles 'Microsoft\jdk-17*\bin\java.exe'),
        (Join-Path $env:ProgramFiles 'Zulu\zulu-17\bin\java.exe'),
        (Join-Path $env:ProgramFiles 'BellSoft\LibericaJDK-17\bin\java.exe'),
        (Join-Path $env:ProgramFiles 'Amazon Corretto\jdk17*\bin\java.exe'),
        'D:\jdk17*\bin\java.exe',
        'D:\Java\jdk-17*\bin\java.exe',
        'C:\jdk-17*\bin\java.exe',
        (Join-Path $env:LOCALAPPDATA 'Programs\Eclipse Adoptium\jdk-17*\bin\java.exe')
    )
    foreach ($p in $patterns) {
        Get-ChildItem -Path $p -ErrorAction SilentlyContinue | ForEach-Object { $candidates.Add($_.FullName) }
    }
    $seen = @{}
    foreach ($c in $candidates) {
        if (-not $c) { continue }
        if ($seen.ContainsKey($c)) { continue }
        $seen[$c] = $true
        if (Test-Path -LiteralPath $c) {
            $major = Get-JavaMajor $c
            if ($major -ge 17) { return $c }
        }
    }
    return $null
}

try {
    Write-Host '[backend] Looking for Java 17+ ...' -ForegroundColor Cyan
    $java = Find-Java17
    if (-not $java) {
        throw 'Java 17+ not found. Please install JDK 17 and set JAVA_HOME, then rerun. (当前默认 java 可能仍是 Java 8，请安装 JDK 17 并配置 JAVA_HOME)'
    }
    Write-Host "[backend] Java: $java" -ForegroundColor Green

    $jar = Join-Path $backendDir 'release\safety-taskbook-1.0.0.jar'
    if (-not (Test-Path -LiteralPath $jar)) {
        $found = Get-ChildItem -Path (Join-Path $backendDir 'release') -Filter '*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($found) { $jar = $found.FullName }
    }
    if (-not (Test-Path -LiteralPath $jar)) {
        $mvn = Get-Command mvn.cmd -ErrorAction SilentlyContinue
        if (-not $mvn) { $mvn = Get-Command mvn -ErrorAction SilentlyContinue }
        if (-not $mvn) {
            throw 'backend/release/safety-taskbook-1.0.0.jar not found and Maven is unavailable. 请确认源码包完整，或安装 Maven 后重新构建。'
        }
        Write-Host '[backend] JAR not found. Building with Maven (skip tests) ...' -ForegroundColor Yellow
        Push-Location $backendDir
        try { & $mvn.Source -q -DskipTests package; if ($LASTEXITCODE -ne 0) { throw 'Maven build failed.' } } finally { Pop-Location }
        $jar = Join-Path $backendDir 'target\safety-taskbook-1.0.0.jar'
        if (-not (Test-Path -LiteralPath $jar)) { throw 'Maven build finished but target/safety-taskbook-1.0.0.jar is missing.' }
    }

    Write-Host "[backend] Starting on HTTP $backendPort, TCP $tcpPort ..." -ForegroundColor Cyan
    Push-Location $backendDir
    try {
        $oldEap = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            & $java '-Dfile.encoding=UTF-8' -jar $jar "--server.port=$backendPort" "--app.tcp.port=$tcpPort"
            $code = $LASTEXITCODE
        } finally {
            $ErrorActionPreference = $oldEap
        }
        if ($code -ne 0) { throw "Backend exited with code $code." }
    } finally { Pop-Location }
} catch {
    Write-Host ('[backend] ERROR: ' + $_.Exception.Message) -ForegroundColor Red
    if ($env:NO_PAUSE -ne '1') { Read-Host 'Press Enter to close this window' }
    exit 1
}