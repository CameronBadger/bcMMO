<#
    Builds the Fabric mod.

    Fabric Loom refuses to work in a directory whose path contains a space, and this project
    lives on a share whose path has one. So the Gradle project is copied to a space-free folder
    under your user profile, built there, and the finished jar is copied back beside the source.

    The twelve skill files are never copied: the build reads them straight from this project,
    so there is still exactly one source of truth for every number.

    Usage:
        powershell -ExecutionPolicy Bypass -File tools\build-mod.ps1
        powershell -ExecutionPolicy Bypass -File tools\build-mod.ps1 -Task clean,build
#>

[CmdletBinding()]
param(
    [string[]] $Task = @('build'),
    [string]   $StageDir = (Join-Path $env:USERPROFILE 'mcmmo-fabric-build')
)

$ErrorActionPreference = 'Stop'

# powershell -File hands every argument over as one string, so "clean,build" arrives as a
# single item. Split it back out.
$Task = @($Task | ForEach-Object { $_ -split ',' } | Where-Object { $_ })
if ($Task.Count -eq 0) { $Task = @('build') }

$projectRoot = Split-Path -Parent $PSScriptRoot
$modSource   = Join-Path $projectRoot 'mod'
$skillData   = Join-Path $projectRoot 'data\skills'

if (-not (Test-Path $modSource)) {
    throw "Cannot find the mod project at $modSource"
}
if (-not (Test-Path $skillData)) {
    throw "Cannot find the skill files at $skillData"
}

# Java 25 is required: Minecraft 26.x ships Java 25 bytecode and Loom has to read it.
$jdk25 = Get-ChildItem 'C:\Program Files\Eclipse Adoptium' -Directory -ErrorAction SilentlyContinue |
         Where-Object { $_.Name -like 'jdk-25*' } |
         Select-Object -First 1
if ($jdk25) {
    $env:JAVA_HOME = $jdk25.FullName
    Write-Host "Java 25: $($jdk25.FullName)"
} else {
    Write-Warning 'No JDK 25 found under Eclipse Adoptium. The build will fail unless one is on PATH.'
}

Write-Host "Staging the Gradle project in $StageDir"
$null = New-Item -ItemType Directory -Force -Path $StageDir
$robocopyArgs = @(
    $modSource, $StageDir, '/MIR',
    '/XD', '.gradle', 'build', 'run',
    '/NFL', '/NDL', '/NJH', '/NJS', '/NP'
)
& robocopy.exe @robocopyArgs | Out-Null
if ($LASTEXITCODE -ge 8) {
    throw "Staging failed: robocopy exit code $LASTEXITCODE"
}

Push-Location $StageDir
try {
    $gradleArgs = $Task + @("-PskillDataDir=$skillData")
    Write-Host "Running gradlew $($gradleArgs -join ' ')"
    & (Join-Path $StageDir 'gradlew.bat') @gradleArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle failed with exit code $LASTEXITCODE"
    }
} finally {
    Pop-Location
}

$builtJars = Join-Path $StageDir 'build\libs'
if (Test-Path $builtJars) {
    $target = Join-Path $modSource 'build\libs'
    $null = New-Item -ItemType Directory -Force -Path $target
    Copy-Item (Join-Path $builtJars '*.jar') $target -Force
    Write-Host ''
    Write-Host 'Built:'
    Get-ChildItem $target -Filter *.jar | ForEach-Object {
        Write-Host ("  {0}  ({1:N0} bytes)" -f $_.Name, $_.Length)
    }
}
