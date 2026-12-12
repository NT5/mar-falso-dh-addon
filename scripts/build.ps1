$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot)
$jdk = "C:\Program Files\Microsoft\jdk-21.0.13.21-hotspot\bin"
$lib = "$env:APPDATA\PrismLauncher\libraries"
$dh = "$env:APPDATA\PrismLauncher\instances\DY10 Perfection\minecraft\mods\DistantHorizons-3.4.0-1.20.1-fabric-forge.jar"
$fzzy = "$env:APPDATA\PrismLauncher\instances\DY10 Perfection\minecraft\mods\fzzy_config-0.7.1+1.20.1+forge.jar"
$kff = "$env:APPDATA\PrismLauncher\instances\DY10 Perfection\minecraft\mods\kotlinforforge-4.11.0-all.jar"
$cp = @("$lib\net\minecraft\client\1.20.1-20230612.114412\client-1.20.1-20230612.114412-srg.jar", $dh, $fzzy, $kff)
$cp += (Get-ChildItem "$lib\net\minecraftforge", "$lib\com\mojang", "$lib\com\electronwill" -Recurse -Filter *.jar |
    Where-Object { $_.FullName -notmatch 'installer|-client\.jar|47\.4' }).FullName
Remove-Item out\classes -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force out\classes | Out-Null
$src = Get-ChildItem src\main\java -Recurse -Filter *.java
& "$jdk\javac.exe" --release 17 -proc:none -encoding utf8 -cp ($cp -join ';') -d out\classes $src.FullName
if ($LASTEXITCODE) { throw "javac fallo" }
& "$jdk\jar.exe" --create --file out\marfalso-0.1.jar -C out\classes . -C src\main\resources .
if ($LASTEXITCODE) { throw "jar fallo" }
Get-Item out\marfalso-0.1.jar | ForEach-Object { "$($_.FullName)  $($_.Length) bytes" }