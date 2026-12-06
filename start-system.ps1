$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$backend = Join-Path $root 'backend'
$frontend = Join-Path $root 'frontend'

function Assert-FreePort([int]$Port) {
    $listener = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    if ($listener) {
        $owners = ($listener.OwningProcess | Sort-Object -Unique) -join ', '
        throw "Port $Port is already in use (PID $owners). Close the owning service if appropriate and try again."
    }
}

function Test-Descendant([int]$ProcessId, [int]$ParentId) {
    while ($ProcessId -gt 0) {
        if ($ProcessId -eq $ParentId) { return $true }
        $entry = Get-CimInstance Win32_Process -Filter "ProcessId=$ProcessId"
        if (!$entry -or $entry.ParentProcessId -eq $ProcessId) { break }
        $ProcessId = $entry.ParentProcessId
    }
    return $false
}

function Wait-Healthy([int]$Port, [Diagnostics.Process]$Launcher, [int]$Seconds) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    do {
        if ($Launcher.HasExited) { throw "The console for port $Port closed before the service became healthy." }
        $health = $null
        try {
            $response = Invoke-WebRequest -UseBasicParsing -Uri "http://127.0.0.1:$Port/api/health" -TimeoutSec 3
            $health = [Text.Encoding]::UTF8.GetString($response.RawContentStream.ToArray()) | ConvertFrom-Json
        } catch {
            Start-Sleep -Seconds 1
        }
        if ($health.status -ceq 'UP' -and $health.database -ceq 'MySQL 已连接') {
            $listeners = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
            foreach ($listener in $listeners) {
                if (Test-Descendant $listener.OwningProcess $Launcher.Id) { return }
            }
            throw "Port $Port became healthy, but its listener was not started by this launcher."
        }
        if ($health) { Start-Sleep -Seconds 1 }
    } while ((Get-Date) -lt $deadline)
    throw "Health check timed out on port $Port. Check the corresponding console and local database configuration."
}

try {
    Assert-FreePort 8080
    Assert-FreePort 5173

    $jdk = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\javac.exe' } else { (Get-Command javac.exe).Source }
    if (!(Test-Path -LiteralPath $jdk -PathType Leaf)) { throw 'Configure the installed JDK in this terminal before starting.' }
    $null = Get-Command node.exe, npm.cmd
    if (!(Test-Path -LiteralPath (Join-Path $backend 'mvnw.cmd') -PathType Leaf)) { throw 'Maven Wrapper is missing.' }
    if (!(Test-Path -LiteralPath (Join-Path $frontend 'node_modules\vite\bin\vite.js') -PathType Leaf)) {
        throw 'Install frontend dependencies first. Run npm.cmd ci in the frontend folder.'
    }
    if ((Get-Service -Name MySQL80).Status -ne 'Running') { throw 'Start the MySQL80 service before running the project.' }
    $client = [Net.Sockets.TcpClient]::new()
    try { $client.Connect('127.0.0.1', 3306) }
    finally { $client.Dispose() }
    if (!(Test-Path -LiteralPath (Join-Path $backend 'application-local.properties')) -and !$env:DB_PASSWORD) {
        throw 'Configure the backend database credentials locally. See the README.'
    }

    Write-Host 'Starting Spring Boot. The backend console shows build and startup logs.'
    $server = Start-Process -FilePath $env:ComSpec -ArgumentList '/D', '/K', 'title Inventory Backend && call mvnw.cmd spring-boot:run' -WorkingDirectory $backend -PassThru
    Wait-Healthy 8080 $server 180

    Assert-FreePort 5173
    $env:INVENTORY_API_TARGET = 'http://127.0.0.1:8080'
    Write-Host 'Starting Vue. The frontend console shows Vite logs.'
    $web = Start-Process -FilePath $env:ComSpec -ArgumentList '/D', '/K', 'title Inventory Frontend && call npm.cmd run dev' -WorkingDirectory $frontend -PassThru
    Wait-Healthy 5173 $web 45
    Write-Host 'System: http://localhost:5173'
    Write-Host 'Use Ctrl+C in the two service consoles to stop them. MySQL80 remains running.'
} catch {
    Write-Error -Message $_.Exception.Message -ErrorAction Continue
    exit 1
}
