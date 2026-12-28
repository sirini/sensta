package me.sensta.util

import androidx.core.text.HtmlCompat
import androidx.core.text.parseAsHtml
import me.data.env.Env
import me.sensta.article.attribute

/** 댓글 본문에 붙은 이모티콘. html은 댓글을 고칠 때 그대로 되돌려 보낸다. */
data class CommentSticker(val html: String, val url: String, val description: String)

private val stickerTag = Regex("""<img\b[^>]*\bnubo-sticker\b[^>]*>""", RegexOption.IGNORE_CASE)

/** 본문에서 이모티콘을 떼어 낸다. 다른 서버의 그림은 불러오지 않는다. */
fun splitStickers(content: String): Pair<String, List<CommentSticker>> {
    val stickers = stickerTag.findAll(content).mapNotNull { match ->
        val path = attribute(match.value, "src")?.removePrefix(Env.DOMAIN)
            ?.takeIf { it.startsWith("/") && !it.startsWith("//") }
            ?: return@mapNotNull null
        CommentSticker(
            html = match.value,
            url = Env.DOMAIN + path,
            description = attribute(match.value, "alt") ?: "이모티콘"
        )
    }.toList()
    return content.replace(stickerTag, "") to stickers
}

fun String.commentHtmlToText(): String =
    parseAsHtml(HtmlCompat.FROM_HTML_MODE_LEGACY, null, NewlineTagHandler()).toString().trim()

/** 그림을 그리지 않는 곳에 쓰는 댓글 내용. */
fun commentPreview(content: String): String {
    val (body, stickers) = splitStickers(content)
    return body.commentHtmlToText().ifBlank { stickers.firstOrNull()?.description.orEmpty() }
}
