$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$aiDir = Join-Path $root 'AIRecognize'
$venvDir = Join-Path $aiDir '.venv'
$venvPy = Join-Path $venvDir 'Scripts\python.exe'
$reqFile = Join-Path $aiDir 'requirements-lite.txt'

function Test-Python39([string]$exe) {
    if (-not $exe -or -not (Test-Path -LiteralPath $exe)) { return $false }
    $oldEap = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $output = & $exe -c "import sys; print(sys.version_info[0], sys.version_info[1])" 2>$null | Out-String
        if ($output -match '(\d+)\s+(\d+)') {
            return ([int]$Matches[1] -eq 3 -and [int]$Matches[2] -ge 9)
        }
    } catch {
    } finally {
        $ErrorActionPreference = $oldEap
    }
    return $false
}

function Find-Python39 {
    $candidates = New-Object System.Collections.Generic.List[string]
    if ($env:AIRECOGNIZE_PYTHON) { $candidates.Add($env:AIRECOGNIZE_PYTHON) }
    foreach ($name in @('python', 'python3')) {
        $cmd = Get-Command $name -ErrorAction SilentlyContinue
        if ($cmd) { $candidates.Add($cmd.Source) }
    }
    foreach ($base in @($env:LOCALAPPDATA, $env:ProgramFiles, ${env:ProgramFiles(x86)})) {
        if (-not $base) { continue }
        Get-ChildItem -Path (Join-Path $base 'Programs\Python\Python3*\python.exe') -ErrorAction SilentlyContinue | ForEach-Object { $candidates.Add($_.FullName) }
        Get-ChildItem -Path (Join-Path $base 'Python3*\python.exe') -ErrorAction SilentlyContinue | ForEach-Object { $candidates.Add($_.FullName) }
    }
    $seen = @{}
    foreach ($c in $candidates) {
        if (-not $c -or $seen.ContainsKey($c)) { continue }
        $seen[$c] = $true
        if (Test-Python39 $c) { return $c }
    }
    return $null
}

function Invoke-Checked([string]$exe, [string[]]$arguments, [string]$failMessage) {
    $oldEap = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        & $exe @arguments
        $code = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $oldEap
    }
    if ($code -ne 0) { throw "$failMessage (exit code $code)" }
}

try {
    if (-not (Test-Path -LiteralPath $venvPy)) {
        Write-Host '[ai] Looking for Python 3.9+ ...' -ForegroundColor Cyan
        $py = Find-Python39
        if (-not $py) {
            throw 'Python 3.9+ not found. Install Python 3.9-3.12 and ensure the python command works, or set AIRECOGNIZE_PYTHON to python.exe. (未找到可用的 Python 3.9+，可设置环境变量 AIRECOGNIZE_PYTHON)'
        }
        Write-Host "[ai] Python: $py" -ForegroundColor Green
        Write-Host '[ai] Creating .venv ...' -ForegroundColor Cyan
        Invoke-Checked $py @('-m', 'venv', $venvDir) 'Failed to create Python virtual environment.'
        if (-not (Test-Path -LiteralPath $venvPy)) { throw 'Virtual environment created but Scripts\python.exe is missing.' }
    }

    $env:PYTHONUTF8 = '1'
    $env:PYTHONIOENCODING = 'utf-8'

    $oldEap = $ErrorActionPreference
    $depsOk = $false
    try {
        $ErrorActionPreference = 'Continue'
        & $venvPy -c "import flask, numpy, pandas, sklearn, PIL" 2>$null
        $depsOk = ($LASTEXITCODE -eq 0)
    } catch {
        $depsOk = $false
    } finally {
        $ErrorActionPreference = $oldEap
    }

    if (-not $depsOk) {
        Write-Host '[ai] Installing lightweight dependencies (needs network on first run) ...' -ForegroundColor Yellow
        Invoke-Checked $venvPy @('-m', 'pip', 'install', '--disable-pip-version-check', '-r', $reqFile) 'pip install failed. Check network access or run pip manually with a mirror (-i https://pypi.tuna.tsinghua.edu.cn/simple).'
        $oldEap = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            & $venvPy -c "import flask, numpy, pandas, sklearn, PIL"
            $depsOk = ($LASTEXITCODE -eq 0)
        } catch {
            $depsOk = $false
        } finally {
            $ErrorActionPreference = $oldEap
        }
        if (-not $depsOk) { throw 'AI dependencies imported unsuccessfully after install.' }
    }
    Write-Host '[ai] Dependencies OK.' -ForegroundColor Green

    $env:AIRECOGNIZE_STUB_MODELS = '1'
    Write-Host '[ai] Starting AIRecognize in lightweight stub mode on http://127.0.0.1:5000 ...' -ForegroundColor Cyan
    Write-Host '[ai] Stub mode returns deterministic demo results; real model weights are not included in this package.' -ForegroundColor DarkGray
    Push-Location $aiDir
    try {
        $oldEap = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            & $venvPy main.py
            $code = $LASTEXITCODE
        } finally {
            $ErrorActionPreference = $oldEap
        }
        if ($code -ne 0) { throw "AIRecognize exited with code $code." }
    } finally { Pop-Location }
} catch {
    Write-Host ('[ai] ERROR: ' + $_.Exception.Message) -ForegroundColor Red
    if ($env:NO_PAUSE -ne '1') { Read-Host 'Press Enter to close this window' }
    exit 1
}