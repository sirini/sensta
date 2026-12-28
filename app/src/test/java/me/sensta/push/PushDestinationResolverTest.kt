package me.sensta.push

import org.junit.Assert.assertEquals
import org.junit.Test

class PushDestinationResolverTest {
    @Test
    fun `대화 알림은 보낸 사용자와의 대화로 이동한다`() {
        val destination = PushDestinationResolver.resolve(
            PushEvent(notificationType = 4, postUid = 0, fromUserUid = 17)
        )

        assertEquals(PushDestination.Chat, destination)
    }

    @Test
    fun `사진 활동 알림은 해당 게시글로 이동한다`() {
        val destination = PushDestinationResolver.resolve(
            PushEvent(notificationType = 2, postUid = 7522, fromUserUid = 17)
        )

        assertEquals(PushDestination.Post, destination)
    }

    @Test
    fun `소식 게시판의 알림은 기사로 바로 이동한다`() {
        val news = PushEvent.from(
            mapOf("type" to "2", "postUid" to "7600", "fromUserUid" to "17", "boardId" to "news")
        )

        assertEquals(PushDestination.News, PushDestinationResolver.resolve(news))
        assertEquals(PushDestination.Post, PushDestinationResolver.resolve(news.copy(boardId = "photo")))
        assertEquals(PushDestination.Post, PushDestinationResolver.resolve(news.copy(boardId = "")))
    }

    @Test
    fun `이동 정보가 부족한 알림은 알림 목록으로 이동한다`() {
        val destination = PushDestinationResolver.resolve(
            PushEvent(notificationType = null, postUid = 0, fromUserUid = 0)
        )

        assertEquals(PushDestination.Notification, destination)
    }
}
