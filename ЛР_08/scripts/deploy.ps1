param(
    [ValidateSet('Deploy','Verify','Rollback')][string]$Action = 'Deploy',
    [ValidateSet('dev','test')][string]$Environment = 'dev',
    [Parameter(Mandatory=$true)][string]$DeployDir,
    [switch]$SimulateBadConfig
)
$ErrorActionPreference = 'Stop'
$projectDir = Split-Path -Parent $PSScriptRoot
$resolvedDeploy = [IO.Path]::GetFullPath($DeployDir)
$resolvedProject = [IO.Path]::GetFullPath($projectDir).TrimEnd('\') + '\'
if ($resolvedDeploy.StartsWith($resolvedProject, [StringComparison]::OrdinalIgnoreCase)) {
    throw 'DeployDir must be outside the source project'
}
$jar = Join-Path $resolvedDeploy 'application.jar'
$configDir = Join-Path $resolvedDeploy 'config'
$statePath = Join-Path $resolvedDeploy 'transaction.json'

function File-Sha256([string]$Path) {
    $hash = [Security.Cryptography.SHA256]::Create()
    $stream = [IO.File]::OpenRead($Path)
    try { return ([BitConverter]::ToString($hash.ComputeHash($stream))).Replace('-', '') }
    finally { $stream.Dispose(); $hash.Dispose() }
}

function Restore-Previous {
    if (-not (Test-Path -LiteralPath $statePath)) { throw 'No deployment transaction to roll back' }
    $state = Get-Content -LiteralPath $statePath -Raw | ConvertFrom-Json
    if ($state.Status -eq 'rolled-back') { return }
    foreach ($relative in @('application.jar','config\dev.properties','config\test.properties')) {
        $previous = Join-Path $state.Snapshot $relative
        $current = Join-Path $resolvedDeploy $relative
        if (Test-Path -LiteralPath $previous) {
            Copy-Item -LiteralPath $previous -Destination $current -Force
        } elseif (Test-Path -LiteralPath $current) {
            Remove-Item -LiteralPath $current -Force
        }
    }
    $state.Status = 'rolled-back'
    $state | ConvertTo-Json | Set-Content -LiteralPath $statePath -Encoding UTF8
    if ($state.HadJar) {
        if ((File-Sha256 $jar) -ne $state.PreviousHash) {
            throw 'ROLLBACK_FAILED: restored JAR checksum mismatch'
        }
        Write-Output "ROLLBACK_OK SHA256=$($state.PreviousHash)"
    } else {
        Write-Output 'ROLLBACK_FIRST_DEPLOY: no previous version; failed candidate removed'
    }
}

if ($Action -eq 'Rollback') { Restore-Previous; exit 0 }
if ($Action -eq 'Deploy') {
    $sourceJar = Join-Path $projectDir 'target\application.jar'
    foreach ($source in @($sourceJar, (Join-Path $projectDir 'config\dev.properties'), (Join-Path $projectDir 'config\test.properties'))) {
        if (-not (Test-Path -LiteralPath $source -PathType Leaf)) { throw "Missing deployment input: $source" }
    }
    New-Item -ItemType Directory -Path $resolvedDeploy,$configDir -Force | Out-Null
    $snapshot = Join-Path $resolvedDeploy ('backup\' + [guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Path (Join-Path $snapshot 'config') -Force | Out-Null
    $state = [pscustomobject]@{Snapshot=$snapshot; HadJar=(Test-Path -LiteralPath $jar); PreviousHash=''; Status='prepared'}
    # Finish the complete backup before replacing anything.
    foreach ($relative in @('application.jar','config\dev.properties','config\test.properties')) {
        $current = Join-Path $resolvedDeploy $relative
        if (Test-Path -LiteralPath $current) {
            Copy-Item -LiteralPath $current -Destination (Join-Path $snapshot $relative) -Force
        }
    }
    if ($state.HadJar) { $state.PreviousHash = (File-Sha256 $jar) }
    $state | ConvertTo-Json | Set-Content -LiteralPath $statePath -Encoding UTF8
    try {
        Copy-Item -LiteralPath $sourceJar -Destination $jar -Force
        foreach ($envName in @('dev','test')) {
            Copy-Item -LiteralPath (Join-Path $projectDir "config\$envName.properties") -Destination $configDir -Force
        }
        if ($SimulateBadConfig) {
            Add-Content -LiteralPath (Join-Path $configDir "$Environment.properties") -Value "`nworkstations=0"
        }
        $newHash = (File-Sha256 $sourceJar)
        if ((File-Sha256 $jar) -ne $newHash) { throw 'Deployment checksum mismatch' }
        Write-Output "DEPLOY_OK SHA256=$newHash"
    } catch {
        Restore-Previous
        throw
    }
    exit 0
}

try {
    if (-not $env:APP_STATUS_KEY) { throw 'APP_STATUS_KEY is required for verification' }
    $config = Join-Path $configDir "$Environment.properties"
    # Working directory also determines where Logback writes its log.
    Push-Location -LiteralPath $resolvedDeploy
    try {
        $result = & java "-Dapp.config=$config" -jar $jar 2>&1
        $javaCode = $LASTEXITCODE
    } finally { Pop-Location }
    $result | ForEach-Object { Write-Output $_ }
    if ($javaCode -ne 0) { throw "Application failed with exit code $javaCode" }
    if (-not ($result -match "DEMO_OK environment=$Environment ")) { throw 'Smoke assertion DEMO_OK not found' }
    $state = Get-Content -LiteralPath $statePath -Raw | ConvertFrom-Json
    $state.Status='verified'
    $state | ConvertTo-Json | Set-Content -LiteralPath $statePath -Encoding UTF8
    Write-Output "VERIFY_OK environment=$Environment"
} catch {
    Restore-Previous
    throw
}
