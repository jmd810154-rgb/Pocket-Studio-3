# Pocket APK Studio — Gradle Wrapper

This template intentionally ships the wrapper specification files
(`gradle/wrapper/gradle-wrapper.properties`) but does NOT bundle
the binary `gradle-wrapper.jar` or the platform-specific scripts
(`gradlew`, `gradlew.bat`) because those binaries cannot be safely
delivered in a plain text/code generation pipeline.

To enable the wrapper for command-line builds:

```
cd PocketAPKStudio
gradle wrapper --gradle-version 8.9
```

This generates `gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar`.

For users opening the project in Android Studio: Android Studio will
prompt to "Use Gradle from: gradle-wrapper.properties" on first sync —
accept that and it will download the wrapper automatically.
