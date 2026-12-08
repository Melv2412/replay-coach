@echo off
chcp 65001 >nul
title Projet 2 - Simulateur capteur (dribble)
echo Rejoue la session du dribble (demo\capteur\session-dribble.txt) vers le service IoT.
echo Lancer d'abord 1-lancer-service-iot.bat.
echo.
java -Dstdout.encoding=UTF-8 -cp "%~dp0projet2-iot-service.jar" ci.esatic.projet2.iotservice.prototype.SimulateurCapteur --fichier "%~dp0..\demo\capteur\session-dribble.txt" 127.0.0.1 4210
pause
