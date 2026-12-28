# Builds and starts everything for local use, with in-memory databases and an in-memory Kafka.
# Press Ctrl+C to stop. Closing the window also stops everything.
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$busy = Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue |
    Where-Object { $_.LocalPort -in 5173, 8080, 8081, 8082, 8083, 8761, 9092, 9093 } |
    Select-Object -ExpandProperty LocalPort -Unique
if ($busy) {
    Write-Host "Something is already using port $($busy -join ', ')." -ForegroundColor Yellow
    Write-Host "Another project is probably still running. Stop it with Ctrl+C in its window, then try again."
    exit 1
}

mvn.cmd -q -T 1C package -DskipTests
if ($LASTEXITCODE -ne 0) { throw "Maven build failed" }
if (-not (Test-Path frontend/node_modules)) { npm.cmd --prefix frontend ci }
New-Item -ItemType Directory -Force logs | Out-Null

$services = @()
try {
    foreach ($name in "local-kafka", "discovery-server", "user-service", "loan-service", "notification-service", "api-gateway") {
        # -NoNewWindow ties each service to this window, so closing it stops them too.
        $services += Start-Process java -ArgumentList "-Xmx256m", "-jar", "$name/target/$name.jar" -PassThru -NoNewWindow `
            -RedirectStandardOutput "logs/$name.log" -RedirectStandardError "logs/$name.err.log"
    }
    Write-Host "Services are starting (about 40 seconds). Open http://localhost:5173"
    npm.cmd --prefix frontend run dev
}
finally {
    # /T also stops child processes: Oracle's java.exe starts the real Java as a child of itself.
    $services | Where-Object { -not $_.HasExited } | ForEach-Object { taskkill /PID $_.Id /T /F | Out-Null }
}
