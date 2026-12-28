# Builds and starts everything for local use, with in-memory databases. Press Ctrl+C to stop.
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
mvn -q -T 1C package -DskipTests
if ($LASTEXITCODE -ne 0) { throw "Maven build failed" }
if (-not (Test-Path frontend/node_modules)) { npm.cmd --prefix frontend ci }
New-Item -ItemType Directory -Force logs | Out-Null

$services = @()
try {
    foreach ($name in "discovery-server", "user-service", "loan-service", "api-gateway") {
        $services += Start-Process java -ArgumentList "-jar", "$name/target/$name.jar" -PassThru -WindowStyle Hidden `
            -RedirectStandardOutput "logs/$name.log" -RedirectStandardError "logs/$name.err.log"
    }
    Write-Host "Services are starting (about 30 seconds). Open http://localhost:5173"
    npm.cmd --prefix frontend run dev
}
finally {
    $services | Where-Object { -not $_.HasExited } | Stop-Process
}
