param([switch]$Restaurar)
$ErrorActionPreference = 'Stop'
if (Get-Process javaw -ErrorAction SilentlyContinue) { throw "Cierra Minecraft primero." }
$inst = "$env:APPDATA\PrismLauncher\instances\DY10 Perfection"
$mc = "$inst\minecraft"
$db = @(Get-ChildItem "$mc\Distant_Horizons_server_data" -Recurse -Filter DistantHorizons.sqlite | Where-Object FullName -like '*overworld*')
if ($db.Count -ne 1) { throw "Esperaba 1 base del Overworld, hay $($db.Count)" }
$dir = $db[0].DirectoryName
$bak = "$inst\respaldo-DH-marfalso"
if ($Restaurar) {
    if (-not (Test-Path "$bak\DistantHorizons.sqlite")) { throw "No hay respaldo" }
    Remove-Item "$dir\DistantHorizons.sqlite*"
    Copy-Item "$bak\DistantHorizons.sqlite*" $dir
    Remove-Item "$mc\mods\marfalso-0.1.jar" -ErrorAction SilentlyContinue
    "Restaurado y mod quitado."
    return
}
# no pisar un respaldo limpio con una base que ya tiene mar falso
if (-not (Test-Path $bak)) {
    New-Item -ItemType Directory $bak | Out-Null
    Copy-Item "$dir\DistantHorizons.sqlite*" $bak
}
foreach ($f in Get-ChildItem "$bak\DistantHorizons.sqlite*") { "respaldo: $($f.Name)  $([math]::Round($f.Length/1MB)) MB" }
Copy-Item "$(Split-Path $PSScriptRoot)\out\marfalso-0.1.jar" "$mc\mods\"
"Mod instalado."
