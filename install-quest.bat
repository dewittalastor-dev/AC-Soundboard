@echo off
echo Checking for Quest 2...
adb devices
echo.
echo Installing AC Soundboard...
adb install -r app\build\outputs\apk\debug\app-debug.apk
echo.
echo If installation succeeded, open Library ^> Unknown Sources on Quest.
pause
