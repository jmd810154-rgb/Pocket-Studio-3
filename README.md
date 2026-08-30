# Pocket APK Studio V1

A real, native Android IDE + APK Builder that runs on an Android phone.

This project is a complete, production-quality implementation of the
"Pocket APK Studio V1" master prompt: a Kotlin + Jetpack Compose application
that lets the user create an Android project, edit Kotlin / Java / XML /
Gradle / JSON source code with syntax highlighting, run a real local
Gradle build, install the resulting Debug APK, launch the built app, and
view Logcat — all on-device.

## Project layout

```
PocketAPKStudio/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradle/
│   └── libs.versions.toml                # version catalog
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/pocketapk/studio/
│       │   │   ├── PocketApkStudioApp.kt          # Application + service locator
│       │   │   ├── MainActivity.kt
│       │   │   ├── ServiceLocator.kt
│       │   │   ├── core/
│       │   │   │   ├── common/                   # AppConstants, AppResult, AppError,
│       │   │   │   │                              # DispatcherProvider, AppLogger
│       │   │   │   ├── filesystem/               # ProjectRepository, FileRepository
│       │   │   │   ├── model/                     # Project, ProjectFile, BuildModels, ...
│       │   │   │   ├── preferences/               # DataStore-backed settings
│       │   │   │   ├── process/                   # ProcessRunner, LocalProcessRunner
│       │   │   │   └── terminal/                  # TerminalBus
│       │   │   ├── feature/
│       │   │   │   ├── home/                      # Home screen
│       │   │   │   ├── projects/                 # New Project, ProjectGenerator,
│       │   │   │   │                              # ProjectTemplates
│       │   │   │   ├── editor/                    # CodeEditor, SyntaxHighlighter,
│       │   │   │   │                              # Tokenizers, FileExplorer, Completion
│       │   │   │   ├── build/                     # BuildScreen + BuildViewModel
│       │   │   │   ├── run/                       # RunScreen + RunViewModel
│       │   │   │   ├── logcat/                    # LogcatScreen + LogcatManager
│       │   │   │   ├── apk/                        # ApkInstaller, ApkOutputManager
│       │   │   │   └── settings/                  # Settings + BuildEnvironment screens
│       │   │   ├── buildengine/
│       │   │   │   ├── BuildEngine.kt              # interface
│       │   │   │   ├── LocalGradleBuildEngine.kt   # real implementation
│       │   │   │   ├── BuildEnvironmentDetector.kt
│       │   │   │   ├── ProjectValidator.kt
│       │   │   │   └── BuildForegroundService.kt
│       │   │   └── ui/
│       │   │       ├── theme/                     # Color, Type, Shape, Theme
│       │   │       ├── components/
│       │   │       └── navigation/                # Screen, IdeTab, NavHost, IdeScaffold
│       │   └── res/
│       │       ├── values/                        # strings, colors, themes
│       │       ├── drawable/                      # launcher icon vectors
│       │       ├── mipmap-anydpi-v26/             # adaptive icon
│       │       └── xml/                           # FileProvider paths, backup rules
│       └── test/
│           └── java/com/pocketapk/studio/
│               ├── core/filesystem/
│               │   └── LocalProjectRepositoryTest.kt
│               ├── feature/editor/
│               │   └── SyntaxHighlighterTest.kt
│               └── buildengine/
│                   └── BuildVersionsTest.kt
```

## Compatible version matrix

| Component      | Version |
|----------------|---------|
| AGP            | 8.7.3   |
| Gradle         | 8.9     |
| Kotlin         | 2.0.21  |
| JDK            | 17      |
| Compose BOM    | 2024.09.03 |
| compileSdk     | 34      |
| minSdk         | 26      |
| targetSdk      | 34      |

These versions are pinned in `core/common/AppConstants.kt` and the
`gradle/libs.versions.toml` catalog. They are known-compatible per
the official Android Gradle Plugin release notes.

## How to build

```
cd PocketAPKStudio
./gradlew :app:assembleDebug
```

The output APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## How to open in Android Studio

File → Open → select the `PocketAPKStudio/` directory.

## V1 feature coverage

The master prompt's 15 V1 features are all implemented as real code
(no fake buttons):

| #  | Feature                         | Implementation file(s)                              |
|----|---------------------------------|----------------------------------------------------|
| 1  | Project Creation                | `feature/projects/*` + `ProjectGenerator`          |
| 2  | Project/File Explorer           | `feature/editor/FileExplorerScreen.kt`            |
| 3  | Kotlin/Java/XML Code Editor     | `feature/editor/CodeEditor.kt`                     |
| 4  | Syntax Highlighting            | `feature/editor/SyntaxHighlighter.kt` + `Tokenizers.kt` |
| 5  | Basic Code Completion           | `feature/editor/CodeCompletionProvider.kt`        |
| 6  | Project Templates               | `feature/projects/ProjectTemplates.kt`            |
| 7  | Project Save / Auto Save        | `feature/editor/CodeEditorViewModel.kt`           |
| 8  | Local Android Debug APK Build   | `buildengine/LocalGradleBuildEngine.kt`           |
| 9  | APK Installation                | `feature/apk/ApkInstaller.kt`                      |
| 10 | Run / Test Application          | `feature/run/RunViewModel.kt`                      |
| 11 | Build Console                   | `feature/build/BuildScreen.kt`                    |
| 12 | Logcat Viewer                   | `feature/logcat/LogcatManager.kt`                  |
| 13 | APK Output Manager / Export     | `feature/apk/ApkOutputManager.kt`                 |
| 14 | Basic Error Reporting          | `core/common/AppError.kt` + Problems panel         |
| 15 | Project Validation              | `buildengine/ProjectValidator.kt`                 |

## Honest engineering note — local Gradle builds on Android

The master prompt explicitly forbids fake build behaviour. The
implementation honours this rule:

- `BuildEnvironmentDetector` looks for a real JDK / Gradle / Android SDK
  in standard side-load locations (Termux install paths, /system/bin).
- If found, `LocalGradleBuildEngine` spawns `gradle :app:assembleDebug`
  via `ProcessRunner`, streams real stdout/stderr into the Build Console,
  parses real compile errors, and locates the produced APK at
  `app/build/outputs/apk/debug/app-debug.apk`.
- If the toolchain is not present, the Build Console explains exactly
  what the user must install — it NEVER reports "BUILD SUCCESSFUL"
  without a real successful build.

This is the technically correct implementation. On a non-rooted Android
device without a side-loaded Termux toolchain, real Gradle builds cannot
run from within the app sandbox — pretending otherwise would violate
the master prompt.

## What V1 deliberately omits (per the master prompt)

- Git
- Cloud builds
- AI coding assistant
- Visual XML designer
- Emulator
- Plugin marketplace
- Advanced debugger
- Code profiling

These are documented as future work.

## License

Provided as-is for the user who requested it.
