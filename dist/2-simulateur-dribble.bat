@echo off
chcp 65001 >nul
title Replay Coach - Simulateur capteur (dribble)
call "%~dp0trouver-java.bat"
if not defined JAVA_EXE (
  echo [ERREUR] Aucun Java 21 ou plus recent trouve sur ce PC.
  pause
  exit /b 1
)
echo Rejoue demo\capteur\session-dribble.txt vers le service IoT (lancer d'abord 1-lancer-service-iot.bat).
echo.
"%JAVA_EXE%" -Dstdout.encoding=UTF-8 -cp "%~dp0projet2-iot-service.jar" ci.esatic.projet2.iotservice.prototype.SimulateurCapteur --fichier "%~dp0..\demo\capteur\session-dribble.txt" 127.0.0.1 4210
pause
