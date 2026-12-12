# Regenera src/main/resources/marfalso.png (icono 128x128: pixel art de 16x16 ampliado x8).
Add-Type -AssemblyName System.Drawing
$cell = 8
function C($hex) { [System.Drawing.ColorTranslator]::FromHtml($hex) }
$sky = C '#0e2147'; $sky2 = C '#17356b'; $sea = C '#1e63b5'; $wave = C '#5aa9f0'; $foam = C '#d7ecff'
$sand = C '#e3c98a'; $sponge = C '#f2d83a'; $spongeDark = C '#b89c1c'
$px = New-Object 'System.Drawing.Color[,]' 16, 16
for ($y = 0; $y -lt 16; $y++) { for ($x = 0; $x -lt 16; $x++) {
    $px[$x, $y] = if ($y -lt 3) { $sky } elseif ($y -lt 6) { $sky2 } elseif ($y -lt 13) { $sea } else { $sand }
} }
# horizonte en damero: el mar "falso" que se desvanece hacia el cielo
for ($x = 0; $x -lt 16; $x++) { if ($x % 2 -eq 0) { $px[$x, 6] = $sea } else { $px[$x, 6] = $sky2 } }
# olas
foreach ($p in @(@(2,8),@(3,8),@(9,9),@(10,9),@(5,11),@(6,11),@(12,8),@(13,8),@(1,12),@(14,11))) { $px[$p[0], $p[1]] = $wave }
foreach ($p in @(@(3,8),@(10,9),@(6,11))) { $px[$p[0], $p[1]] = $foam }
# la esponja marcadora, en el fondo
foreach ($p in @(@(7,13),@(8,13),@(7,14),@(8,14))) { $px[$p[0], $p[1]] = $sponge }
$px[8, 14] = $spongeDark; $px[7, 13] = $foam
$bmp = New-Object System.Drawing.Bitmap (16 * $cell), (16 * $cell)
for ($y = 0; $y -lt 16; $y++) { for ($x = 0; $x -lt 16; $x++) {
    for ($dy = 0; $dy -lt $cell; $dy++) { for ($dx = 0; $dx -lt $cell; $dx++) { $bmp.SetPixel($x * $cell + $dx, $y * $cell + $dy, ($px[$x, $y])) } }
} }
$out = Join-Path (Split-Path $PSScriptRoot) 'src\main\resources\marfalso.png'
$bmp.Save($out, [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
"$out $((Get-Item $out).Length) bytes"
