<#
.SYNOPSIS
Runs the UI e2e tests in an isolated Docker Compose stack (project "monitoring-e2e").

.DESCRIPTION
Starts the whole system and selenium/standalone-chrome, runs the tests, and always removes
the stack with its volumes: on success, on test failure, on error and on Ctrl+C.
Results: e2e/target/surefire-reports/, failure snapshots in e2e/target/failures/.

.EXAMPLE
.\e2e\run.ps1
.\e2e\run.ps1 -Dtest=UploadTest
#>
$root = Split-Path -Parent $PSScriptRoot
$compose = @('compose', '-p', 'monitoring-e2e', '-f', 'docker-compose.yml', '-f', 'docker-compose.e2e.yml', '--profile', 'app')
$code = 1

Push-Location $root
try {
    & docker @compose up -d --build --wait
    if ($LASTEXITCODE -ne 0) { throw "The e2e stack did not start (exit code $LASTEXITCODE)" }
    & docker @compose run --rm --build e2e @args
    $code = $LASTEXITCODE
}
finally {
    Write-Host 'Removing the e2e stack'
    & docker @compose --profile e2e down -v --remove-orphans
    Pop-Location
}
exit $code
