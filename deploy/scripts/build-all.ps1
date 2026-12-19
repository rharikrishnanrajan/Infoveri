# deploy/scripts/build-all.ps1
#
# Builds and tests both apps.
#   Backend:  .\mvnw -B clean verify   (from backend/)
#   Frontend: npm run build            (from frontend/)
#
# Run from the repository root:  .\deploy\scripts\build-all.ps1

$ErrorActionPreference = "Stop"
Set-StrictMode -Version Latest

$root = Resolve-Path "$PSScriptRoot\..\.."
$backendDir = Join-Path $root "backend"
$frontendDir = Join-Path $root "frontend"

Write-Host "== Infoveri build-all =="
Write-Host "Root: $root"

# -------------------------------------------------------------------
# 1. Backend: clean verify (compile + tests + package)
# -------------------------------------------------------------------
Write-Host "`n[1/2] Backend: .\mvnw -B clean verify"
Push-Location $backendDir
.\mvnw -B clean verify
$backendExit = $LASTEXITCODE
Pop-Location

if ($backendExit -ne 0) {
    Write-Error "Backend build failed with exit code $backendExit."
    exit $backendExit
}

# -------------------------------------------------------------------
# 2. Frontend: build (production build with VITE_API_BASE_URL default /api)
# -------------------------------------------------------------------
Write-Host "`n[2/2] Frontend: npm run build"
Push-Location $frontendDir
npm run build
$frontendExit = $LASTEXITCODE
Pop-Location

if ($frontendExit -ne 0) {
    Write-Error "Frontend build failed with exit code $frontendExit."
    exit $frontendExit
}

Write-Host "`n== Build-all succeeded =="
