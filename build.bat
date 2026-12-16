@echo off
cd /d "%~dp0"
set PATH=C:\Program Files\Eclipse Adoptium\jdk-8.0.504.1-hotspot\bin;%PATH%

echo. | call recompile.bat

if exist tmpjar rmdir /s /q tmpjar
mkdir tmpjar
cd tmpjar
jar xf "C:\Users\Diego\.taqen\game\versions\1.8.9\1.8.9.jar"
rmdir /s /q META-INF
xcopy /s /y /q ..\bin\minecraft\* .
jar cf ..\ktqsis-client.jar .
cd ..
rmdir /s /q tmpjar
echo.
echo Listo: %CD%\ktqsis-client.jar
pause