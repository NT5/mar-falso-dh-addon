$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$jdk = "C:\Program Files\Microsoft\jdk-21.0.13.21-hotspot\bin"
$lib = "$env:APPDATA\PrismLauncher\libraries"
$dh = "$env:APPDATA\PrismLauncher\instances\DY10 Perfection\minecraft\mods\DistantHorizons-3.4.0-1.20.1-fabric-forge.jar"
$cp = @("$lib\net\minecraft\client\1.20.1-20230612.114412\client-1.20.1-20230612.114412-srg.jar", $dh)
$cp += (Get-ChildItem "$lib\net\minecraftforge", "$lib\com\mojang", "$lib\com\electronwill" -Recurse -Filter *.jar |
    Where-Object { $_.FullName -notmatch 'installer|-client\.jar|47\.4' }).FullName
New-Item -ItemType Directory -Force out | Out-Null
& "$jdk\javac.exe" --release 17 -proc:none -encoding utf8 -cp ($cp -join ';') -d out src\marfalso\MarFalso.java
if ($LASTEXITCODE) { throw "javac fallo" }
& "$jdk\jar.exe" --create --file marfalso-0.1.jar -C out . -C res .
if ($LASTEXITCODE) { throw "jar fallo" }
Get-Item marfalso-0.1.jar | ForEach-Object { "$($_.FullName)  $($_.Length) bytes" }
