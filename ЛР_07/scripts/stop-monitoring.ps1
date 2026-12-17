param([string]$StateDir = (Join-Path $env:LOCALAPPDATA 'IPPRPO-Monitoring'))
$ErrorActionPreference = 'Stop'
$manifest = Join-Path $StateDir 'processes.json'
if (-not (Test-Path -LiteralPath $manifest)) { Write-Output 'No running stand recorded'; exit 0 }
foreach ($item in (Get-Content -LiteralPath $manifest -Raw | ConvertFrom-Json)) {
    $process = Get-Process -Id $item.Id -ErrorAction SilentlyContinue
    if ($process -and $process.StartTime.ToUniversalTime().ToString('o') -eq $item.StartTime) {
        Stop-Process -Id $process.Id
    }
}
Remove-Item -LiteralPath $manifest
Write-Output 'Stand stopped; data and logs retained'
