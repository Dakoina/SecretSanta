[CmdletBinding()]
param([switch]$Install)

$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
$oldPath = $env:Path
try {
    # Prefer the project-local Node runtime on PCs with an older global Angular installation.
    $localNode = Join-Path $PSScriptRoot '.local/node_modules/node-win-x64/bin'
    if (Test-Path (Join-Path $localNode 'node.exe')) { $env:Path = "$localNode;$oldPath" }
    $npmCli = Join-Path (Split-Path (Get-Command npm.cmd).Source) 'node_modules/npm/bin/npm-cli.js'
    Set-Location frontend
    if ($Install -or !(Test-Path node_modules/@angular/cli/bin/ng.js)) {
        node $npmCli ci --no-fund --no-audit
        if ($LASTEXITCODE) { throw 'npm ci is mislukt.' }
    }
    node node_modules/@angular/cli/bin/ng.js test --watch=false
    if ($LASTEXITCODE) { throw 'Angular-tests zijn mislukt.' }
    node node_modules/@angular/cli/bin/ng.js build
    if ($LASTEXITCODE) { throw 'Angular-build is mislukt.' }
    Set-Location ../backend
    .\mvnw.cmd -B -ntp clean package
    if ($LASTEXITCODE) { throw 'Quarkus-build is mislukt.' }
    Set-Location ..
    New-Item -ItemType Directory -Force -Path output | Out-Null
    tar.exe -czf output/secret-santa-pi.tar.gz compose.yaml .env.example init.sh LICENSE -C "$PSScriptRoot/deploy" Dockerfile .dockerignore README.md -C "$PSScriptRoot/backend/target" quarkus-app
    if ($LASTEXITCODE) { throw 'Pi-pakket maken is mislukt.' }
    Write-Output 'Pi-pakket klaar in output/secret-santa-pi.tar.gz'
} finally {
    $env:Path = $oldPath
    Pop-Location
}
