@echo off
rem Startet Sweet Home 3D mit den Home-Deluxe-Verbesserungen
start "" "%~dp0tools\jdk-17.0.21.1+2\bin\javaw.exe" -Xmx2g -jar "%~dp0app\SweetHome3D-HomeDeluxe.jar" %*
