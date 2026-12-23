package me.sensta.article

import org.junit.Assert.assertEquals
import org.junit.Test

class ArticleBlockTest {
    @Test
    fun `운영 소식 본문을 블록으로 나누고 빈 문단을 버린다`() {
        val html = "<p><strong>요약 &amp; 안내</strong></p><p><br></p><h2>핵심 내용</h2>" +
            "<ul><li>첫째</li><li>둘째</li></ul><hr><p>끝 <a href=\"https://a.b/?x=1\">원문</a></p>"

        assertEquals(
            listOf(
                ArticleBlock.Paragraph("<strong>요약 &amp; 안내</strong>"),
                ArticleBlock.Heading("핵심 내용"),
                ArticleBlock.ListItem("첫째", null),
                ArticleBlock.ListItem("둘째", null),
                ArticleBlock.Divider,
                ArticleBlock.Paragraph("끝 <a href=\"https://a.b/?x=1\">원문</a>")
            ),
            parseArticle(html)
        )
    }

    @Test
    fun `번호 목록과 문단으로 감싼 항목, 인용과 이미지를 읽는다`() {
        val html = "<ol><li><p>하나</p></li><li><p>둘</p></li></ol>" +
            "<blockquote><p>인용</p></blockquote><p><img src=\"/upload/a.webp\" alt=\"사진\"></p>태그 없는 글"

        assertEquals(
            listOf(
                ArticleBlock.ListItem("하나", 1),
                ArticleBlock.ListItem("둘", 2),
                ArticleBlock.Quote("인용"),
                ArticleBlock.Image("/upload/a.webp", "사진"),
                ArticleBlock.Paragraph("태그 없는 글")
            ),
            parseArticle(html)
        )
    }

    @Test
    fun `제목 엔티티는 한 번만 푼다`() {
        assertEquals("A & B 'C'", "A &amp; B &#x27;C&#39;".decodeEntities())
        assertEquals("&lt;b&gt;", "&amp;lt;b&amp;gt;".decodeEntities())
    }

    @Test
    fun `읽는 시간은 450자마다 1분이고 최소 1분이다`() {
        assertEquals(1, readingMinutes("<p></p>"))
        assertEquals(1, readingMinutes("<p>${"가".repeat(450)}</p>"))
        assertEquals(2, readingMinutes("<p>${"가".repeat(451)}</p>"))
    }
}
