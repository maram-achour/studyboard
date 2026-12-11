@echo off
REM Lance StudyBoard sans Maven : compile avec javac (JDK 17+) puis demarre l'appli.
cd /d "%~dp0"
if not exist lib\gson-2.10.1.jar (
  echo Telechargement des dependances dans lib\ ^(Maven requis, une seule fois^)...
  call mvn -q dependency:copy-dependencies -DoutputDirectory=lib -DincludeScope=runtime || (echo Installez Maven ou copiez les .jar dans lib\ & pause & exit /b 1)
)
if not exist out mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 -d out -cp "lib\*" @sources.txt || (echo Erreur de compilation & pause & exit /b 1)
del sources.txt
xcopy /s /y /q src\main\resources\* out\ >nul
java -cp "out;lib\*" com.studyboard.Launcher
