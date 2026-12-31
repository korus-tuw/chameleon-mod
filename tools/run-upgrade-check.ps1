# Usage: run-upgrade-check.ps1 -Install <game install, read only> -GameDir <own game directory>
#        -OldJar <chameleon-1.1.0.jar> -NewJar <reptiles-and-dinosaurs jar> -CheckJar <upgrade check jar>
#        [-JavaHome <jdk>] [-Profile <launcher profile>] [-MinecraftVersion <version>]
# Checks what the update from Chameleon 1.1.0 does to a world. The real game is started twice in its own directory
# with a copy of the mods of the installation (nothing is written into the installation): first with the old mod,
# where the check fills a world with chameleons, lizards and eggs, then with the new mod instead of the old one,
# where it opens that world again. The result is in <GameDir>\upgrade-prepare.log and upgrade-verify.log:
# the lines "[upgrade] prepared" and "[upgrade] PASSED".
param(
    [string]$Install, [string]$GameDir, [string]$OldJar, [string]$NewJar, [string]$CheckJar,
    [string]$JavaHome = '', [string]$Profile = 'fabric-loader-0.19.3-26.1.2', [string]$MinecraftVersion = '26.1.2'
)
$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$launcher = Join-Path $here 'run-prod-check.ps1'
$common = @{
    Install = $Install; GameDir = $GameDir; TestJar = $CheckJar; JavaHome = $JavaHome
    Profile = $Profile; MinecraftVersion = $MinecraftVersion
    RemoveMods = @('chameleon-*.jar', 'reptiles-and-dinosaurs-*.jar'); World = 'reptiles-upgrade'
}

# 1. the old mod fills the world
$prepareLog = Join-Path $GameDir 'upgrade-prepare.log'
& $launcher @common -ModJar $OldJar -TestProperty '-Dreptiles-and-dinosaurs.upgrade=prepare' -Log $prepareLog
$prepared = Select-String -LiteralPath $prepareLog -Pattern '\[upgrade\] prepared' -Quiet
if (-not $prepared) { Write-Output 'prepare: FAILED, see upgrade-prepare.log'; exit 1 }
Write-Output 'prepare: the world was filled with Chameleon 1.1.0'

# 2. the new mod opens it again
$verifyLog = Join-Path $GameDir 'upgrade-verify.log'
& $launcher @common -ModJar $NewJar -TestProperty '-Dreptiles-and-dinosaurs.upgrade=verify' -KeepWorld -Log $verifyLog
$passed = Select-String -LiteralPath $verifyLog -Pattern '\[upgrade\] PASSED' -Quiet
if (-not $passed) { Write-Output 'verify: FAILED, see upgrade-verify.log'; exit 1 }
Write-Output 'verify: PASSED, the world of Chameleon 1.1.0 loads with all its animals'
exit 0
