package com.pocketapk.studio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ============================================================
// Pocket APK Studio — Theme entry point.
// Defaults to the dark IDE palette (per the master prompt), with a
// light variant available via Settings → Appearance.
// ============================================================

private val DarkColors = darkColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = Secondary,
    onSecondary = OnSecondary,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiary = Tertiary,
    onTertiary = OnTertiary,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnTertiaryContainer,
    error = Error,
    onError = OnError,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0A0B0E),
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHighest,
    outline = Outline,
    outlineVariant = OutlineVariant
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2C5BB8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E2FF),
    onPrimaryContainer = Color(0xFF001A41),
    secondary = Color(0xFF855400),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDDB7),
    onSecondaryContainer = Color(0xFF2A1800),
    tertiary = Color(0xFF006B5C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF7CF8E2),
    onTertiaryContainer = Color(0xFF00201B),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFAF8FF),
    onBackground = Color(0xFF1A1C20),
    surface = Color(0xFFFAF8FF),
    onSurface = Color(0xFF1A1C20),
    surfaceVariant = Color(0xFFE0E2EC),
    onSurfaceVariant = Color(0xFF44474E),
    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFC4C6CF)
)

/**
 * Local composition handle for IDE-specific colors that don't map cleanly
 * to Material 3 roles (editor background, syntax colors, etc).
 */
data class IdeColors(
    val editorBackground: Color = EditorBackground,
    val editorGutter: Color = EditorGutter,
    val editorLineNumber: Color = EditorLineNumber,
    val editorLineNumberActive: Color = EditorLineNumberActive,
    val editorSelection: Color = EditorSelection,
    val editorCurrentLine: Color = EditorCurrentLine,
    val editorSearchHighlight: Color = EditorSearchHighlight,
    val syntaxKeyword: Color = SyntaxKeyword,
    val syntaxString: Color = SyntaxString,
    val syntaxNumber: Color = SyntaxNumber,
    val syntaxComment: Color = SyntaxComment,
    val syntaxType: Color = SyntaxType,
    val syntaxFunction: Color = SyntaxFunction,
    val syntaxAnnotation: Color = SyntaxAnnotation,
    val syntaxAttribute: Color = SyntaxAttribute,
    val syntaxTag: Color = SyntaxTag,
    val syntaxOperator: Color = SyntaxOperator,
    val syntaxPlain: Color = SyntaxPlain
)

val LocalIdeColors = staticCompositionLocalOf { IdeColors() }

@Composable
fun PocketApkStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val ideColors = if (darkTheme) IdeColors() else IdeColors(
        editorBackground = Color(0xFFFAF8FF),
        editorGutter = Color(0xFFEFEFF2),
        editorLineNumber = Color(0xFF74777F),
        editorLineNumberActive = Color(0xFF1A1C20),
        editorSelection = Color(0x552C5BB8),
        editorCurrentLine = Color(0xFFEFEFF2),
        editorSearchHighlight = Color(0x66FFB68A),
        syntaxPlain = Color(0xFF1A1C20)
    )
    CompositionLocalProvider(LocalIdeColors provides ideColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
