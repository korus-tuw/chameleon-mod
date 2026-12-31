# Usage: run-prod-check.ps1 -Install <game install, read only> -GameDir <own game directory> -ModJar <mod jar(s)>
#        -TestJar <test jar(s)> [-JavaHome <jdk>] [-Log <logfile>] [-Profile <launcher profile>]
#        [-MinecraftVersion <version>] [-TestProperty '<-D...=...>'] [-World <name>] [-KeepWorld] [-RemoveMods <pattern(s)>]
# Starts the real game the way the launcher does (libraries, natives and assets are only read from the installation),
# but with its own game directory that holds a copy of the mods, the config and the options of the installation plus
# the given jars. Nothing is written into the installation.
#   -TestProperty   the system property that switches the test mod on
#   -World          the world of the test; it is deleted before the start unless -KeepWorld is given
#   -RemoveMods     file name patterns removed from the copy of the mods, for example an old version of the mod
param(
    [string]$Install, [string]$GameDir, [string[]]$ModJar, [string[]]$TestJar,
    [string]$JavaHome = '', [string]$Log = '',
    [string]$Profile = 'fabric-loader-0.19.3-26.1.2', [string]$MinecraftVersion = '26.1.2',
    [string]$TestProperty = '-Dreptiles-and-dinosaurs.smoketest=true',
    [string]$World = 'reptiles-smoketest', [switch]$KeepWorld, [string[]]$RemoveMods = @()
)
$ErrorActionPreference = 'Stop'
$profileName = $Profile
$profileDir = Join-Path $Install "versions\$profileName"
# not called $profile: that is the name of the parameter -Profile, and PowerShell ignores the case
$version = Get-Content -Raw -LiteralPath (Join-Path $profileDir "$profileName.json") | ConvertFrom-Json
if (-not $JavaHome) {
    # the Java that the launcher installed with the game, or JAVA_HOME
    $bundled = Join-Path $Install 'jre\jdk-25'
    $JavaHome = if (Test-Path -LiteralPath (Join-Path $bundled 'bin\java.exe')) { $bundled } else { $env:JAVA_HOME }
}
$java = Join-Path $JavaHome 'bin\java.exe'
if (-not (Test-Path -LiteralPath $java)) { throw "No java.exe found in $JavaHome" }
if (-not $Log) { $Log = Join-Path $GameDir 'prod-check.log' }

# own game directory: mods, settings and resource packs like in the installation, but never its worlds
New-Item -ItemType Directory -Force -Path $GameDir | Out-Null
foreach ($dir in @('mods', 'config', 'resourcepacks')) {
    $source = Join-Path $Install $dir
    if (Test-Path -LiteralPath $source) {
        $target = Join-Path $GameDir $dir
        if (Test-Path -LiteralPath $target) { Remove-Item -LiteralPath $target -Recurse -Force }
        Copy-Item -LiteralPath $source -Destination $target -Recurse -Force
    }
}
$mods = Join-Path $GameDir 'mods'
foreach ($pattern in $RemoveMods) {
    Get-ChildItem -LiteralPath $mods -Filter $pattern -File | Remove-Item -Force
}
foreach ($jar in @($ModJar) + @($TestJar)) {
    Copy-Item -LiteralPath $jar -Destination $mods -Force
}
# Dynamic FPS would cut the frame rate of the unfocused test window down to one per second, and the client would fall
# behind the server; it is switched off in this copy only
$dynamicFps = Join-Path $GameDir 'config\dynamic_fps.json'
if (Test-Path -LiteralPath $dynamicFps) { Set-Content -LiteralPath $dynamicFps -Value '{"enabled": false}' -Encoding ASCII }
if (-not $KeepWorld) {
    $testWorld = Join-Path $GameDir "saves\$World"
    if (Test-Path -LiteralPath $testWorld) { Remove-Item -LiteralPath $testWorld -Recurse -Force }
}
$options = Get-Content -LiteralPath (Join-Path $Install 'options.txt') | ForEach-Object {
    if ($_ -match '^renderDistance:') { 'renderDistance:8' }
    elseif ($_ -match '^simulationDistance:') { 'simulationDistance:6' }
    elseif ($_ -match '^fullscreen:') { 'fullscreen:false' }
    elseif ($_ -match '^pauseOnLostFocus:') { 'pauseOnLostFocus:false' }
    elseif ($_ -match '^soundCategory_master:') { 'soundCategory_master:0.0' }
    else { $_ }
}
$options | Set-Content -LiteralPath (Join-Path $GameDir 'options.txt') -Encoding ASCII

# the game jar: the vanilla version, or the copy of it in the profile folder of the launcher
$versionJar = Join-Path $Install "versions\$MinecraftVersion\$MinecraftVersion.jar"
if (-not (Test-Path -LiteralPath $versionJar)) { $versionJar = Join-Path $profileDir "$profileName.jar" }
$classpath = @($versionJar)
$missing = 0
foreach ($library in $version.libraries) {
    $parts = $library.name.Split(':')
    $file = Join-Path $Install ('libraries\' + ($parts[0] -replace '\.', '\') + '\' + $parts[1] + '\' + $parts[2] + '\' + $parts[1] + '-' + $parts[2] + '.jar')
    if (Test-Path -LiteralPath $file) { $classpath += $file } else { $missing++ }
}
Write-Output "profile $profileName with $(@($version.libraries).Count) libraries; classpath: $($classpath.Count) jars ($missing not present, other platforms)"

$natives = (Join-Path $profileDir 'natives').Replace('\', '/')
$assets = Join-Path $Install 'assets'
$argFile = Join-Path $GameDir 'launch.args'
$lines = @(
    '-Xmx4G',
    "-Djava.library.path=$natives",
    $TestProperty,
    '-Dfile.encoding=UTF-8',
    '-cp',
    ('"' + (($classpath | ForEach-Object { $_.Replace('\', '/') }) -join ';') + '"')
)
[IO.File]::WriteAllLines($argFile, $lines)

$gameArgs = @(
    'net.fabricmc.loader.impl.launch.knot.KnotClient',
    '--username', 'Player', '--version', $profileName,
    '--gameDir', ('"' + $GameDir + '"'),
    '--assetsDir', ('"' + $assets + '"'),
    '--assetIndex', $version.assetIndex.id,
    '--uuid', '00000000-0000-0000-0000-000000000000', '--userType', 'legacy',
    '--width', '1280', '--height', '720'
)
$info = New-Object System.Diagnostics.ProcessStartInfo
# cmd.exe runs java and redirects both streams into the log file
$info.FileName = 'cmd.exe'
$info.Arguments = '/c ""' + $java + '" @"' + $argFile + '" ' + ($gameArgs -join ' ') + ' > "' + $Log + '" 2>&1"'
$info.WorkingDirectory = $GameDir
$info.UseShellExecute = $false
Write-Output ('starting ' + $java)
$process = [System.Diagnostics.Process]::Start($info)
$process.WaitForExit()
Write-Output "client process exited with code $($process.ExitCode), log: $Log"
