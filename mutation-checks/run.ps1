<#
Mutation check for the unit tests.

Each .patch file in this folder puts one deliberate mistake into the app code. For each patch,
this script applies it, runs the unit tests, removes it again, and checks that exactly the
expected tests failed. A patch whose expected tests did not fail means a test is not doing its
job.

Run it from PowerShell, in the project folder:
    powershell -ExecutionPolicy Bypass -File .\mutation-checks\run.ps1

Gradle's output goes to mutation-checks\last-run.log (ignored by Git through *.log).
#>

# The tests each patch must make fail. A new patch needs an entry here; the script stops if a
# patch has none.
$expected = [ordered]@{
    '1-range-instead-of-list.patch' = @(
        'no value outside the presets passes the check',
        'a value outside the presets writes nothing')
    '2-check-skipped.patch' = @(
        'a value outside the presets writes nothing')
    '3-save-result-ignored.patch' = @(
        'a setting Android does not save is reported, and the others are still written')
    '4-stop-after-failure.patch' = @(
        'a setting Android does not save is reported, and the others are still written')
    '5-off-text-ignored.patch' = @(
        'label uses the given off text for 0 and the number with x otherwise')
    '6-reflow-keeps-line-breaks.patch' = @(
        'lines inside a paragraph are joined and paragraphs stay separate')
    '7-invalid-scale-shows-default.patch' = @(
        'an unset scale defaults to one but an invalid stored value is unavailable')
    '8-partial-settings-confirm-preset.patch' = @(
        'partial or unreadable settings never confirm a preset')
}

# Windows PowerShell 5.1 turns error output of programs into script errors under 'Stop', so
# the script keeps 'Continue' and checks each program's exit code itself.
$ErrorActionPreference = 'Continue'

$projectDir = Split-Path -Parent $PSScriptRoot
Set-Location $projectDir
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$resultsDir = Join-Path $projectDir 'app\build\test-results\testDebugUnitTest'

function Fail([string]$message) {
    Write-Host $message -ForegroundColor Red
    exit 1
}

# Runs the unit tests. Returns the names of the failed tests (an empty list when all pass), or
# $null when no test results were written, for example after a compile error.
function Invoke-UnitTests {
    # Old results are deleted first, so a build that stops before the tests run cannot be
    # mistaken for failing tests.
    if (Test-Path $resultsDir) { Remove-Item $resultsDir -Recurse -Force }
    cmd /c "gradlew.bat --no-daemon --console=plain :app:testDebugUnitTest > mutation-checks\last-run.log 2>&1"
    $files = @(Get-ChildItem $resultsDir -Filter 'TEST-*.xml' -ErrorAction SilentlyContinue)
    if ($files.Count -eq 0) { return $null }
    $failed = @()
    foreach ($file in $files) {
        $xml = [xml](Get-Content $file.FullName -Raw -Encoding UTF8)
        foreach ($case in $xml.SelectNodes('//testcase')) {
            if ($case.SelectSingleNode('failure') -or $case.SelectSingleNode('error')) {
                $failed += $case.GetAttribute('name')
            }
        }
    }
    return ,$failed
}

# Every patch needs an expected list, and every list needs its patch.
$patches = @(Get-ChildItem $PSScriptRoot -Filter '*.patch' | Sort-Object Name)
foreach ($patch in $patches) {
    if (-not $expected.Contains($patch.Name)) {
        Fail "No expected tests listed for $($patch.Name). Add an entry to `$expected in run.ps1."
    }
}
foreach ($name in $expected.Keys) {
    if (-not (Test-Path (Join-Path $PSScriptRoot $name))) {
        Fail "run.ps1 lists $name, but the file is missing."
    }
}

# Every patch must apply to the current code. This also stops the script when a patch is
# still applied from an earlier, interrupted run.
foreach ($patch in $patches) {
    git apply --check $patch.FullName
    if ($LASTEXITCODE -ne 0) {
        Fail "$($patch.Name) does not apply to the current code. Is it still applied? Check with: git diff"
    }
}

Write-Host 'Without mistakes: running the unit tests...'
$failed = Invoke-UnitTests
if ($null -eq $failed) { Fail 'The build stopped before the tests ran. See mutation-checks\last-run.log' }
if ($failed.Count -gt 0) { Fail "Tests fail without any mistake: $($failed -join '; '). Fix them first." }
Write-Host 'All tests pass without mistakes.' -ForegroundColor Green

$allCaught = $true
foreach ($patch in $patches) {
    Write-Host "$($patch.Name): running the unit tests with this mistake..."
    git apply $patch.FullName
    if ($LASTEXITCODE -ne 0) { Fail "Could not apply $($patch.Name)." }
    try {
        $failed = Invoke-UnitTests
    }
    finally {
        # Always remove the mistake, even when the run is stopped with Ctrl+C.
        git apply -R $patch.FullName
        if ($LASTEXITCODE -ne 0) {
            Fail "Could not remove $($patch.Name). Remove it by hand: git apply -R mutation-checks\$($patch.Name)"
        }
    }

    $want = @($expected[$patch.Name] | Sort-Object -Unique)
    if ($null -eq $failed) {
        $allCaught = $false
        Write-Host '  NOT CHECKED: the build stopped before the tests ran. See mutation-checks\last-run.log' -ForegroundColor Red
        continue
    }
    $got = @($failed | Sort-Object -Unique)
    if (($want -join '|') -eq ($got -join '|')) {
        Write-Host "  caught: $($got -join '; ')" -ForegroundColor Green
    }
    else {
        $allCaught = $false
        Write-Host '  NOT CAUGHT AS EXPECTED' -ForegroundColor Red
        Write-Host "  expected to fail: $($want -join '; ')"
        Write-Host "  actually failed:  $(if ($got.Count) { $got -join '; ' } else { 'none' })"
    }
}

if ($allCaught) {
    Write-Host "Result: all $($patches.Count) mistakes were caught by the expected tests." -ForegroundColor Green
    exit 0
}
Fail 'Result: at least one mistake was not caught as expected. See the lines above.'
