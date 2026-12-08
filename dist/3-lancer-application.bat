@echo off
chcp 65001 >nul
rem javaw : pas de fenetre noire. L'application fonctionne avec ou sans le service IoT.
start "" javaw -jar "%~dp0projet2-app.jar"
