@echo off
rem Runs the dev client with the smoke test (smoketest\) of the Chameleon mod.
rem The client options come from tools\dev-options.txt. The world of the test is recreated on every run; screenshots
rem end up in run\screenshots and the game log in run\logs. Usage: tools\run-smoketest.cmd
setlocal
cd /d "%~dp0.."
if not exist "run" mkdir "run"
copy /y "tools\dev-options.txt" "run\options.txt" >nul
if exist "run\saves\chameleon-smoketest" rmdir /s /q "run\saves\chameleon-smoketest"
call tools\gradle.cmd runClient --console=plain %*
endlocal
