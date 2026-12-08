@echo off
chcp 65001 >nul
title Replay Coach - Service IoT
call "%~dp0trouver-java.bat"
if not defined JAVA_EXE (
  echo [ERREUR] Aucun Java 21 ou plus recent trouve sur ce PC.
  pause
  exit /b 1
)
echo Service IoT (microservice optionnel). Laisser cette fenetre ouverte, Ctrl+C pour l'arreter.
echo Java utilise : %JAVA_EXE%
echo.
"%JAVA_EXE%" -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar "%~dp0projet2-iot-service.jar" %*
echo.
pause
