package me.sensta.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class RelativeTimeTest {
    private val now = LocalDateTime.of(2026, 12, 23, 12, 0)

    @Test
    fun `경과 시간에 따라 표현을 바꾼다`() {
        assertEquals("방금 전", now.plusMinutes(1).toRelativeTime(now))
        assertEquals("5분 전", now.minusMinutes(5).toRelativeTime(now))
        assertEquals("23시간 전", now.minusHours(23).toRelativeTime(now))
        assertEquals("6일 전", now.minusDays(6).toRelativeTime(now))
        assertEquals("26년 12월 16일", now.minusDays(7).toRelativeTime(now))
    }
}
