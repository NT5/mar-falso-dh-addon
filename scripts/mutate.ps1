# Pruebas de mutacion: cambia una cosa a la vez en src\main\java\marfalso\core y exige que las pruebas fallen.
# Un mutante que sobrevive es una prueba que falta (o un cambio equivalente: revisarlo a mano).
param([string]$Solo = '')
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot)
$jdk = "C:\Program Files\Microsoft\jdk-21.0.13.21-hotspot\bin"
$utf8 = New-Object System.Text.UTF8Encoding($false)
$ops = @(
    @{ re = ' <= '; to = ' < ' }, @{ re = ' < '; to = ' <= ' },
    @{ re = ' >= '; to = ' > ' }, @{ re = ' > '; to = ' >= ' },
    @{ re = ' == '; to = ' != ' }, @{ re = ' != '; to = ' == ' },
    @{ re = ' && '; to = ' || ' }, @{ re = ' \|\| '; to = ' && ' },
    @{ re = ' \+ '; to = ' - ' }, @{ re = ' - '; to = ' + ' }, @{ re = ' \* '; to = ' / ' },
    @{ re = '\btrue\b'; to = 'false' }, @{ re = '\bfalse\b'; to = 'true' },
    @{ re = '(?<![\w."])(\d+)(?![\w."])'; to = 'N+1' }, @{ re = '(?<![\w."])(\d+)(?![\w."])'; to = 'N-1' }
)

function Test-Mutant {
    Remove-Item out\mut -Recurse -Force -ErrorAction SilentlyContinue
    New-Item -ItemType Directory -Force out\mut | Out-Null
    $src = Get-ChildItem src\main\java\marfalso\core, src\test\java -Recurse -Filter *.java
    & "$jdk\javac.exe" --release 17 -nowarn -encoding utf8 -d out\mut $src.FullName 2>$null | Out-Null
    if ($LASTEXITCODE) { return 'no compila' }
    $p = Start-Process "$jdk\java.exe" -ArgumentList '-cp out\mut marfalso.core.CoreTest' -PassThru -WindowStyle Hidden
    if (-not $p.WaitForExit(20000)) { $p.Kill(); return 'matado' }
    if ($p.ExitCode) { return 'matado' } else { return 'SOBREVIVE' }
}

Write-Host 'Linea base...'
if ((Test-Mutant) -ne 'SOBREVIVE') { throw 'las pruebas ya fallan sin mutar: arreglar primero' }

$total = 0; $survivors = @()
foreach ($file in Get-ChildItem src\main\java\marfalso\core -Filter *.java) {
    if ($Solo -and $file.Name -ne $Solo) { continue }
    $original = [IO.File]::ReadAllText($file.FullName, $utf8)
    $lines = $original -split "`r?`n"
    try {
        for ($i = 0; $i -lt $lines.Count; $i++) {
            $line = $lines[$i]
            if ($line -match '^\s*(//|\*|/\*|import|package)') { continue }
            foreach ($op in $ops) {
                foreach ($m in [regex]::Matches($line, $op.re)) {
                    $to = $op.to
                    if ($to -eq 'N+1') { $to = [string]([long]$m.Groups[1].Value + 1) }
                    elseif ($to -eq 'N-1') { $to = [string]([long]$m.Groups[1].Value - 1) }
                    $mutated = $line.Substring(0, $m.Index) + $to + $line.Substring($m.Index + $m.Length)
                    if ($mutated -eq $line) { continue }
                    $copy = $lines.Clone(); $copy[$i] = $mutated
                    [IO.File]::WriteAllText($file.FullName, ($copy -join "`n"), $utf8)
                    $total++
                    if ((Test-Mutant) -eq 'SOBREVIVE') {
                        $survivors += "$($file.Name):$($i + 1)  [$($line.Trim())]  ->  [$($mutated.Trim())]"
                        Write-Host "SOBREVIVE $($survivors[-1])" -ForegroundColor Red
                    }
                }
            }
        }
    } finally {
        [IO.File]::WriteAllText($file.FullName, $original, $utf8)
    }
}
Write-Host "Mutantes: $total, sobreviven: $($survivors.Count)"
if ($survivors.Count) { exit 1 }
