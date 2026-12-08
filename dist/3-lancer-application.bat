@echo off
chcp 65001 >nul
title Replay Coach
call "%~dp0trouver-java.bat"
if not defined JAVA_EXE (
  echo [ERREUR] Aucun Java 21 ou plus recent trouve sur ce PC.
  echo Java actuel :
  java -version
  echo Installe un JDK 21+ ou definis JAVA_HOME vers lui.
  pause
  exit /b 1
)
echo Java utilise : %JAVA_EXE%
echo Lancement de l'application... ^(laisser cette fenetre ouverte^)
"%JAVA_EXE%" -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar "%~dp0projet2-app.jar"
if errorlevel 1 (
  echo.
  echo [ERREUR] L'application s'est arretee avec une erreur ^(message ci-dessus^).
  pause
)
