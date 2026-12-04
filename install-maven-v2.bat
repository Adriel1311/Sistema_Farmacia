@echo off
chcp 65001 >nul
title Instalador Maven 3.9.6 para FarmaMed

echo ============================================================
echo  INSTALADOR MAVEN 3.9.6 (usuario, sin admin)
echo ============================================================
echo.

set "MAVEN_VERSION=3.9.6"
set "MAVEN_ZIP=apache-maven-%MAVEN_VERSION%-bin.zip"
set "MAVEN_URL=https://archive.apache.org/dist/maven/maven-3/%MAVEN_VERSION%/binaries/%MAVEN_ZIP%"
set "DEST=%USERPROFILE%\%MAVEN_ZIP%"
set "EXTRACT_DIR=%USERPROFILE%\apache-maven-%MAVEN_VERSION%"
set "MAVEN_BIN=%EXTRACT_DIR%\bin"
set "PS=C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe"

echo [1/5] Descargando Maven %MAVEN_VERSION%...
"%PS%" -Command "Invoke-WebRequest -Uri '%MAVEN_URL%' -OutFile '%DEST%' -UseBasicParsing"
if errorlevel 1 (
    echo ERROR: Fallo la descarga. Verifica conexion a internet.
    echo Intentando con curl.exe (Windows 10+)...
    curl.exe -L -o "%DEST%" "%MAVEN_URL%"
    if errorlevel 1 (
        echo ERROR: curl tambien fallo.
        pause
        exit /b 1
    )
)
echo Descarga OK.

echo.
echo [2/5] Descomprimiendo en %EXTRACT_DIR%...
if exist "%EXTRACT_DIR%" rmdir /s /q "%EXTRACT_DIR%"
"%PS%" -Command "Expand-Archive -Path '%DEST%' -DestinationPath '%USERPROFILE%' -Force"
if errorlevel 1 (
    echo ERROR: Fallo la descompresion.
    pause
    exit /b 1
)
echo Descompresion OK.

echo.
echo [3/5] Verificando instalacion...
if not exist "%MAVEN_BIN%\mvn.cmd" (
    echo ERROR: No se encontro mvn.cmd en %MAVEN_BIN%
    pause
    exit /b 1
)
echo mvn.cmd encontrado.

echo.
echo [4/5] Agregando al PATH del usuario...
"%PS%" -Command "$current = [Environment]::GetEnvironmentVariable('Path', 'User'); if ($current -notlike '*apache-maven-%MAVEN_VERSION%*') { [Environment]::SetEnvironmentVariable('Path', $current + ';%MAVEN_BIN%', 'User'); Write-Host 'PATH actualizado.' } else { Write-Host 'Ya estaba en PATH.' }"

echo.
echo [5/5] Limpiando archivo temporal...
del "%DEST%" 2>nul

echo.
echo ============================================================
echo  INSTALACION COMPLETADA
echo ============================================================
echo.
echo IMPORTANTE: 
echo 1. CIERRA ESTA VENTANA
echo 2. ABRE UNA NUEVA TERMINAL (cmd o PowerShell)
echo 3. Ejecuta: mvn -version
echo.
echo Debe mostrar: Apache Maven 3.9.6  |  Java version: 17.x.x
echo.
echo Despues compila tu backend:
echo   cd MedicPOS
echo   mvn clean compile
echo.
echo O usa: INICIAR-BACKEND.bat
echo.
pause