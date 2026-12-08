@echo off
chcp 65001 >nul
title Projet 2 - Simulateur capteur (tir en suspension)
echo Rejoue la session du tir (demo\capteur\session-tir.txt) vers le service IoT.
echo Lancer d'abord 1-lancer-service-iot.bat.
echo.
java -Dstdout.encoding=UTF-8 -cp "%~dp0projet2-iot-service.jar" ci.esatic.projet2.iotservice.prototype.SimulateurCapteur --fichier "%~dp0..\demo\capteur\session-tir.txt" 127.0.0.1 4210
pause
