@echo off
where pythonw.exe >nul 2>&1
if errorlevel 1 goto console
start "" pythonw.exe "%~dp0temperature_ui.py" --port COM3
exit /b
:console
python "%~dp0temperature_ui.py" --port COM3
if errorlevel 1 pause
