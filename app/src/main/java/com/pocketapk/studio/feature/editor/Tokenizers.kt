package com.pocketapk.studio.feature.editor

/**
 * Kotlin tokenizer.
 *
 * Uses a single combined regex with named branches so we make ONE linear
 * pass over the text — much cheaper than running N separate searches.
 * Each branch is tried at each position; the first match wins.
 */
internal object KotlinTokenizer {

    private val TOKEN_PATTERN = Regex(
        """
        (?<LINE_COMMENT>//[^\n]*) |
        (?<BLOCK_COMMENT>/\*[\s\S]*?\*/) |
        (?<STRING>"(?:\\.|[^"\\])*") |
        (?<RAW_STRING>"""(?:[\s\S]*?)""") |
        (?<CHAR>'(?:\\.|[^'\\])') |
        (?<ANNOTATION>@\w[\w.]*) |
        (?<NUMBER>\b\d[\d_]*\.?\d*([eE][+-]?\d+)?[fFlLdD]?\b) |
        (?<KEYWORD>\b(?:package|import|class|interface|object|enum|fun|val|var|vararg|const|lateinit|override|open|final|sealed|abstract|private|public|protected|internal|companion|init|constructor|this|super|return|if|else|when|for|while|do|break|continue|in|is|as|throw|try|catch|finally|null|true|false|operator|infix|suspend|inline|reified|data|tailrec|external|annotation|crossinline|noinline|vararg|typealias|where|by|get|set|field|it)\b) |
        (?<TYPE>\b(?:Int|Long|Float|Double|Short|Byte|Boolean|Char|String|Unit|Nothing|Any|List|Set|Map|Array|Sequence|Pair|Triple|Result|Throwable|Exception|Error)\b(?:<[^<>]*>)?) |
        (?<FUNCTION>\b[a-z_]\w*(?=\s*\()) |
        (?<IDENTIFIER>\b[A-Za-z_]\w*\b) |
        (?<OPERATOR>[+\-*/%=<>!&|^~?:]+) |
        (?<PUNCTUATION>[(){}\[\];,.@]) |
        (?<NEWLINE>\n) |
        (?<WHITESPACE>[ \t]+)
        """.trimIndent().replace("\n", "")
    )

    private val GROUPS = listOf(
        "LINE_COMMENT" to TokenKind.COMMENT,
        "BLOCK_COMMENT" to TokenKind.COMMENT,
        "STRING" to TokenKind.STRING,
        "RAW_STRING" to TokenKind.STRING,
        "CHAR" to TokenKind.STRING,
        "ANNOTATION" to TokenKind.ANNOTATION,
        "NUMBER" to TokenKind.NUMBER,
        "KEYWORD" to TokenKind.KEYWORD,
        "TYPE" to TokenKind.TYPE,
        "FUNCTION" to TokenKind.FUNCTION,
        "IDENTIFIER" to TokenKind.PLAIN,
        "OPERATOR" to TokenKind.OPERATOR,
        "PUNCTUATION" to TokenKind.PUNCTUATION,
        "NEWLINE" to TokenKind.PLAIN,
        "WHITESPACE" to TokenKind.PLAIN
    )

    fun tokenize(text: String): List<Token> {
        val out = ArrayList<Token>(text.length / 4)
        var pos = 0
        while (pos < text.length) {
            val m = TOKEN_PATTERN.find(text, pos) ?: break
            // Skip whitespace between tokens.
            if (m.range.first != pos) {
                // Direct advancement to next match.
                pos = m.range.first
            }
            val namedGroups = m.groups as MatchNamedGroupCollection
            var kind: TokenKind = TokenKind.PLAIN
            for ((name, k) in GROUPS) {
                if (namedGroups[name] != null) { kind = k; break }
            }
            out.add(Token(kind, m.range.first, m.range.last + 1))
            pos = m.range.last + 1
        }
        return out
    }
}

internal object JavaTokenizer {

    private val TOKEN_PATTERN = Regex(
        """
        (?<LINE_COMMENT>//[^\n]*) |
        (?<BLOCK_COMMENT>/\*[\s\S]*?\*/) |
        (?<STRING>"(?:\\.|[^"\\])*") |
        (?<CHAR>'(?:\\.|[^'\\])') |
        (?<ANNOTATION>@\w[\w.]*) |
        (?<NUMBER>\b\d[\d_]*\.?\d*([eE][+-]?\d+)?[fFlLdD]?\b) |
        (?<KEYWORD>\b(?:package|import|class|interface|enum|extends|implements|public|private|protected|static|final|abstract|synchronized|volatile|transient|native|strictfp|void|this|super|new|return|if|else|switch|case|default|for|while|do|break|continue|instanceof|try|catch|finally|throw|throws|null|true|false|assert|const|goto)\b) |
        (?<TYPE>\b(?:int|long|float|double|short|byte|boolean|char|String|Object|Integer|Long|Float|Double|Short|Byte|Boolean|Character|List|Set|Map|Array|ArrayList|HashMap|Exception|Throwable|Error)\b(?:<[^<>]*>)?) |
        (?<FUNCTION>\b[a-z_]\w*(?=\s*\()) |
        (?<IDENTIFIER>\b[A-Za-z_]\w*\b) |
        (?<OPERATOR>[+\-*/%=<>!&|^~?:]+) |
        (?<PUNCTUATION>[(){}\[\];,.@])
        """.trimIndent().replace("\n", "")
    )

    private val GROUPS = listOf(
        "LINE_COMMENT" to TokenKind.COMMENT,
        "BLOCK_COMMENT" to TokenKind.COMMENT,
        "STRING" to TokenKind.STRING,
        "CHAR" to TokenKind.STRING,
        "ANNOTATION" to TokenKind.ANNOTATION,
        "NUMBER" to TokenKind.NUMBER,
        "KEYWORD" to TokenKind.KEYWORD,
        "TYPE" to TokenKind.TYPE,
        "FUNCTION" to TokenKind.FUNCTION,
        "IDENTIFIER" to TokenKind.PLAIN,
        "OPERATOR" to TokenKind.OPERATOR,
        "PUNCTUATION" to TokenKind.PUNCTUATION
    )

    fun tokenize(text: String): List<Token> {
        val out = ArrayList<Token>(text.length / 4)
        var pos = 0
        while (pos < text.length) {
            val m = TOKEN_PATTERN.find(text, pos) ?: break
            var kind: TokenKind = TokenKind.PLAIN
            for ((name, k) in GROUPS) {
                if ((m.groups as MatchNamedGroupCollection)[name] != null) { kind = k; break }
            }
            out.add(Token(kind, m.range.first, m.range.last + 1))
            pos = m.range.last + 1
        }
        return out
    }
}

internal object XmlTokenizer {

    private val TOKEN_PATTERN = Regex(
        """
        (?<COMMENT><!--[\s\S]*?-->) |
        (?<CDATA><!\[CDATA\[[\s\S]*?\]\]>) |
        (?<TAG_START></?[A-Za-z_][\w.:-]*) |
        (?<TAG_END>[/?]?>) |
        (?<ATTR_NAME>[A-Za-z_][\w.:-]*(?=\s*=)) |
        (?<STRING>"[^"]*"|'[^']*') |
        (?<EQUALS>=) |
        (?<TEXT>[^<>&]+) |
        (?<ENTITY>&\w+;)
        """.trimIndent().replace("\n", "")
    )

    private val GROUPS = listOf(
        "COMMENT" to TokenKind.COMMENT,
        "CDATA" to TokenKind.STRING,
        "TAG_START" to TokenKind.TAG,
        "TAG_END" to TokenKind.TAG,
        "ATTR_NAME" to TokenKind.ATTRIBUTE,
        "STRING" to TokenKind.STRING,
        "EQUALS" to TokenKind.OPERATOR,
        "TEXT" to TokenKind.PLAIN,
        "ENTITY" to TokenKind.STRING
    )

    fun tokenize(text: String): List<Token> {
        val out = ArrayList<Token>(text.length / 4)
        var pos = 0
        while (pos < text.length) {
            val m = TOKEN_PATTERN.find(text, pos) ?: break
            var kind: TokenKind = TokenKind.PLAIN
            for ((name, k) in GROUPS) {
                if ((m.groups as MatchNamedGroupCollection)[name] != null) { kind = k; break }
            }
            out.add(Token(kind, m.range.first, m.range.last + 1))
            pos = m.range.last + 1
        }
        return out
    }
}

internal object GroovyTokenizer {
    // Gradle Groovy DSL — close enough to Kotlin tokenizer for V1 purposes.
    private val TOKEN_PATTERN = Regex(
        """
        (?<LINE_COMMENT>//[^\n]*) |
        (?<BLOCK_COMMENT>/\*[\s\S]*?\*/) |
        (?<STRING>"(?:\\.|[^"\\])*"|'(?:[^'\\])*') |
        (?<NUMBER>\b\d[\d_]*\.?\d*[fFlLdD]?\b) |
        (?<KEYWORD>\b(?:plugins|android|dependencies|implementation|api|testImplementation|classpath|repositories|google|mavenCentral|gradlePluginPortal|id|version|apply|task|def|if|else|return|true|false|null|this)\b) |
        (?<FUNCTION>\b[a-z_]\w*(?=\s*\()) |
        (?<IDENTIFIER>\b[A-Za-z_]\w*\b) |
        (?<OPERATOR>[+\-*/%=<>!&|^~?:]+) |
        (?<PUNCTUATION>[(){}\[\];,.@])
        """.trimIndent().replace("\n", "")
    )

    private val GROUPS = listOf(
        "LINE_COMMENT" to TokenKind.COMMENT,
        "BLOCK_COMMENT" to TokenKind.COMMENT,
        "STRING" to TokenKind.STRING,
        "NUMBER" to TokenKind.NUMBER,
        "KEYWORD" to TokenKind.KEYWORD,
        "FUNCTION" to TokenKind.FUNCTION,
        "IDENTIFIER" to TokenKind.PLAIN,
        "OPERATOR" to TokenKind.OPERATOR,
        "PUNCTUATION" to TokenKind.PUNCTUATION
    )

    fun tokenize(text: String): List<Token> {
        val out = ArrayList<Token>(text.length / 4)
        var pos = 0
        while (pos < text.length) {
            val m = TOKEN_PATTERN.find(text, pos) ?: break
            var kind: TokenKind = TokenKind.PLAIN
            for ((name, k) in GROUPS) {
                if ((m.groups as MatchNamedGroupCollection)[name] != null) { kind = k; break }
            }
            out.add(Token(kind, m.range.first, m.range.last + 1))
            pos = m.range.last + 1
        }
        return out
    }
}

internal object JsonTokenizer {

    private val TOKEN_PATTERN = Regex(
        """
        (?<STRING>"(?:\\.|[^"\\])*") |
        (?<KEY>"(?:\\.|[^"\\])*"(?=\s*:)) |
        (?<NUMBER>-?\b\d[\d_]*\.?\d*([eE][+-]?\d+)?\b) |
        (?<KEYWORD>\btrue\b|\bfalse\b|\bnull\b) |
        (?<PUNCTUATION>[{}\[\]:,])
        """.trimIndent().replace("\n", "")
    )

    private val GROUPS = listOf(
        "KEY" to TokenKind.ATTRIBUTE,
        "STRING" to TokenKind.STRING,
        "NUMBER" to TokenKind.NUMBER,
        "KEYWORD" to TokenKind.KEYWORD,
        "PUNCTUATION" to TokenKind.PUNCTUATION
    )

    fun tokenize(text: String): List<Token> {
        val out = ArrayList<Token>(text.length / 4)
        var pos = 0
        while (pos < text.length) {
            val m = TOKEN_PATTERN.find(text, pos) ?: break
            var kind: TokenKind = TokenKind.PLAIN
            for ((name, k) in GROUPS) {
                if ((m.groups as MatchNamedGroupCollection)[name] != null) { kind = k; break }
            }
            out.add(Token(kind, m.range.first, m.range.last + 1))
            pos = m.range.last + 1
        }
        return out
    }
}

internal object PropertiesTokenizer {

    private val TOKEN_PATTERN = Regex(
        """
        (?<COMMENT>#[^\n]*) |
        (?<KEY>^[A-Za-z_][\w.\-]*(?=\s*=)) |
        (?<EQUALS>=) |
        (?<VALUE>[^\n]+)
        """.trimIndent().replace("\n", ""),
        setOf(RegexOption.MULTILINE)
    )

    private val GROUPS = listOf(
        "COMMENT" to TokenKind.COMMENT,
        "KEY" to TokenKind.ATTRIBUTE,
        "EQUALS" to TokenKind.OPERATOR,
        "VALUE" to TokenKind.STRING
    )

    fun tokenize(text: String): List<Token> {
        val out = ArrayList<Token>(text.length / 4)
        var pos = 0
        while (pos < text.length) {
            val m = TOKEN_PATTERN.find(text, pos) ?: break
            var kind: TokenKind = TokenKind.PLAIN
            for ((name, k) in GROUPS) {
                if ((m.groups as MatchNamedGroupCollection)[name] != null) { kind = k; break }
            }
            out.add(Token(kind, m.range.first, m.range.last + 1))
            pos = m.range.last + 1
        }
        return out
    }
}

private fun <T> List<T>.firstNotNullOrNull(transform: (T) -> T?): T? {
    for (item in this) {
        val r = transform(item)
        if (r != null) return r
    }
    return null
}
