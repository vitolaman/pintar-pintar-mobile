package com.getmobilestack.kmp.pintar.text

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

/*
 * Text written by users (descriptions and instructions of classes, bootcamps, chapters, assignments and digital
 * products, and merchant bios) is either plain text or the small HTML subset of the web's editor. It is never
 * rendered as HTML: tags are read into styled text, and anything outside the subset the web allows (b, strong, i,
 * em, u, p, div, span, br, ul, ol, li and http/https/mailto links) is dropped, keeping only its text. Script and
 * style contents are dropped entirely.
 */

private val RICH_TAG = Regex("""<\s*/?\s*(b|strong|i|em|u|ul|ol|li|p|div|span|br|a)\b""", RegexOption.IGNORE_CASE)
private val TAG = Regex("""<(/?)\s*([a-zA-Z][a-zA-Z0-9]*)([^>]*)>""")
private val HREF = Regex("""href\s*=\s*("([^"]*)"|'([^']*)'|([^\s>]+))""", RegexOption.IGNORE_CASE)
private val SAFE_LINK = Regex("""^(https?:|mailto:)""", RegexOption.IGNORE_CASE)
private val BULLET_LINE = Regex("""^\s*[-•]\s+(.+)$""")
private val DROPPED_WITH_CONTENT = setOf("script", "style", "iframe", "object", "noscript", "template", "svg", "math")

/** Styled text for user-written [value]; links get [linkColor] and open through the platform URI handler. */
fun userText(value: String, linkColor: Color): AnnotatedString =
    if (RICH_TAG.containsMatchIn(value)) htmlText(value, linkColor) else plainText(value)

private fun plainText(value: String): AnnotatedString {
    val lines = value.replace("\r\n", "\n").replace('\r', '\n').trim('\n').lines()
    return AnnotatedString(lines.joinToString("\n") { line -> BULLET_LINE.matchEntire(line)?.let { "• ${it.groupValues[1]}" } ?: line.trimEnd() })
}

private class ListState(val ordered: Boolean, var count: Int = 0)

private fun htmlText(html: String, linkColor: Color): AnnotatedString {
    val out = AnnotatedString.Builder()
    val open = ArrayDeque<Pair<String, Int>>()
    val lists = ArrayDeque<ListState>()
    var dropping: String? = null
    var cursor = 0

    fun endsWithBreak() = out.length == 0 || out.toAnnotatedString().text.endsWith("\n")
    fun lineBreak() { if (!endsWithBreak()) out.append('\n') }
    fun paragraphBreak() {
        val text = out.toAnnotatedString().text
        if (text.isEmpty() || text.endsWith("\n\n")) return
        out.append(if (text.endsWith("\n")) "\n" else "\n\n")
    }
    fun appendText(raw: String) {
        if (dropping != null) return
        // The web shows these descriptions with `white-space: pre-wrap`, so typed line breaks stay.
        val text = decodeEntities(raw).replace("\r\n", "\n").replace(Regex("""[ \t\r\f]+"""), " ")
        out.append(if (endsWithBreak()) text.trimStart(' ') else text)
    }
    fun pop(name: String) {
        val index = open.indexOfLast { it.first == name }
        if (index < 0) return
        repeat(open.size - index) { open.removeLast(); out.pop() }
    }

    for (match in TAG.findAll(html)) {
        appendText(html.substring(cursor, match.range.first))
        cursor = match.range.last + 1
        val closing = match.groupValues[1] == "/"
        val name = match.groupValues[2].lowercase()
        if (dropping != null) {
            if (closing && name == dropping) dropping = null
            continue
        }
        if (name in DROPPED_WITH_CONTENT) {
            if (!closing && !match.groupValues[3].trimEnd().endsWith("/")) dropping = name
            continue
        }
        when (name) {
            "br" -> out.append('\n')
            "p", "div" -> paragraphBreak()
            "ul", "ol" -> if (closing) { lists.removeLastOrNull(); paragraphBreak() } else { paragraphBreak(); lists.addLast(ListState(ordered = name == "ol")) }
            "li" -> if (!closing) {
                lineBreak()
                val list = lists.lastOrNull()
                val marker = if (list?.ordered == true) "${++list.count}. " else "• "
                out.append("  ".repeat((lists.size - 1).coerceAtLeast(0)) + marker)
            }
            "b", "strong", "i", "em", "u" -> if (closing) pop(name) else {
                val style = when (name) {
                    "b", "strong" -> SpanStyle(fontWeight = FontWeight.Bold)
                    "i", "em" -> SpanStyle(fontStyle = FontStyle.Italic)
                    else -> SpanStyle(textDecoration = TextDecoration.Underline)
                }
                open.addLast(name to out.pushStyle(style))
            }
            "a" -> if (closing) pop("a") else {
                val href = HREF.find(match.groupValues[3])?.let { m -> decodeEntities(m.groupValues.drop(2).first { it.isNotEmpty() }.trim()) }
                if (href != null && SAFE_LINK.containsMatchIn(href)) {
                    val link = LinkAnnotation.Url(href, TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)))
                    open.addLast("a" to out.pushLink(link))
                }
            }
        }
    }
    appendText(html.substring(cursor))
    while (open.isNotEmpty()) { open.removeLast(); out.pop() }
    val built = out.toAnnotatedString()
    val end = built.text.trimEnd().length
    val start = built.text.length - built.text.trimStart().length
    return if (start < end) built.subSequence(start, end) else AnnotatedString("")
}

private val ENTITY = Regex("""&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);""")
private val NAMED = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ")

internal fun decodeEntities(value: String): String = ENTITY.replace(value) { m ->
    val key = m.groupValues[1]
    when {
        key.startsWith("#x") || key.startsWith("#X") -> key.drop(2).toIntOrNull(16)?.let(::codePointText)
        key.startsWith("#") -> key.drop(1).toIntOrNull()?.let(::codePointText)
        else -> NAMED[key.lowercase()]
    } ?: m.value
}

private fun codePointText(code: Int): String? = when {
    code in 0x20..0xD7FF || code in 0xE000..0xFFFF -> code.toChar().toString()
    code in 0x10000..0x10FFFF -> {
        val offset = code - 0x10000
        charArrayOf((0xD800 + (offset shr 10)).toChar(), (0xDC00 + (offset and 0x3FF)).toChar()).concatToString()
    }
    else -> null
}

/** Renders user-written text (plain or the web editor's HTML subset) safely. */
@Composable
fun UserText(value: String, style: TextStyle, color: Color, linkColor: Color, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    val text = remember(value, linkColor) { userText(value, linkColor) }
    Text(text, modifier, style = style, color = color, maxLines = maxLines)
}
