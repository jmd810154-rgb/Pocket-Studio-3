# Pocket APK Studio — Build Engine Notes

This document explains, in honest engineering terms, how the local
Gradle build engine works (and does not work) on Android.

## TL;DR

On a non-rooted Android phone, an arbitrary application cannot execute
a real Gradle+AGP build of an Android project from within its sandbox.
The JDK, Gradle, and the Android SDK are not system tools on Android.

Pocket APK Studio's `LocalGradleBuildEngine` therefore:

1. **Detects** whether a side-loaded toolchain is present.
2. **Runs** Gradle via that toolchain if available.
3. **Honestly reports** missing components if not.

It NEVER reports "BUILD SUCCESSFUL" without a real successful build.

## Side-loading the toolchain (Termux)

The most reliable way to get a real Gradle build running on a non-rooted
phone is via Termux (F-Droid build recommended):

```
pkg install openjdk-17 gradle
sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"
export ANDROID_HOME=$HOME/android-sdk
```

`BuildEnvironmentDetector` checks the standard Termux paths:

- JDK:          `/data/data/com.termux/files/usr/bin/java`
- Gradle:       `/data/data/com.termux/files/usr/bin/gradle`
- Android SDK:  `/data/data/com.termux/files/home/android-sdk`

When all three are present, `BuildEngine.buildDebug()` runs:

```
gradle :app:assembleDebug --stacktrace
```

…and streams the stdout/stderr into the Build Console.

## What does NOT work on Android (and why we don't pretend otherwise)

- Running `gradle` from a regular Android app's working directory
  without a real JDK + SDK on the path.
- Bundling a JDK + Gradle + SDK inside our APK — too large for V1
  (JDK alone is ~150 MB; full SDK ~3 GB).
- Using `dex2oat` or `aapt2` directly without the SDK.

## Future V2 paths

- Bundle a minimal JRE + Gradle distribution inside the APK
  (would add ~80 MB to APK size).
- Add a cloud-build fallback (only when the user explicitly opts in).
- Use a real Kotlin LSP for code completion (V1 uses a curated symbol
  table — honest, but not full LSP).

These are explicitly V2 work and are NOT silently implemented in V1.
