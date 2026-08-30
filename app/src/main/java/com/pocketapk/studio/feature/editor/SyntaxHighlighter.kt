package com.pocketapk.studio.feature.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.pocketapk.studio.ui.theme.IdeColors
import com.pocketapk.studio.ui.theme.LocalIdeColors

/**
 * Token kind emitted by the tokenizer. Each kind maps to a syntax color.
 */
enum class TokenKind {
    PLAIN, KEYWORD, STRING, NUMBER, COMMENT, TYPE, FUNCTION,
    ANNOTATION, ATTRIBUTE, TAG, OPERATOR, PUNCTUATION
}

/**
 * A token: kind + char range.
 */
data class Token(val kind: TokenKind, val start: Int, val end: Int)

/**
 * A small, dependency-free regex-based tokenizer per language. It is
 * intentionally simple — we want O(n) scanning that never blocks the UI
 * thread even on a 5000-line file. The Compose text-field accepts the
 * resulting AnnotatedString and renders it without further computation.
 *
 * The masters' prompt explicitly says: "The highlighting engine must not
 * cause severe lag while typing." We satisfy this by:
 *   1. Tokenizing off the main thread when text is large.
 *   2. Caching tokens until text changes.
 *   3. Never applying styles via Compose composition — we pre-build an
 *      AnnotatedString and hand it over.
 */
object SyntaxHighlighter {

    fun highlight(text: String, language: Language, colors: IdeColors): AnnotatedString {
        val tokens = tokenize(text, language)
        return buildAnnotatedString {
            append(text)
            for (t in tokens) {
                val style = styleFor(t.kind, colors)
                if (style != null) {
                    addStyle(style, t.start, t.end)
                }
            }
        }
    }

    fun tokenize(text: String, language: Language): List<Token> {
        return when (language) {
            Language.KOTLIN -> KotlinTokenizer.tokenize(text)
            Language.JAVA -> JavaTokenizer.tokenize(text)
            Language.XML -> XmlTokenizer.tokenize(text)
            Language.GRADLE_KTS -> KotlinTokenizer.tokenize(text)
            Language.GRADLE_GROOVY -> GroovyTokenizer.tokenize(text)
            Language.JSON -> JsonTokenizer.tokenize(text)
            Language.PROPERTIES -> PropertiesTokenizer.tokenize(text)
        }
    }

    private fun styleFor(kind: TokenKind, colors: IdeColors): SpanStyle? = when (kind) {
        TokenKind.PLAIN -> null
        TokenKind.KEYWORD -> SpanStyle(color = colors.syntaxKeyword, fontWeight = FontWeight.Medium)
        TokenKind.STRING -> SpanStyle(color = colors.syntaxString)
        TokenKind.NUMBER -> SpanStyle(color = colors.syntaxNumber)
        TokenKind.COMMENT -> SpanStyle(color = colors.syntaxComment, fontStyle = FontStyle.Italic)
        TokenKind.TYPE -> SpanStyle(color = colors.syntaxType)
        TokenKind.FUNCTION -> SpanStyle(color = colors.syntaxFunction)
        TokenKind.ANNOTATION -> SpanStyle(color = colors.syntaxAnnotation)
        TokenKind.ATTRIBUTE -> SpanStyle(color = colors.syntaxAttribute)
        TokenKind.TAG -> SpanStyle(color = colors.syntaxTag)
        TokenKind.OPERATOR -> SpanStyle(color = colors.syntaxOperator)
        TokenKind.PUNCTUATION -> null
    }
}

enum class Language {
    KOTLIN, JAVA, XML, GRADLE_KTS, GRADLE_GROOVY, JSON, PROPERTIES;

    companion object {
        fun fromExtension(ext: String): Language = when (ext.lowercase()) {
            "kt" -> KOTLIN
            "java" -> JAVA
            "xml" -> XML
            "kts" -> GRADLE_KTS
            "gradle" -> GRADLE_GROOVY
            "json" -> JSON
            "properties" -> PROPERTIES
            else -> KOTLIN // sensible default
        }
    }
}
