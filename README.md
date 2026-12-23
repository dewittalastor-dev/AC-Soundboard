# AC Soundboard — Quest 2

A minimal Android soundboard project for Meta Quest 2. It includes built-in test tones, audio-file import, volume control, and Stop All.

## Important voice-chat limitation

This app plays audio using Android's normal media output. It does **not** inject audio into Animal Company's microphone internally. Quest 2 support for external microphone input is hardware/OS dependent; Meta's documented Quest 2 headphone compatibility does not guarantee microphone input through a USB-C adapter. Test the exact audio interface and Quest OS before buying hardware. A practical setup may require a USB-C audio interface or an external mixer/interface that presents a microphone-compatible input to the headset.

The app cannot silently bypass Android/Quest microphone privacy controls or take over another app's microphone.

## Build on Windows

1. Install Android Studio: https://developer.android.com/studio
2. Open this folder in Android Studio.
3. Let Gradle sync. If prompted, install Android SDK Platform 35 and a compatible JDK (17).
4. Choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. APK output: `app\build\outputs\apk\debug\app-debug.apk`

You can also build from a terminal in this folder (with Gradle installed):
```powershell
gradle assembleDebug
```

## Install with Windows ADB

1. Enable Developer Mode for the Quest in the Meta Horizon phone app.
2. Install the Meta/Oculus ADB driver on Windows.
3. Connect Quest 2 using a USB-C data cable.
4. Put on the headset and accept **Allow USB debugging**.
5. In PowerShell, run:
```powershell
adb devices
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```
6. On Quest, open **Library > Unknown Sources > AC Soundboard**.

## Use

- Select **+ IMPORT AUDIO** to choose an MP3/WAV/OGG file from the Quest file picker.
- Tap a sound tile to play it.
- Use the volume slider and **STOP ALL**.

## GitHub Actions

The included workflow builds a debug APK on GitHub when you push this project to a repository. The resulting APK is downloadable from the workflow run's Artifacts section.
