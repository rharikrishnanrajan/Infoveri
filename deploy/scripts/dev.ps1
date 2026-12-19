# deploy/scripts/dev.ps1
#
# Starts Infoveri locally, outside Docker.
#   Backend:  .\mvnw spring-boot:run   (from backend/, port 8080)
#   Frontend: npm run dev              (from frontend/, port 5173)
#
# Prerequisites: JDK 21, Node LTS, and a filled-in D:\Infoveri\.env.
# Run from the repository root:  .\deploy\scripts\dev.ps1

$ErrorActionPreference = "Stop"
Set-StrictMode -Version Latest

$root = Resolve-Path "$PSScriptRoot\..\.."
$backendDir = Join-Path $root "backend"
$frontendDir = Join-Path $root "frontend"

Write-Host "== Infoveri dev environment =="
Write-Host "Root: $root"

# -------------------------------------------------------------------
# 1. Backend
# -------------------------------------------------------------------
Write-Host "`nStarting backend in $backendDir (SPRING_PROFILES_ACTIVE=dev) ..."
$backendJob = Start-Job -ScriptBlock {
    param($dir)
    Push-Location $dir
    .\mvnw spring-boot:run
    Pop-Location
} -ArgumentList $backendDir -Name "infoveri-backend"

# -------------------------------------------------------------------
# 2. Frontend
# -------------------------------------------------------------------
Write-Host "Starting frontend in $frontendDir ..."
$frontendJob = Start-Job -ScriptBlock {
    param($dir)
    Push-Location $dir
    npm run dev
    Pop-Location
} -ArgumentList $frontendDir -Name "infoveri-frontend"

Write-Host "`nBoth services are starting in background jobs."
Write-Host "  Backend:  http://localhost:8080   (health: /actuator/health)"
Write-Host "  Frontend: http://localhost:5173"
Write-Host "`nTo stop:  Get-Job | Stop-Job ; Get-Job | Remove-Job"
