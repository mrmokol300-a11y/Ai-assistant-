# M R TANVIR JARVIS — v1

This is the first native Android prototype.

## Included
- Premium dark/cyan Jetpack Compose dashboard
- Bengali speech recognition through Android SpeechRecognizer
- Text-to-speech using the best installed Bengali voice available on the device
- Basic voice commands: time, date, YouTube search, Google search, Chrome, assistant identity
- GitHub Actions workflow to build a debug APK in the cloud

## Important limitations
- This is NOT yet a Gemini-powered assistant.
- This version listens only after tapping the microphone.
- Always-on "Hey Jarvis", background listening, contact calling, and advanced phone control are NOT implemented yet.
- Female voice depends on the installed Android TTS engine and available Bengali voices. Android may not offer a female Bengali voice; install/select a suitable voice in system Text-to-Speech settings if available.
- Speech recognition may require internet and a compatible recognition service.
- The app requests microphone permission only when you tap the microphone.

## Cloud APK build
1. Create a GitHub repository.
2. Upload all project files from this ZIP to the repository root.
3. Open the Actions tab.
4. Run "Build JARVIS APK" (or push to main).
5. Open the completed workflow run.
6. Download the `mrtanvir-jarvis-debug-apk` artifact.
7. Extract it and install `app-debug.apk` on your Android phone.

## Package
`com.mrtanvir.jarvis`

## Build settings
- JDK 17
- Gradle 8.9
- Android Gradle Plugin 8.7.3
- compileSdk 35
