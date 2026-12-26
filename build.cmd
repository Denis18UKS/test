@echo off
setlocal
cd /d "%~dp0"
where py >nul 2>nul || (echo Install Python 3.12 from python.org first. & exit /b 1)
py -3.12 -m venv .venv || exit /b 1
call .venv\Scripts\activate.bat
python -m pip install -r requirements.txt "pyinstaller>=6,<7" || exit /b 1
python -m unittest discover -s tests -v || exit /b 1
if not exist tools mkdir tools
if exist "%ProgramFiles%\7-Zip\7z.exe" copy /Y "%ProgramFiles%\7-Zip\7z.exe" tools\ >nul
if exist "%ProgramFiles%\7-Zip\7z.dll" copy /Y "%ProgramFiles%\7-Zip\7z.dll" tools\ >nul
if exist "%ProgramFiles%\7-Zip\License.txt" copy /Y "%ProgramFiles%\7-Zip\License.txt" tools\ >nul
set "EXTRA="
if exist tools\7z.dll set "EXTRA=--add-data tools;tools"
python -m PyInstaller --noconfirm --clean --windowed --onedir --name SPModManager --add-data "ui;ui" --hidden-import clr --collect-all webview %EXTRA% main.py || exit /b 1
set "ISCC=%ProgramFiles(x86)%\Inno Setup 6\ISCC.exe"
if not exist "%ISCC%" set "ISCC=%ProgramFiles%\Inno Setup 6\ISCC.exe"
if not exist "%ISCC%" (echo Portable build: dist\SPModManager\SPModManager.exe & echo Install Inno Setup 6 to build setup EXE. & exit /b 1)
"%ISCC%" installer.iss || exit /b 1
echo Installer: output\SPModManager-Setup.exe
