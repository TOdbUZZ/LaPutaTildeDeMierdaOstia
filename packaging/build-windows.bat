@echo off
REM Genera el instalador GaleriaSecreta-1.0.exe  (requiere JDK 21 y WiX Toolset 3.x en el PATH)
cd /d "%~dp0.."
call mvn -q -DskipTests clean package || exit /b 1
if exist dist rmdir /s /q dist
jpackage --type exe --name GaleriaSecreta --app-version 1.0 ^
  --input target --main-jar GaleriaSecreta.jar --main-class secretgallery.Instalada ^
  --icon packaging\icono.ico --dest dist ^
  --win-menu --win-shortcut --win-dir-chooser --win-per-user-install ^
  --java-options "-Dfile.encoding=UTF-8" || exit /b 1
echo Listo: dist\GaleriaSecreta-1.0.exe
