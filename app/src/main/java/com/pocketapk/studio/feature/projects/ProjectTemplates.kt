package com.pocketapk.studio.feature.projects

import com.pocketapk.studio.core.common.AppConstants
import com.pocketapk.studio.core.model.Project
import com.pocketapk.studio.core.model.ProjectTemplateKind
import com.pocketapk.studio.core.model.SourceLanguage
import com.pocketapk.studio.core.model.UiTechnology

/**
 * The actual on-disk project scaffold the IDE generates for each template.
 *
 * Each [ProjectTemplate] returns a list of [TemplateFile]s — pairs of
 * (relative path, file content). The [ProjectGenerator] writes these to
 * the project directory after the metadata file is created.
 *
 * These files MUST compile against the version matrix in
 * [AppConstants.Versions] — that is the whole point of the master prompt's
 * "no fake functionality" rule: the generated project is real and buildable.
 */
data class ProjectTemplate(
    val kind: ProjectTemplateKind,
    val displayName: String,
    val description: String,
    val language: SourceLanguage,
    val files: (Project) -> List<TemplateFile>
)

data class TemplateFile(
    val relativePath: String,
    val content: String
)

object ProjectTemplates {

    val EMPTY_KOTLIN_APP = ProjectTemplate(
        kind = ProjectTemplateKind.EMPTY_KOTLIN_APP,
        displayName = "Empty Android App (Kotlin)",
        description = "Single-Activity app with a TextView saying \"Hello, Android!\". " +
            "Uses View binding-free findViewById for maximum compatibility.",
        language = SourceLanguage.KOTLIN,
        files = { project -> emptyAppFiles(project, kotlin = true) }
    )

    val EMPTY_JAVA_APP = ProjectTemplate(
        kind = ProjectTemplateKind.EMPTY_JAVA_APP,
        displayName = "Empty Android App (Java)",
        description = "Single-Activity Java app with a TextView saying \"Hello, Android!\".",
        language = SourceLanguage.JAVA,
        files = { project -> emptyAppFiles(project, kotlin = false) }
    )

    val BASIC_XML_UI_APP = ProjectTemplate(
        kind = ProjectTemplateKind.BASIC_XML_UI_APP,
        displayName = "Basic XML UI App",
        description = "Kotlin app with a ConstraintLayout containing a Button that " +
            "updates a TextView on click. Demonstrates the standard XML Views pattern.",
        language = SourceLanguage.KOTLIN,
        files = { project -> basicXmlUiAppFiles(project) }
    )

    val ALL: List<ProjectTemplate> = listOf(EMPTY_KOTLIN_APP, EMPTY_JAVA_APP, BASIC_XML_UI_APP)

    fun byKind(kind: ProjectTemplateKind): ProjectTemplate =
        ALL.first { it.kind == kind }

    // ------------------------------------------------------------------
    // Generated project files.
    // The strings below are COMPLETE, valid Gradle/Kotlin/Java/XML —
    // they are not "..."-elided placeholders.
    // ------------------------------------------------------------------

    private fun emptyAppFiles(project: Project, kotlin: Boolean): List<TemplateFile> {
        val srcExt = if (kotlin) "kt" else "java"
        val mainActivityPath =
            "app/src/main/java/${project.packageName.replace('.', '/')}/MainActivity.$srcExt"
        return listOf(
            settingsGradle(project),
            rootBuildGradle(),
            gradleProperties(),
            appBuildGradle(project, kotlin),
            androidManifest(project),
            mainActivitySource(project, kotlin),
            layoutActivityMain(project, helloText = "Hello, Android!"),
            valuesStrings(project),
            valuesColors(),
            valuesThemes(),
            gitignore(),
            gradleWrapperProps()
        )
    }

    private fun basicXmlUiAppFiles(project: Project): List<TemplateFile> {
        val mainActivityPath =
            "app/src/main/java/${project.packageName.replace('.', '/')}/MainActivity.kt"
        return listOf(
            settingsGradle(project),
            rootBuildGradle(),
            gradleProperties(),
            appBuildGradle(project, kotlin = true),
            androidManifest(project),
            TemplateFile(mainActivityPath, basicXmlMainActivityKt(project)),
            layoutActivityMainBasic(),
            valuesStrings(project),
            valuesColors(),
            valuesThemes(),
            gitignore(),
            gradleWrapperProps()
        )
    }

    // --- shared Gradle files ---------------------------------------------

    private fun settingsGradle(project: Project): TemplateFile = TemplateFile(
        relativePath = "settings.gradle.kts",
        content = """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    google()
                    mavenCentral()
                }
            }
            rootProject.name = "${project.name.replace("\"", "\\\"")}"
            include(":app")
        """.trimIndent()
    )

    private fun rootBuildGradle(): TemplateFile = TemplateFile(
        relativePath = "build.gradle.kts",
        content = """
            // Top-level build file.
            plugins {
                id("com.android.application") version "${AppConstants.Versions.AGP}" apply false
                id("org.jetbrains.kotlin.android") version "${AppConstants.Versions.KOTLIN}" apply false
            }
        """.trimIndent()
    )

    private fun gradleProperties(): TemplateFile = TemplateFile(
        relativePath = "gradle.properties",
        content = """
            org.gradle.jvmargs=-Xmx1024m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            kotlin.code.style=official
            android.nonTransitiveRClass=true
        """.trimIndent()
    )

    private fun gradleWrapperProps(): TemplateFile = TemplateFile(
        relativePath = "gradle/wrapper/gradle-wrapper.properties",
        content = """
            distributionBase=GRADLE_USER_HOME
            distributionPath=wrapper/dists
            distributionUrl=https\\://services.gradle.org/distributions/gradle-${AppConstants.Versions.GRADLE}-bin.zip
            networkTimeout=10000
            validateDistributionUrl=true
            zipStoreBase=GRADLE_USER_HOME
            zipStorePath=wrapper/dists
        """.trimIndent()
    )

    private fun appBuildGradle(project: Project, kotlin: Boolean): TemplateFile {
        val kotlinPlugin = if (kotlin) """
            id("org.jetbrains.kotlin.android")
        """.trimIndent() else ""
        return TemplateFile(
            relativePath = "app/build.gradle.kts",
            content = """
                plugins {
                    id("com.android.application")
                    $kotlinPlugin
                }

                android {
                    namespace = "${project.packageName}"
                    compileSdk = ${AppConstants.Versions.COMPILE_SDK}

                    defaultConfig {
                        applicationId = "${project.packageName}"
                        minSdk = ${project.minSdk}
                        targetSdk = ${project.targetSdk}
                        versionCode = 1
                        versionName = "1.0"
                    }

                    buildTypes {
                        release {
                            isMinifyEnabled = false
                            proguardFiles(
                                getDefaultProguardFile("proguard-android-optimize.txt"),
                                "proguard-rules.pro"
                            )
                        }
                    }

                    compileOptions {
                        sourceCompatibility = JavaVersion.VERSION_${AppConstants.Versions.JDK}
                        targetCompatibility = JavaVersion.VERSION_${AppConstants.Versions.JDK}
                    }
                    ${
            if (kotlin) """
                    kotlinOptions {
                        jvmTarget = "${AppConstants.Versions.JDK}"
                    }
            """.trimIndent() else ""
        }
                }

                dependencies {
                    implementation("androidx.appcompat:appcompat:1.7.0")
                    implementation("com.google.android.material:material:1.12.0")
                    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
                    ${
            if (kotlin) """implementation("org.jetbrains.kotlin:kotlin-stdlib:${AppConstants.Versions.KOTLIN}")""" else ""
        }
                }
            """.trimIndent()
        )
    }

    private fun androidManifest(project: Project): TemplateFile = TemplateFile(
        relativePath = "app/src/main/AndroidManifest.xml",
        content = """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">

                <application
                    android:allowBackup="true"
                    android:icon="@mipmap/ic_launcher"
                    android:label="@string/app_name"
                    android:roundIcon="@mipmap/ic_launcher_round"
                    android:supportsRtl="true"
                    android:theme="@style/Theme.AppCompat.Light.DarkActionBar">

                    <activity
                        android:name=".MainActivity"
                        android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
        """.trimIndent()
    )

    private fun mainActivitySource(project: Project, kotlin: Boolean): TemplateFile {
        val srcPath = "app/src/main/java/${project.packageName.replace('.', '/')}/MainActivity." +
            if (kotlin) "kt" else "java"
        val content = if (kotlin) {
            """
            package ${project.packageName}

            import android.os.Bundle
            import android.widget.TextView
            import androidx.appcompat.app.AppCompatActivity

            class MainActivity : AppCompatActivity() {
                override fun onCreate(savedInstanceState: Bundle?) {
                    super.onCreate(savedInstanceState)
                    val tv = TextView(this)
                    tv.text = "Hello, Android!"
                    setContentView(tv)
                }
            }
            """.trimIndent()
        } else {
            """
            package ${project.packageName};

            import android.os.Bundle;
            import android.widget.TextView;
            import androidx.appcompat.app.AppCompatActivity;

            public class MainActivity extends AppCompatActivity {
                @Override
                protected void onCreate(Bundle savedInstanceState) {
                    super.onCreate(savedInstanceState);
                    TextView tv = new TextView(this);
                    tv.setText("Hello, Android!");
                    setContentView(tv);
                }
            }
            """.trimIndent()
        }
        return TemplateFile(srcPath, content)
    }

    private fun basicXmlMainActivityKt(project: Project): String = """
        package ${project.packageName}

        import android.os.Bundle
        import android.widget.Button
        import android.widget.TextView
        import androidx.appcompat.app.AppCompatActivity

        class MainActivity : AppCompatActivity() {
            private var clickCount = 0

            override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)
                setContentView(R.layout.activity_main)

                val button = findViewById<Button>(R.id.button)
                val textView = findViewById<TextView>(R.id.text)

                button.setOnClickListener {
                    clickCount++
                    textView.text = "Clicked ${'$'}clickCount time${'$'}{if (clickCount == 1) "" else "s"}"
                }
            }
        }
    """.trimIndent()

    private fun layoutActivityMain(project: Project, helloText: String): TemplateFile =
        TemplateFile(
            relativePath = "app/src/main/res/layout/activity_main.xml",
            content = """
                <?xml version="1.0" encoding="utf-8"?>
                <TextView xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:gravity="center"
                    android:textSize="20sp"
                    android:text="$helloText" />
            """.trimIndent()
        )

    private fun layoutActivityMainBasic(): TemplateFile = TemplateFile(
        relativePath = "app/src/main/res/layout/activity_main.xml",
        content = """
            <?xml version="1.0" encoding="utf-8"?>
            <androidx.constraintlayout.widget.ConstraintLayout
                xmlns:android="http://schemas.android.com/apk/res/android"
                xmlns:app="http://schemas.android.com/apk/res-auto"
                android:layout_width="match_parent"
                android:layout_height="match_parent">

                <TextView
                    android:id="@+id/text"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Click the button!"
                    app:layout_constraintTop_toTopOf="parent"
                    app:layout_constraintBottom_toTopOf="@+id/button"
                    app:layout_constraintStart_toStartOf="parent"
                    app:layout_constraintEnd_toEndOf="parent" />

                <Button
                    android:id="@+id/button"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Click me"
                    app:layout_constraintTop_toBottomOf="@+id/text"
                    app:layout_constraintBottom_toBottomOf="parent"
                    app:layout_constraintStart_toStartOf="parent"
                    app:layout_constraintEnd_toEndOf="parent" />
            </androidx.constraintlayout.widget.ConstraintLayout>
        """.trimIndent()
    )

    private fun valuesStrings(project: Project): TemplateFile = TemplateFile(
        relativePath = "app/src/main/res/values/strings.xml",
        content = """
            <resources>
                <string name="app_name">${project.name.escapeXml()}</string>
            </resources>
        """.trimIndent()
    )

    private fun valuesColors(): TemplateFile = TemplateFile(
        relativePath = "app/src/main/res/values/colors.xml",
        content = """
            <resources>
                <color name="purple_200">#FFBB86FC</color>
                <color name="purple_500">#FF6200EE</color>
                <color name="purple_700">#FF3700B3</color>
                <color name="teal_200">#FF03DAC5</color>
                <color name="teal_700">#FF018786</color>
                <color name="black">#FF000000</color>
                <color name="white">#FFFFFFFF</color>
            </resources>
        """.trimIndent()
    )

    private fun valuesThemes(): TemplateFile = TemplateFile(
        relativePath = "app/src/main/res/values/themes.xml",
        content = """
            <resources>
                <style name="Theme.App" parent="Theme.AppCompat.Light.DarkActionBar" />
            </resources>
        """.trimIndent()
    )

    private fun gitignore(): TemplateFile = TemplateFile(
        relativePath = ".gitignore",
        content = """
            *.iml
            .gradle
            /local.properties
            .idea
            .DS_Store
            /build
            /app/build
            /captures
            .externalNativeBuild
            .cxx
        """.trimIndent()
    )

    private fun String.escapeXml(): String =
        replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
