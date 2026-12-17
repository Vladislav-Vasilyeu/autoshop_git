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
    Write-Output "Stand started; manifest: $state\processes.json"
    Write-Output 'Metrics: http://127.0.0.1:18081/metrics'
    Write-Output 'Prometheus: http://127.0.0.1:19090'
    Write-Output 'Grafana: http://127.0.0.1:13000'
} catch {
    foreach ($process in $processes) { if (-not $process.HasExited) { Stop-Process -Id $process.Id } }
    throw
} finally {
    $env:GF_SECURITY_ADMIN_PASSWORD = $oldAdmin
}
