package me.sensta.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationTextTest {
    @Test
    fun `메시지 문구는 대화 알림에만 쓴다`() {
        assertEquals("사진가님이 나에게 메시지를 보냈습니다", notificationText("사진가", 4))
        (0..30).filter { it != 4 }.forEach {
            assertFalse("type $it", notificationText("사진가", it).contains("메시지를 보냈습니다"))
        }
    }

    @Test
    fun `본인이 보낸 것으로 오는 알림에는 이름을 붙이지 않는다`() {
        listOf(11, 12, 14, 15, 16, 17).forEach {
            assertFalse("type $it", notificationText("사진가", it).startsWith("사진가님이"))
        }
        listOf(0, 1, 2, 3, 5, 6, 7, 8, 9, 10, 13).forEach {
            assertTrue("type $it", notificationText("사진가", it).startsWith("사진가님이"))
        }
    }

    @Test
    fun `모르는 알림은 새 알림으로만 알린다`() {
        assertEquals("새 알림이 있습니다", notificationText("사진가", 18))
    }
}
