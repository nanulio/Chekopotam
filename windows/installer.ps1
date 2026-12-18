param([string]$Compiler = 'ISCC.exe')
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
Copy-Item README.md build\Chekopotam-0.4.2\README.md
& $Compiler /Qp setup.iss
exit $LASTEXITCODE
