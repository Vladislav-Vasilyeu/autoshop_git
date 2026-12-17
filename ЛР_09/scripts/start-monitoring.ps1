param(
    [string]$PrometheusHome = 'D:\Programs\prometheus-3.13.5.windows-amd64',
    [string]$GrafanaHome = 'D:\Programs\Grafana\grafana',
    [string]$StateDir = (Join-Path $env:LOCALAPPDATA 'IPPRPO-Monitoring')
)
$ErrorActionPreference = 'Stop'
$projectDir = Split-Path -Parent $PSScriptRoot
$state = [IO.Path]::GetFullPath($StateDir)
if (Test-Path -LiteralPath (Join-Path $state 'processes.json')) {
    throw 'This stand already has a process manifest. Stop it with stop-monitoring.ps1 first.'
}
foreach ($port in @(18081,19090,13000)) {
    if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) { throw "Port $port is already occupied" }
}
$ErrorActionPreference = 'Continue'
$javaInfo = (& java -XshowSettings:properties -version 2>&1 | Select-String '^\s*java.home = ').ToString()
$ErrorActionPreference = 'Stop'
$java = Join-Path (($javaInfo -split ' = ',2)[1].Trim()) 'bin\java.exe'
$prometheus = Join-Path $PrometheusHome 'prometheus.exe'
$grafana = Join-Path $GrafanaHome 'bin\grafana.exe'
$jar = Join-Path $projectDir 'target\application.jar'
foreach ($file in @($java,$prometheus,$grafana,$jar)) {
    if (-not (Test-Path -LiteralPath $file)) { throw "File not found: $file" }
}
New-Item -ItemType Directory -Path $state,(Join-Path $state 'provisioning\dashboards'),(Join-Path $state 'provisioning\datasources'),(Join-Path $state 'grafana-data'),(Join-Path $state 'grafana-logs'),(Join-Path $state 'grafana-plugins') -Force | Out-Null
$bundledProm = Join-Path $GrafanaHome 'data\plugins\prometheus'
$isolatedProm = Join-Path $state 'grafana-plugins\prometheus'
if ((Test-Path -LiteralPath $bundledProm) -and -not (Test-Path -LiteralPath $isolatedProm)) {
    Copy-Item -LiteralPath $bundledProm -Destination (Join-Path $state 'grafana-plugins') -Recurse
}
if (-not (Test-Path -LiteralPath (Join-Path $isolatedProm 'plugin.json'))) {
    Push-Location -LiteralPath $GrafanaHome
    try {
        & $grafana cli --pluginsDir (Join-Path $state 'grafana-plugins') plugins install prometheus 13.3.2
        if ($LASTEXITCODE -ne 0) { throw 'Cannot install the Prometheus datasource plugin' }
    } finally { Pop-Location }
}
$dashboards = Join-Path $projectDir 'monitoring\grafana\dashboards'
$provider = Get-Content -LiteralPath (Join-Path $projectDir 'monitoring\grafana\provisioning\dashboards\autoshop.yml') -Raw
$provider.Replace('DASHBOARD_PATH', ($dashboards.Replace('\','/'))) | Set-Content -LiteralPath (Join-Path $state 'provisioning\dashboards\autoshop.yml') -Encoding UTF8
Copy-Item -LiteralPath (Join-Path $projectDir 'monitoring\grafana\provisioning\datasources\prometheus.yml') -Destination (Join-Path $state 'provisioning\datasources') -Force
$ini = Join-Path $state 'grafana.ini'
@"
[server]
http_addr = 127.0.0.1
http_port = 13000
[auth.anonymous]
enabled = true
org_role = Viewer
[plugins]
preinstall_disabled = true
[analytics]
reporting_enabled = false
check_for_updates = false
"@ | Set-Content -LiteralPath $ini -Encoding UTF8
if (-not $env:APP_STATUS_KEY) { $env:APP_STATUS_KEY = [guid]::NewGuid().ToString('N') }
$oldAdmin = $env:GF_SECURITY_ADMIN_PASSWORD
$env:GF_SECURITY_ADMIN_PASSWORD = [guid]::NewGuid().ToString('N')
$processes = @()
try {
    $argsJava = @('-Dmetrics.port=18081', "-Dapp.config=`"$(Join-Path $projectDir 'config\dev.properties')`"", '-jar', "`"$jar`"", '--serve')
    $processes += Start-Process -FilePath $java -ArgumentList $argsJava -WorkingDirectory $projectDir -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $state 'application.out.log') -RedirectStandardError (Join-Path $state 'application.err.log')
    $argsProm = @("--config.file=`"$(Join-Path $projectDir 'monitoring\prometheus.yml')`"", "--storage.tsdb.path=`"$(Join-Path $state 'prometheus-data')`"", '--web.listen-address=127.0.0.1:19090')
    $processes += Start-Process -FilePath $prometheus -ArgumentList $argsProm -WorkingDirectory $PrometheusHome -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $state 'prometheus.out.log') -RedirectStandardError (Join-Path $state 'prometheus.err.log')
    $argsGraf = @('server', "--homepath=`"$GrafanaHome`"", "--config=`"$ini`"", "cfg:default.paths.data=`"$(Join-Path $state 'grafana-data')`"", "cfg:default.paths.logs=`"$(Join-Path $state 'grafana-logs')`"", "cfg:default.paths.plugins=`"$(Join-Path $state 'grafana-plugins')`"", "cfg:default.paths.provisioning=`"$(Join-Path $state 'provisioning')`"")
    $processes += Start-Process -FilePath $grafana -ArgumentList $argsGraf -WorkingDirectory $GrafanaHome -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $state 'grafana.out.log') -RedirectStandardError (Join-Path $state 'grafana.err.log')
    $processes | ForEach-Object { [pscustomobject]@{Id=$_.Id; StartTime=$_.StartTime.ToUniversalTime().ToString('o')} } | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $state 'processes.json') -Encoding UTF8
    $deadline = (Get-Date).AddSeconds(30)
    $ready = $false
    while ((Get-Date) -lt $deadline) {
        if (@($processes | Where-Object { $_.HasExited }).Count -gt 0) { throw 'A stand process exited; check the logs in StateDir' }
        try {
            $null = Invoke-WebRequest 'http://127.0.0.1:18081/metrics' -UseBasicParsing -TimeoutSec 2
            $null = Invoke-WebRequest 'http://127.0.0.1:19090/-/ready' -UseBasicParsing -TimeoutSec 2
            $health = Invoke-RestMethod 'http://127.0.0.1:13000/api/datasources/uid/autoshop-prometheus/health' -TimeoutSec 2
            if ($health.status -eq 'OK') { $ready=$true; break }
        } catch { Start-Sleep -Seconds 1 }
    }
    if (-not $ready) { throw 'Stand readiness failed; check application, Prometheus and Grafana logs' }
    Write-Output "Stand started; manifest: $state\processes.json"
    Write-Output 'Metrics: http://127.0.0.1:18081/metrics'
    Write-Output 'Prometheus: http://127.0.0.1:19090'
    Write-Output 'Grafana: http://127.0.0.1:13000'
} catch {
    foreach ($process in $processes) { if (-not $process.HasExited) { Stop-Process -Id $process.Id } }
    if (Test-Path -LiteralPath (Join-Path $state 'processes.json')) { Remove-Item -LiteralPath (Join-Path $state 'processes.json') }
    throw
} finally {
    $env:GF_SECURITY_ADMIN_PASSWORD = $oldAdmin
}
