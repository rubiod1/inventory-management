@echo off
REM Script de compilacion y ejecucion del Sistema Detector de Fallos
REM Compatible con Windows

setlocal enabledelayedexpansion

echo.
echo ================================================================================
echo SISTEMA DETECTOR DE FALLOS - Script de Ejecucion
echo ================================================================================
echo.

REM Verificar que Java 21 esta instalado
echo [1] Verificando Java 21...
java -version 2>&1 | find "21" >nul
if errorlevel 1 (
    echo.
    echo ERROR: Java 21 no encontrado. Por favor instale Java 21+
    echo Descargue desde: https://www.oracle.com/java/technologies/
    echo.
    pause
    exit /b 1
)
echo ✓ Java 21 detectado

REM Crear directorio de salida
echo.
echo [2] Preparando directorios...
if not exist "target\classes" mkdir target\classes
echo ✓ Directorio target/classes listo

REM Compilar
echo.
echo [3] Compilando codigo Java...
javac -d target\classes -encoding UTF-8 src\main\java\com\vass\pedidos\*.java
if errorlevel 1 (
    echo.
    echo ERROR: Compilacion fallida
    echo.
    pause
    exit /b 1
)
echo ✓ Compilacion exitosa

REM Ejecutar
echo.
echo [4] Ejecutando prueba del ASR...
echo.
echo ================================================================================
timeout /t 2 /nobreak >nul
java -cp target\classes com.vass.pedidos.SistemaDetectorFallos
echo ================================================================================
echo.
echo ✓ Ejecucion completada
echo.
pause
