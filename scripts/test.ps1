$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot)
$jdk = "C:\Program Files\Microsoft\jdk-21.0.13.21-hotspot\bin"
Remove-Item out\test -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force out\test | Out-Null
$src = Get-ChildItem src\main\java\marfalso\core, src\test\java -Recurse -Filter *.java -ErrorAction SilentlyContinue
& "$jdk\javac.exe" --release 17 -encoding utf8 -d out\test $src.FullName
if ($LASTEXITCODE) { throw "javac fallo" }
& "$jdk\java.exe" -cp out\test marfalso.core.CoreTest
if ($LASTEXITCODE) { throw "pruebas fallaron" }
