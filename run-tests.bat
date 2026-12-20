@echo off
rem Compiles the application and the JUnit 4 tests and runs every test without Maven
rem (needs JDK 11+). JUnit and Hamcrest are included in lib\.
setlocal enabledelayedexpansion
cd /d "%~dp0"
set LIBS=lib\junit-4.13.2.jar;lib\hamcrest-core-1.3.jar
if exist build rmdir /s /q build
mkdir build\classes build\test-classes
dir /s /b src\main\java\*.java > build\sources.txt
dir /s /b src\test\java\*.java > build\test-sources.txt
javac --release 11 -encoding UTF-8 -d build\classes @build\sources.txt || exit /b 1
javac --release 11 -encoding UTF-8 -d build\test-classes -cp "build\classes;%LIBS%" @build\test-sources.txt || exit /b 1
set TESTS=
for /r src\test\java %%f in (*Test.java) do (
  set "F=%%f"
  set "F=!F:%CD%\src\test\java\=!"
  set "F=!F:.java=!"
  set "F=!F:\=.!"
  set "TESTS=!TESTS! !F!"
)
java -cp "build\classes;build\test-classes;%LIBS%" org.junit.runner.JUnitCore %TESTS%
