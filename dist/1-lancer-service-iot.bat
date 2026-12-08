@echo off
chcp 65001 >nul
title Projet 2 - Service IoT
echo Service IoT (microservice optionnel). Laisser cette fenetre ouverte.
echo Ctrl+C pour l'arreter.
echo.
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar "%~dp0projet2-iot-service.jar" %*
echo.
pause
