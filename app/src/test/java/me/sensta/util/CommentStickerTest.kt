package me.sensta.util

import me.sensta.viewmodel.editedCommentHtml
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentStickerTest {
    private val tag = """<img class="nubo-sticker" src="/upload/sticker/1.webp" alt="[이모티콘]"/>"""

    @Test
    fun `본문 뒤의 이모티콘을 떼어 그림 주소와 설명을 읽는다`() {
        val (body, stickers) = splitStickers("좋은 사진이에요<p>$tag</p>")

        assertEquals("좋은 사진이에요<p></p>", body)
        assertEquals("https://sensta.me/upload/sticker/1.webp", stickers.single().url)
        assertEquals("[이모티콘]", stickers.single().description)
    }

    @Test
    fun `다른 서버의 그림은 불러오지 않는다`() {
        listOf("https://evil.example/a.png", "//evil.example/a.png", "https://sensta.me.evil.example/a.png").forEach {
            val (body, stickers) = splitStickers("""<img class="nubo-sticker" src="$it">""")
            assertEquals("", body)
            assertTrue(it, stickers.isEmpty())
        }
    }

    @Test
    fun `댓글을 고쳐도 이모티콘은 남는다`() {
        val (_, stickers) = splitStickers("<p>$tag</p>")

        assertEquals("a &lt; b<p>$tag</p>", editedCommentHtml("a < b", stickers))
        assertEquals("글자만", editedCommentHtml("글자만", emptyList()))
    }
}
