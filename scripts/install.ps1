param([switch]$Restaurar, [string]$Instancia)
$ErrorActionPreference = 'Stop'
if (Get-Process javaw -ErrorAction SilentlyContinue) { throw "Cierra Minecraft primero." }
# otra instancia: -Instancia "ruta" o la variable MARFALSO_INSTANCE
$inst = if ($Instancia) { $Instancia } elseif ($env:MARFALSO_INSTANCE) { $env:MARFALSO_INSTANCE } else { "$env:APPDATA\PrismLauncher\instances\DY10 Perfection" }
$mc = "$inst\minecraft"
$db = @(Get-ChildItem "$mc\Distant_Horizons_server_data" -Recurse -Filter DistantHorizons.sqlite | Where-Object FullName -like '*overworld*')
if ($db.Count -ne 1) { throw "Esperaba 1 base del Overworld, hay $($db.Count)" }
$dir = $db[0].DirectoryName
$bak = "$inst\respaldo-DH-marfalso"
if ($Restaurar) {
    if (-not (Test-Path "$bak\DistantHorizons.sqlite")) { throw "No hay respaldo" }
    Remove-Item "$dir\DistantHorizons.sqlite*"
    Copy-Item "$bak\DistantHorizons.sqlite*" $dir
    Remove-Item "$mc\mods\marfalso-*.jar", "$mc\mods\mar-falso-dh-addon-*.jar" -ErrorAction SilentlyContinue
    "Restaurado y mod quitado."
    return
}
# no pisar un respaldo limpio con una base que ya tiene mar falso
if (-not (Test-Path $bak)) {
    New-Item -ItemType Directory $bak | Out-Null
    Copy-Item "$dir\DistantHorizons.sqlite*" $bak
}
foreach ($f in Get-ChildItem "$bak\DistantHorizons.sqlite*") { "respaldo: $($f.Name)  $([math]::Round($f.Length/1MB)) MB" }
$repo = Split-Path $PSScriptRoot
$version = (Select-String "$repo\gradle.properties" -Pattern '^mod_version=(.+)$').Matches[0].Groups[1].Value.Trim()
$jar = "$repo\build\libs\mar-falso-dh-addon-$version.jar"
if (-not (Test-Path $jar)) { throw "Corre primero .\gradlew build (falta $jar)" }
Remove-Item "$mc\mods\marfalso-*.jar", "$mc\mods\mar-falso-dh-addon-*.jar" -ErrorAction SilentlyContinue
Copy-Item $jar "$mc\mods\"
"Mod instalado."
