package com.pocketapk.studio.feature.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxHighlighterTest {

    @Test
    fun `kotlin tokenizer recognises keyword`() {
        val src = "val x = 1"
        val tokens = SyntaxHighlighter.tokenize(src, Language.KOTLIN)
        val kw = tokens.firstOrNull { it.kind == TokenKind.KEYWORD }
        assertTrue("Expected to find a keyword token", kw != null)
        assertEquals("val", src.substring(kw!!.start, kw.end))
    }

    @Test
    fun `kotlin tokenizer recognises string literal`() {
        val src = "val s = \"hello\""
        val tokens = SyntaxHighlighter.tokenize(src, Language.KOTLIN)
        val str = tokens.firstOrNull { it.kind == TokenKind.STRING }
        assertTrue("Expected to find a string token", str != null)
        assertEquals("\"hello\"", src.substring(str!!.start, str.end))
    }

    @Test
    fun `xml tokenizer recognises tag`() {
        val src = "<TextView android:text=\"Hi\" />"
        val tokens = SyntaxHighlighter.tokenize(src, Language.XML)
        val tag = tokens.firstOrNull { it.kind == TokenKind.TAG }
        assertTrue("Expected to find a tag token", tag != null)
    }

    @Test
    fun `json tokenizer recognises keys and strings`() {
        val src = """{"key": "value", "n": 42}"""
        val tokens = SyntaxHighlighter.tokenize(src, Language.JSON)
        assertTrue(tokens.any { it.kind == TokenKind.ATTRIBUTE })
        assertTrue(tokens.any { it.kind == TokenKind.NUMBER })
    }

    @Test
    fun `completion provider returns matching kotlin keywords`() {
        val provider = DefaultCompletionProvider()
        val suggestions = provider.suggest("fu", Language.KOTLIN)
        assertTrue(suggestions.any { it.label == "fun" })
    }

    @Test
    fun `completion provider returns android class for TextView prefix`() {
        val provider = DefaultCompletionProvider()
        val suggestions = provider.suggest("TextV", Language.KOTLIN)
        assertTrue(suggestions.any { it.label == "TextView" })
    }
}
