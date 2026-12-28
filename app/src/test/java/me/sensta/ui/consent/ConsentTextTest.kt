package me.sensta.ui.consent

import me.domain.model.auth.LegalAnnouncement
import me.domain.model.auth.NuboConsentRecord
import me.domain.model.auth.PolicyNotice
import me.sensta.ui.navigation.Screen
import me.sensta.ui.navigation.shouldShowPolicyNotice
import me.sensta.ui.screen.profile.blockedMessage
import me.sensta.ui.screen.profile.detail
import me.sensta.ui.screen.profile.title
import me.sensta.viewmodel.newsletterMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ConsentTextTest {
    private val document = LegalAnnouncement("2026-12-28", "2027-01-06", started = false, notice = "안내")

    @Test
    fun `변경 안내는 시행 전과 후를 구분한다`() {
        val upcoming = PolicyNotice(document, document)
        assertEquals("약관과 개인정보처리방침이 조금 바뀌어요", upcoming.title())
        assertEquals("1월 6일부터 적용해요.", upcoming.schedule())

        val started = PolicyNotice(null, document.copy(started = true))
        assertEquals("개인정보처리방침: 바뀐 내용이 있어요", started.title())
        assertEquals("1월 6일부터 적용하고 있어요.", started.schedule())
    }

    @Test
    fun `변경 안내는 사진 화면에 띄우지 않는다`() {
        listOf(Screen.Home, Screen.View, Screen.Upload, Screen.Login).forEach {
            assertFalse(it.route, shouldShowPolicyNotice(it.route))
        }
        assertTrue(shouldShowPolicyNotice(Screen.Explorer.route))
    }

    @Test
    fun `소식 받기를 바꾸면 날짜를 알려 준다`() {
        val today = LocalDate.of(2026, 12, 28)
        assertEquals("12월 28일, 소식 받기를 시작했어요", newsletterMessage(true, today))
        assertEquals("12월 28일, 소식을 보내지 않기로 했어요", newsletterMessage(false, today))
    }

    @Test
    fun `메일이 막힌 까닭은 모르는 값도 안내한다`() {
        assertNull(blockedMessage(""))
        assertTrue(blockedMessage("relay")!!.startsWith("애플"))
        assertTrue(blockedMessage("OnAccountSuppressionList")!!.contains("되돌아와서"))
    }

    @Test
    fun `동의 기록에 시각과 화면과 문서 날짜를 적는다`() {
        val record = NuboConsentRecord("terms", "2026-12-28", true, "welcome", "", 1_798_416_000_000)
        assertEquals("이용약관 동의", record.title())
        assertEquals("2026.12.28 09:00 · 첫 로그인 · 2026-12-28 문서", record.detail())
        assertEquals("소식 받지 않음", record.copy(kind = "newsletter", granted = false).title())
    }
}
