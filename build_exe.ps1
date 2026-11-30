$ErrorActionPreference = 'Stop'

$raiz = $PSScriptRoot
$entrada = Join-Path $raiz 'build\exe-input'
$destino = Join-Path $raiz 'build\dist'
$nombreApp = 'CienciasII'

# Localiza el JDK (javac no siempre está en PATH).
$javac = (Get-Command javac -ErrorAction SilentlyContinue).Source
if (-not $javac) {
    $javac = 'C:\Program Files\Java\jdk-26.0.2\bin\javac.exe'
}
$jdkBin = Split-Path $javac -Parent

# El javapath de Oracle no incluye jar/jpackage; busca el JDK completo.
if (-not (Test-Path (Join-Path $jdkBin 'jar.exe'))) {
    $candidatos = @(
        'C:\Program Files\Java\jdk-26.0.2\bin',
        'C:\Program Files\Java\latest\bin'
    )
    foreach ($candidato in $candidatos) {
        if ((Test-Path (Join-Path $candidato 'jar.exe')) -and
            (Test-Path (Join-Path $candidato 'jpackage.exe'))) {
            $jdkBin = $candidato
            break
        }
    }
}
$jar = Join-Path $jdkBin 'jar.exe'
$jpackage = Join-Path $jdkBin 'jpackage.exe'

if (-not (Test-Path $javac)) { throw "No se encontro javac en: $javac" }
if (-not (Test-Path $jar)) { throw "No se encontro jar en: $jar" }
if (-not (Test-Path $jpackage)) { throw "No se encontro jpackage en: $jpackage" }

# 1) Compila el código fuente.
Write-Host 'Compilando el proyecto...'
& $javac -encoding UTF-8 -d (Join-Path $raiz 'out') `
    (Get-ChildItem -Path $raiz -Recurse -Filter *.java).FullName
if ($LASTEXITCODE -ne 0) { throw 'La compilación falló.' }

# 2) Prepara la entrada de jpackage.
if (Test-Path $entrada) { Remove-Item $entrada -Recurse -Force }
New-Item -ItemType Directory -Path $entrada -Force | Out-Null
$jarApp = Join-Path $entrada "$nombreApp.jar"
& $jar --create --file $jarApp --main-class Main -C (Join-Path $raiz 'out') .
if ($LASTEXITCODE -ne 0) { throw 'No se pudo crear el JAR ejecutable.' }

# 3) Crea la imagen de aplicación con runtime incluido.
if (Test-Path $destino) { Remove-Item $destino -Recurse -Force }
New-Item -ItemType Directory -Path $destino -Force | Out-Null
& $jpackage `
    --type app-image `
    --name $nombreApp `
    --vendor 'Ciencias II' `
    --app-version '1.0' `
    --input $entrada `
    --main-jar "$nombreApp.jar" `
    --main-class Main `
    --dest $destino `
    --win-console `
    --java-options '-Dstdout.encoding=UTF-8' `
    --java-options '-Dfile.encoding=UTF-8'
if ($LASTEXITCODE -ne 0) { throw 'jpackage no pudo generar la aplicación.' }

# 4) ServidorWeb busca View/web respecto al directorio del ejecutable.
$appImage = Join-Path $destino $nombreApp
Copy-Item -Path (Join-Path $raiz 'View\web') `
    -Destination (Join-Path $appImage 'View\web') -Recurse -Force

# 5) Zip listo para distribuir.
$zip = Join-Path $destino "$nombreApp.zip"
Compress-Archive -Path (Join-Path $appImage '*') -DestinationPath $zip -Force

Write-Host ''
Write-Host 'PAQUETE LISTO'
Write-Host "EXE: $appImage\$nombreApp.exe"
Write-Host "ZIP: $zip"
