# Builds the whole app and runs Tony's profile tests (UC3 View Profile, UC4 Edit Profile).
param([ValidateSet('test', 'run', 'build')][string]$Task = 'test')
$ErrorActionPreference = 'Stop'
$buildPath = Join-Path $PSScriptRoot 'build/profile'
New-Item -ItemType Directory -Force -Path $buildPath | Out-Null
$sourceFiles = @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src') -Filter '*.java' -Recurse | ForEach-Object FullName)
$testFiles = @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'test') -Filter '*.java' -Recurse | ForEach-Object FullName)
& javac --release 11 -encoding UTF-8 -d $buildPath @sourceFiles @testFiles
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }
if ($Task -eq 'test') {
    foreach ($test in 'use_case.view_profile.ViewProfileInteractorTest', 'use_case.edit_profile.EditProfileInteractorTest', 'view.ProfileViewTest') {
        & java '-Djava.awt.headless=true' -cp $buildPath $test
        if ($LASTEXITCODE -ne 0) { throw "$test failed." }
    }
}
if ($Task -eq 'run') { & java -cp $buildPath app.Main }
