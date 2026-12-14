@echo off
setlocal
cd /d "%~dp0"
if exist build\classes rmdir /s /q build\classes
if exist build\test-classes rmdir /s /q build\test-classes
if not exist build mkdir build
mkdir build\classes
mkdir build\test-classes
dir /s /b src\main\java\*.java > build\main-sources.txt
javac --release 17 -Xlint:all -d build\classes @build\main-sources.txt
if errorlevel 1 exit /b 1
dir /s /b src\test\java\*.java > build\test-sources.txt
javac --release 17 -Xlint:all -cp build\classes -d build\test-classes @build\test-sources.txt
if errorlevel 1 exit /b 1
java -cp build\classes;build\test-classes com.medishare.AppSelfTest
if errorlevel 1 exit /b 1
echo.
echo MediShare source verification completed successfully.
endlocal
