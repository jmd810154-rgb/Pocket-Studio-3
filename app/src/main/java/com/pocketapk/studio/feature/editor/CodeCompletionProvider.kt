package com.pocketapk.studio.feature.editor

/**
 * V1 code completion. NOT a fake random-suggestion generator — the master
 * prompt explicitly forbids that. Instead we provide a curated, language-aware
 * symbol table that is genuinely useful for Android development:
 *
 *   - Kotlin / Java keywords
 *   - Common Android classes (Activity, TextView, Bundle, …)
 *   - Common Android method names on those classes (setText, setOnClickListener, …)
 *   - XML tags and attributes for Android resource XML
 *
 * The provider is wired so that future upgrades to a real Kotlin/Java LSP
 * can be dropped in behind the [CompletionProvider] interface without
 * touching the UI.
 */
interface CompletionProvider {
    fun suggest(prefix: String, language: Language, contextLine: String = ""): List<CompletionSuggestion>
}

data class CompletionSuggestion(
    val label: String,
    val insertText: String,
    val kind: Kind,
    val detail: String? = null
) {
    enum class Kind { KEYWORD, CLASS, METHOD, ATTRIBUTE, TAG, SNIPPET }
}

class DefaultCompletionProvider : CompletionProvider {

    override fun suggest(
        prefix: String,
        language: Language,
        contextLine: String
    ): List<CompletionSuggestion> {
        if (prefix.length < 2) return emptyList()
        val pool = when (language) {
            Language.KOTLIN, Language.JAVA -> kotlinAndAndroidPool
            Language.GRADLE_KTS, Language.GRADLE_GROOVY -> gradlePool
            Language.XML -> androidXmlPool
            Language.JSON -> jsonPool
            Language.PROPERTIES -> emptyList()
        }
        val lower = prefix.lowercase()
        return pool
            .filter { it.label.lowercase().startsWith(lower) }
            .take(20) // bound for the UI; never render 1000 entries on a phone
    }

    private val kotlinAndAndroidPool: List<CompletionSuggestion> = buildList {
        // Keywords
        listOf(
            "fun", "val", "var", "class", "object", "interface", "enum", "package",
            "import", "override", "private", "public", "internal", "protected",
            "companion", "init", "constructor", "this", "super", "return", "if",
            "else", "when", "for", "while", "do", "break", "continue", "in", "is",
            "as", "throw", "try", "catch", "finally", "null", "true", "false",
            "suspend", "inline", "reified", "data", "sealed", "abstract", "open",
            "const", "lateinit", "vararg", "operator", "infix", "tailrec"
        ).forEach {
            add(CompletionSuggestion(it, it, CompletionSuggestion.Kind.KEYWORD, "Kotlin keyword"))
        }
        // Built-in types
        listOf(
            "Int", "Long", "Short", "Byte", "Float", "Double", "Boolean", "Char",
            "String", "Unit", "Nothing", "Any", "List", "MutableList", "Set",
            "MutableSet", "Map", "MutableMap", "Array", "ByteArray", "IntArray",
            "Sequence", "Pair", "Triple", "Result", "Throwable", "Exception",
            "RuntimeException", "IllegalArgumentException", "IllegalStateException"
        ).forEach {
            add(CompletionSuggestion(it, it, CompletionSuggestion.Kind.CLASS, "Kotlin type"))
        }
        // Common Android classes — useful in MainActivity and similar
        val androidClasses = listOf(
            "Activity" to "android.app.Activity",
            "AppCompatActivity" to "androidx.appcompat.app.AppCompatActivity",
            "Fragment" to "androidx.fragment.app.Fragment",
            "FragmentActivity" to "androidx.fragment.app.FragmentActivity",
            "Context" to "android.content.Context",
            "Intent" to "android.content.Intent",
            "Bundle" to "android.os.Bundle",
            "View" to "android.view.View",
            "ViewGroup" to "android.view.ViewGroup",
            "TextView" to "android.widget.TextView",
            "Button" to "android.widget.Button",
            "ImageView" to "android.widget.ImageView",
            "EditText" to "android.widget.EditText",
            "RecyclerView" to "androidx.recyclerview.widget.RecyclerView",
            "LinearLayoutManager" to "androidx.recyclerview.widget.LinearLayoutManager",
            "ConstraintLayout" to "androidx.constraintlayout.widget.ConstraintLayout",
            "Log" to "android.util.Log",
            "Toast" to "android.widget.Toast",
            "ContentResolver" to "android.content.ContentResolver",
            "ContentValues" to "android.content.ContentValues",
            "Uri" to "android.net.Uri",
            "ViewModel" to "androidx.lifecycle.ViewModel",
            "LiveData" to "androidx.lifecycle.LiveData",
            "MutableLiveData" to "androidx.lifecycle.MutableLiveData",
            "Flow" to "kotlinx.coroutines.flow.Flow",
            "MutableStateFlow" to "kotlinx.coroutines.flow.MutableStateFlow",
            "StateFlow" to "kotlinx.coroutines.flow.StateFlow",
            "CoroutineScope" to "kotlinx.coroutines.CoroutineScope",
            "launch" to "kotlinx.coroutines.launch",
            "Dispatchers" to "kotlinx.coroutines.Dispatchers",
            "withContext" to "kotlinx.coroutines.withContext"
        )
        androidClasses.forEach { (cls, fqn) ->
            add(CompletionSuggestion(cls, cls, CompletionSuggestion.Kind.CLASS, fqn))
        }
        // Common Android methods (TextView et al.)
        listOf(
            "setText" to "setText(text: CharSequence)",
            "setOnClickListener" to "setOnClickListener(listener: View.OnClickListener)",
            "setEnabled" to "setEnabled(enabled: Boolean)",
            "setBackgroundColor" to "setBackgroundColor(color: Int)",
            "setVisibility" to "setVisibility(visibility: Int)",
            "findViewById" to "findViewById<T>(id: Int)",
            "setContentView" to "setContentView(layoutResId: Int)",
            "startActivity" to "startActivity(intent: Intent)",
            "getString" to "getString(resId: Int)",
            "getColor" to "getColor(resId: Int)"
        ).forEach { (label, sig) ->
            add(CompletionSuggestion(label, "$label()", CompletionSuggestion.Kind.METHOD, sig))
        }
    }

    private val gradlePool: List<CompletionSuggestion> = listOf(
        CompletionSuggestion("plugins", "plugins", CompletionSuggestion.Kind.SNIPPET, "plugins { }"),
        CompletionSuggestion("android", "android", CompletionSuggestion.Kind.SNIPPET, "android { }"),
        CompletionSuggestion("dependencies", "dependencies", CompletionSuggestion.Kind.SNIPPET, "dependencies { }"),
        CompletionSuggestion("implementation", "implementation", CompletionSuggestion.Kind.SNIPPET),
        CompletionSuggestion("api", "api", CompletionSuggestion.Kind.SNIPPET),
        CompletionSuggestion("testImplementation", "testImplementation", CompletionSuggestion.Kind.SNIPPET),
        CompletionSuggestion("classpath", "classpath", CompletionSuggestion.Kind.SNIPPET),
        CompletionSuggestion("repositories", "repositories", CompletionSuggestion.Kind.SNIPPET),
        CompletionSuggestion("google", "google()", CompletionSuggestion.Kind.METHOD),
        CompletionSuggestion("mavenCentral", "mavenCentral()", CompletionSuggestion.Kind.METHOD),
        CompletionSuggestion("compileSdk", "compileSdk", CompletionSuggestion.Kind.ATTRIBUTE),
        CompletionSuggestion("minSdk", "minSdk", CompletionSuggestion.Kind.ATTRIBUTE),
        CompletionSuggestion("targetSdk", "targetSdk", CompletionSuggestion.Kind.ATTRIBUTE),
        CompletionSuggestion("applicationId", "applicationId", CompletionSuggestion.Kind.ATTRIBUTE),
        CompletionSuggestion("versionCode", "versionCode", CompletionSuggestion.Kind.ATTRIBUTE),
        CompletionSuggestion("versionName", "versionName", CompletionSuggestion.Kind.ATTRIBUTE)
    )

    private val androidXmlPool: List<CompletionSuggestion> = listOf(
        // Tags
        "TextView", "Button", "ImageView", "EditText", "LinearLayout",
        "RelativeLayout", "ConstraintLayout", "FrameLayout", "ScrollView",
        "RecyclerView", "CardView", "Toolbar", "CheckBox", "RadioButton",
        "Switch", "ProgressBar", "Spinner"
    ).map { CompletionSuggestion(it, it, CompletionSuggestion.Kind.TAG) } +
        // Attributes
        listOf(
            "android:id", "android:layout_width", "android:layout_height",
            "android:layout_margin", "android:layout_padding", "android:text",
            "android:textSize", "android:textColor", "android:background",
            "android:onClick", "android:src", "android:visibility",
            "android:orientation", "android:gravity", "android:hint",
            "android:inputType", "android:maxLines", "android:enabled",
            "app:layout_constraintTop_toTopOf", "app:layout_constraintBottom_toBottomOf",
            "app:layout_constraintStart_toStartOf", "app:layout_constraintEnd_toEndOf"
        ).map { CompletionSuggestion(it, it, CompletionSuggestion.Kind.ATTRIBUTE) }

    private val jsonPool: List<CompletionSuggestion> = listOf(
        CompletionSuggestion("true", "true", CompletionSuggestion.Kind.KEYWORD),
        CompletionSuggestion("false", "false", CompletionSuggestion.Kind.KEYWORD),
        CompletionSuggestion("null", "null", CompletionSuggestion.Kind.KEYWORD)
    )
}
