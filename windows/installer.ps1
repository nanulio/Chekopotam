param([string]$Compiler = 'ISCC.exe')
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
Add-Type -AssemblyName System.Drawing
$image = [Drawing.Image]::FromFile("$PSScriptRoot\icon.png")
$bitmap = [Drawing.Bitmap]::new($image,256,256)
$png = [IO.MemoryStream]::new()
$bitmap.Save($png,[Drawing.Imaging.ImageFormat]::Png)
$writer = [IO.BinaryWriter]::new([IO.File]::Create("$PSScriptRoot\build\hippo.ico"))
try {
    $writer.Write([byte[]](0,0,1,0,1,0,0,0,0,0,1,0,32,0))
    $writer.Write([int]$png.Length)
    $writer.Write([int]22)
    $writer.Write($png.ToArray())
} finally {
    $writer.Dispose()
    $bitmap.Dispose()
    $image.Dispose()
    $png.Dispose()
}
Copy-Item README.md build\Chekopotam-0.4.0\README.md
& $Compiler /Qp setup.iss
exit $LASTEXITCODE
