<# :
@echo off
cd /d "%~dp0"
set "MODO=%~1"
powershell -NoProfile -ExecutionPolicy Bypass -Command "& ([ScriptBlock]::Create((Get-Content -Raw -LiteralPath '%~f0')))"
pause
exit /b
#>
# Uso:  build.bat        -> compila solo lo que cambiaste
#       build.bat full   -> recompila todo

$jdk    = 'C:\Program Files\Eclipse Adoptium\jdk-8.0.504.1-hotspot\bin'
$src    = 'src\minecraft'
$bin    = 'bin\minecraft'
$estado = 'jar.estado'
$jar    = 'ktqsis-client.jar'
$env:PATH = "$jdk;$env:PATH"
$reloj = [Diagnostics.Stopwatch]::StartNew()

# Foto de los fuentes: ruta, fecha y tamano
$fuentes = @(Get-ChildItem $src -Recurse -Filter *.java)
$rutas = @{}
$foto = @(foreach ($f in $fuentes) {
    $rutas[$f.FullName] = $true
    '{0}|{1}|{2}' -f $f.FullName, $f.LastWriteTimeUtc.Ticks, $f.Length
})

$full = ($env:MODO -eq 'full') -or !(Test-Path $estado) -or !(Test-Path $jar) -or !(Test-Path "$bin\net\minecraft\client\main\Main.class")
$cambios = @()
if (!$full) {
    $antes = @{}
    foreach ($linea in Get-Content $estado -Encoding UTF8) {
        $antes[$linea] = $true
        # Si borraste, renombraste o moviste un archivo, se recompila todo
        if (!$rutas.ContainsKey($linea.Split('|')[0])) { $full = $true }
    }
    $cambios = @($foto | Where-Object { !$antes.ContainsKey($_) } | ForEach-Object { $_.Split('|')[0] })
}
if ($full) { $cambios = @($fuentes | ForEach-Object { $_.FullName }) }

if ($cambios.Count -eq 0) { Write-Host 'Sin cambios.'; return }

$inicio = [DateTime]::UtcNow.AddSeconds(-2)
$libs = 'jars\libraries'
if (!(Test-Path $libs)) { $libs = "$env:LOCALAPPDATA\Programs\TAQEN\data\game\libraries" }
$cp = @(Get-ChildItem $libs -Recurse -Filter *.jar | ForEach-Object { $_.FullName })

if ($full) {
    # Se compila aparte: si falla, las clases anteriores siguen intactas
    $salida = 'bin\nuevo'
    if (Test-Path $salida) { Remove-Item $salida -Recurse -Force }
    New-Item -ItemType Directory $salida | Out-Null
    $opciones = @('-J-Xms512m')
} else {
    $salida = $bin
    $cp = @((Resolve-Path $bin).Path) + $cp
    # Para pocos archivos la JVM arranca antes sin el optimizador pesado
    $opciones = @('-J-XX:TieredStopAtLevel=1')
}

Write-Host "Compilando $($cambios.Count) archivo(s)..."
# javac lee las rutas de un archivo para no pasarse del limite de la linea de comandos
$lineas = @('-cp', ('"' + ($cp -join ';').Replace('\', '/') + '"'))
$lineas += $cambios | ForEach-Object { '"' + $_.Replace('\', '/') + '"' }
[IO.File]::WriteAllLines("$PWD\javac.args", [string[]]$lineas, [Text.Encoding]::Default)

& javac $opciones '-g:source,lines' '-proc:none' -nowarn '-Xlint:-options' -source 1.8 -target 1.8 -sourcepath $src -d $salida '@javac.args'
$codigo = $LASTEXITCODE
Remove-Item javac.args
if ($codigo -ne 0) { Write-Host 'ERROR al compilar' -ForegroundColor Red; return }

if ($full) {
    if (Test-Path $bin) { Remove-Item $bin -Recurse -Force -ErrorAction Stop }
    Move-Item $salida $bin -ErrorAction Stop
}

Write-Host 'Actualizando el JAR...'
if ($full) {
    & jar cf $jar -C $bin .
    if ($LASTEXITCODE -ne 0) { Write-Host 'ERROR al crear el JAR (tienes el juego abierto?)' -ForegroundColor Red; return }
} else {
    # Solo se comprimen las clases recien compiladas; el resto del JAR se copia tal cual
    Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
    $base = (Resolve-Path $bin).Path + '\'
    $nuevas = @(Get-ChildItem $bin -Recurse -File | Where-Object { $_.LastWriteTimeUtc -ge $inicio })
    try {
        $zip = [IO.Compression.ZipFile]::Open("$PWD\$jar", 'Update')
        try {
            foreach ($f in $nuevas) {
                $nombre = $f.FullName.Substring($base.Length).Replace('\', '/')
                $vieja = $zip.GetEntry($nombre)
                if ($vieja) { $vieja.Delete() }
                [void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $f.FullName, $nombre)
            }
        } finally { $zip.Dispose() }
    } catch {
        Write-Host "ERROR al actualizar el JAR (tienes el juego abierto?): $_" -ForegroundColor Red
        return
    }
}

# Se guarda al final: si algo falla, la proxima vez se repite
Set-Content $estado $foto -Encoding UTF8
Write-Host ('Listo: {0} en {1:N1} s' -f $jar, $reloj.Elapsed.TotalSeconds) -ForegroundColor Green