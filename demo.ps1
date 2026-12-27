[CmdletBinding(DefaultParameterSetName='Start')]
param(
    [Parameter(ParameterSetName='Start')][switch]$Build,
    [Parameter(ParameterSetName='Start')][switch]$Background,
    [Parameter(ParameterSetName='Stop',Mandatory)][switch]$Stop
)

$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
$original = @{}
$settings = 'SANTA_ADMIN_KEY','SANTA_DELIVERY','SANTA_DATA','SANTA_ORIGIN','QUARKUS_HTTP_PORT','QUARKUS_HTTP_HOST'
foreach ($key in $settings) { $original[$key] = [Environment]::GetEnvironmentVariable($key) }
try {
    $directory = Join-Path $PSScriptRoot '.local/demo'
    $pidFile = Join-Path $directory 'java.pid'
    if (Test-Path -LiteralPath $pidFile) {
        $processId, $ticks = (Get-Content -Raw -LiteralPath $pidFile).Trim().Split(',')
        $running = Get-Process -Id ([int]$processId) -ErrorAction SilentlyContinue
        if ($running -and $running.ProcessName -eq 'java' -and $running.StartTime.Ticks -eq [long]$ticks) {
            if (!$Stop) {
                Write-Output 'De demo draait al op http://127.0.0.1:8381/'
                return
            }
            $running.Kill()
            $running.WaitForExit()
        }
        Remove-Item -LiteralPath $pidFile
    }
    if ($Stop) { return }
    if ($Build -or !(Test-Path backend/target/quarkus-app/quarkus-run.jar)) { .\build.ps1 }
    New-Item -ItemType Directory -Force -Path "$directory\postvak" | Out-Null
    $keyFile = Join-Path $directory 'beheersleutel.txt'
    if (!(Test-Path -LiteralPath $keyFile)) {
        $bytes = New-Object byte[] 32
        $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
        try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
        [IO.File]::WriteAllText($keyFile, [Convert]::ToBase64String($bytes))
    }
    Write-Output 'Open http://127.0.0.1:8381/ en kies Trekking beheren.'
    Write-Output "Beheersleutel in $keyFile"
    Write-Output "Voorbeeldmails in $directory\postvak"
    $env:SANTA_ADMIN_KEY = (Get-Content -Raw -LiteralPath $keyFile).Trim()
    $env:SANTA_DELIVERY = 'preview'
    $env:SANTA_DATA = $directory
    $env:SANTA_ORIGIN = 'http://127.0.0.1:8381'
    $env:QUARKUS_HTTP_PORT = '8381'
    $env:QUARKUS_HTTP_HOST = '127.0.0.1'
    if ($Background) {
        $server = Start-Process -FilePath 'java' -ArgumentList '-jar','backend/target/quarkus-app/quarkus-run.jar' `
            -WorkingDirectory $PSScriptRoot -WindowStyle Hidden -PassThru `
            -RedirectStandardOutput "$directory\server.log" -RedirectStandardError "$directory\error.log"
        $server.Id.ToString() + ',' + $server.StartTime.Ticks | Set-Content -LiteralPath $pidFile
        Start-Sleep -Seconds 2
        if ($server.HasExited) { throw 'De demo kon niet starten. Controleer de logs in .local/demo.' }
        Write-Output 'Stoppen met .\demo.ps1 -Stop'
        return
    }
    java -jar backend/target/quarkus-app/quarkus-run.jar
    if ($LASTEXITCODE) { throw 'Secret Santa kon niet starten. Controleer of poort 8381 vrij is.' }
} finally {
    foreach ($key in $settings) { [Environment]::SetEnvironmentVariable($key, $original[$key]) }
    Pop-Location
}
