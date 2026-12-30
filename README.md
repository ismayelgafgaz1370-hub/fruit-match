# Fruit Match — Native Android

Fruit Match is a fully native Android memory game written in Kotlin with Jetpack Compose. It does not use HTML, JavaScript, WebView, or a web-to-app wrapper.

## Build an APK

- Open this repository in Android Studio.
- Let Gradle sync finish.
- Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
- The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

You can also build from a terminal with Gradle 8.9 and JDK 17:

```bash
gradle assembleDebug
```

A GitHub Actions workflow also builds the debug APK and publishes it as a downloadable artifact whenever code is pushed to `main`.

## Features

- Native Android UI with Jetpack Compose
- Kotlin game logic using a ViewModel
- Offline gameplay
- Increasing difficulty across levels
- Progress saved on device with DataStore
- No timer and no network permission required

Package name: `com.fruitmatch.app`
Minimum Android version: Android 6.0 (API 23)
