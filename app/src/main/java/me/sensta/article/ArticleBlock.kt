package me.sensta.article

// 소식 본문을 이루는 문단 단위 블록. html에는 링크와 강조 같은 인라인 태그만 남는다.
sealed interface ArticleBlock {
    data class Heading(val html: String) : ArticleBlock
    data class Paragraph(val html: String) : ArticleBlock
    data class Quote(val html: String) : ArticleBlock
    data class ListItem(val html: String, val number: Int?) : ArticleBlock
    data class Image(val src: String, val description: String) : ArticleBlock
    data object Divider : ArticleBlock
}

private val blockTag = Regex(
    """<(/?)(p|div|h[1-6]|ul|ol|li|hr|blockquote|pre|figure|figcaption|table|tr|td|th|img)\b([^>]*)>""",
    RegexOption.IGNORE_CASE
)
private val anyTag = Regex("<[^>]+>")
private val edgeBreak = Regex("""^(?:\s|&nbsp;|<br\s*/?>)+|(?:\s|&nbsp;|<br\s*/?>)+$""", RegexOption.IGNORE_CASE)

/** GOAPI가 정화해 내려준 본문 HTML을 화면에 그릴 블록으로 나눈다. 빈 문단은 버린다. */
fun parseArticle(html: String): List<ArticleBlock> {
    val blocks = mutableListOf<ArticleBlock>()
    val lists = ArrayDeque<Int?>()
    val inline = StringBuilder()
    var kind = "p"
    var quoteDepth = 0

    fun flush() {
        val content = inline.toString().replace(edgeBreak, "")
        inline.clear()
        if (content.toPlainText().isEmpty()) return
        blocks += when {
            kind.startsWith("h") -> ArticleBlock.Heading(content)
            kind == "li" -> {
                val number = lists.lastOrNull()?.let { it + 1 }
                if (number != null) lists[lists.lastIndex] = number
                ArticleBlock.ListItem(content, number)
            }
            quoteDepth > 0 -> ArticleBlock.Quote(content)
            else -> ArticleBlock.Paragraph(content)
        }
        // 한 항목 안에 문단이 여러 개여도 번호는 한 번만 붙인다.
        if (kind == "li") kind = "p"
    }

    var position = 0
    blockTag.findAll(html).forEach { match ->
        inline.append(html, position, match.range.first)
        position = match.range.last + 1
        val closing = match.groupValues[1].isNotEmpty()
        val tag = match.groupValues[2].lowercase()
        val attributes = match.groupValues[3]

        // <li><p>처럼 감싼 문단은 항목의 내용이므로 아직 끊지 않는다.
        if (!closing && kind == "li" && (tag == "p" || tag == "div") && inline.isBlank()) {
            return@forEach
        }
        flush()
        when (tag) {
            "hr" -> blocks += ArticleBlock.Divider
            "img" -> attribute(attributes, "src")?.let { src ->
                blocks += ArticleBlock.Image(src, attribute(attributes, "alt").orEmpty())
            }
            "ul" -> if (closing) lists.removeLastOrNull() else lists.addLast(null)
            "ol" -> if (closing) lists.removeLastOrNull() else lists.addLast(0)
            "blockquote" -> quoteDepth = (quoteDepth + if (closing) -1 else 1).coerceAtLeast(0)
        }
        kind = if (!closing && (tag == "li" || tag.matches(Regex("h[1-6]")))) tag else "p"
    }
    inline.append(html, position, html.length)
    flush()
    return blocks
}

internal fun attribute(attributes: String, name: String): String? =
    Regex("""\b$name\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        .find(attributes)?.groupValues?.get(1)?.decodeEntities()

/** 태그와 엔티티를 걷어 낸 한 줄 텍스트. 제목과 발췌문에 쓴다. */
fun String.toPlainText(): String = replace(anyTag, " ")
    .decodeEntities()
    .replace(Regex("""[\s\u00A0]+"""), " ")
    .trim()

private val numericEntity = Regex("""&#(x[0-9a-fA-F]+|\d+);""")

fun String.decodeEntities(): String = replace(numericEntity) { match ->
    val value = match.groupValues[1]
    val code = if (value.startsWith("x")) value.drop(1).toIntOrNull(16) else value.toIntOrNull()
    code?.takeIf(Character::isValidCodePoint)?.let { String(Character.toChars(it)) } ?: match.value
}
    .replace("&nbsp;", " ")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&apos;", "'")
    .replace("&amp;", "&")

/** 웹 소식 스킨과 같은 기준으로 계산한 읽는 시간(분). */
fun readingMinutes(html: String): Int =
    ((html.toPlainText().length + READING_CHARS_PER_MINUTE - 1) / READING_CHARS_PER_MINUTE)
        .coerceAtLeast(1)

private const val READING_CHARS_PER_MINUTE = 450
