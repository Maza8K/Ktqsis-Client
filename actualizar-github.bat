
@echo off
title Ktqsis Client - GitHub Update

cd /d "%~dp0"

echo ================================
echo       KTQSIS CLIENT
echo       GitHub Update
echo ================================

git add .

git commit -m "Actualizacion automatica"

git push

echo.
echo ================================
echo       Proceso finalizado
echo ================================

pause
