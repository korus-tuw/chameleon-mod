@echo off
rem Prints the signatures of Minecraft classes, to look up the API while developing (the sources are not unpacked).
rem Usage: tools\javap.cmd net.minecraft.client.Screenshot net.minecraft.client.Minecraft
setlocal enabledelayedexpansion
if exist "%~dp0jdk.cmd" call "%~dp0jdk.cmd"
set "ROOT=%~dp0.."
set "LOOM=%ROOT%\.gradle\loom-cache\minecraftMaven\net\minecraft"
set "MC="
for /f "tokens=2 delims==" %%v in ('findstr /b "minecraft_version=" "%ROOT%\gradle.properties"') do set "MC=%%v"
set "CP="
rem the loop variables are not named like the modifiers of for variables (d, f, n, p, x), so that the loops stay apart
for %%k in (common clientOnly) do (
  for /d %%e in ("%LOOM%\minecraft-%%k-*") do (
    for %%j in ("%%e\!MC!\minecraft-%%k-*.jar") do (
      echo %%~nj | findstr /e /c:"-sources" /c:"-javadoc" >nul
      if errorlevel 1 set "CP=!CP!;%%~fj"
    )
  )
)
"%JAVA_HOME%\bin\javap.exe" -cp "%CP:~1%" -p %*
endlocal
