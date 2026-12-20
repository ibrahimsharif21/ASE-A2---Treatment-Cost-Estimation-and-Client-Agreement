@echo off
rem Compiles and runs the demonstration without Maven or NetBeans (needs JDK 11+).
rem Usage: run-demo.bat          (scenario demo)
rem        run-demo.bat --ocl    (print the OCL specification)
cd /d "%~dp0"
if exist build\classes rmdir /s /q build\classes
mkdir build\classes
dir /s /b src\main\java\*.java > build\sources.txt
javac --release 11 -encoding UTF-8 -d build\classes @build\sources.txt || exit /b 1
java -cp build\classes lhm.app.Main %*
