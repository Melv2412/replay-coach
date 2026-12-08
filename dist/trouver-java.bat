@echo off
rem Cherche un Java 21 ou plus recent et met son chemin dans JAVA_EXE (vide si aucun).
rem Ordre : JAVA_HOME, dossiers d'installation habituels, Java fourni avec Eclipse, puis le "java" du PATH.
set "JAVA_EXE="

if defined JAVA_HOME call :tester "%JAVA_HOME%\bin\java.exe"
if defined JAVA_EXE goto :eof

for /d %%d in ("%ProgramFiles%\Java\jdk-*" "%ProgramFiles%\Eclipse Adoptium\jdk-*" "%ProgramFiles%\Microsoft\jdk-*" "%ProgramFiles%\Zulu\zulu-*" "%ProgramFiles%\BellSoft\LibericaJDK-*" "%ProgramFiles%\Amazon Corretto\jdk*") do (
  if not defined JAVA_EXE call :tester "%%~d\bin\java.exe"
)
if defined JAVA_EXE goto :eof

for /d %%e in ("%USERPROFILE%\eclipse\*") do (
  for /d %%p in ("%%~e\eclipse\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.*") do (
    if not defined JAVA_EXE call :tester "%%~p\jre\bin\java.exe"
  )
)
if defined JAVA_EXE goto :eof

call :tester java
goto :eof

:tester
if not "%~1"=="java" if not exist "%~1" goto :eof
"%~1" -version 2>&1 | findstr /r /c:"version \"2[1-9]" /c:"version \"[3-9][0-9]" >nul
if not errorlevel 1 set "JAVA_EXE=%~1"
goto :eof
