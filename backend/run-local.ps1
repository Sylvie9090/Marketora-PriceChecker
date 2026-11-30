$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$environmentFile = Join-Path $projectRoot ".env"
$gradleWrapper = Join-Path $projectRoot "gradlew.bat"

if (-not (Test-Path $environmentFile)) {
    throw "Copy .env.example to .env and configure the local database and JWT settings first."
}

foreach ($line in Get-Content $environmentFile) {
    if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$') {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], "Process")
    }
}

foreach ($requiredSetting in @(
        "DB_PASSWORD",
        "APP_JWT_SECRET",
        "APP_BOOTSTRAP_ADMIN_EMAIL",
        "APP_BOOTSTRAP_ADMIN_PASSWORD")) {
    $value = [Environment]::GetEnvironmentVariable($requiredSetting, "Process")
    if ([string]::IsNullOrWhiteSpace($value) -or $value -like "replace-*" -or $value -like "Replace*") {
        throw "Set $requiredSetting to a private, non-example value in .env before starting the backend."
    }
}

& $gradleWrapper ":backend:bootRun"
exit $LASTEXITCODE
