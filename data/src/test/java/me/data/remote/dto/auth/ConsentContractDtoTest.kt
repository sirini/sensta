package me.data.remote.dto.auth

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsentContractDtoTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `웹이 주는 약관 정보에서 시행 문서와 예정된 변경을 읽는다`() {
        val legal = json.decodeFromString<LegalVersionsDto>(
            """
            {"terms":{"current":"2026-12-25","announcement":{"version":"2026-12-28","effective":"2027-01-06",
              "started":false,"change":"minor","notice":{"ko":"안내","en":"notice"}},"reagree":""},
             "privacy":{"current":"2026-12-25","announcement":null},"mailReady":false,"newsletterIntro":""}
            """
        ).toEntity()

        assertEquals("2026-12-25", legal.terms)
        assertEquals("2027-01-06", legal.termsAnnouncement?.effective)
        assertEquals("안내", legal.termsAnnouncement?.notice)
        assertNull(legal.privacyAnnouncement)
        assertFalse(legal.mailReady)
    }

    @Test
    fun `기록이 없는 회원의 동의 상태를 읽는다`() {
        val state = json.decodeFromString<ConsentResponseDto>(
            """{"success":true,"error":"","code":0,"result":{"latest":{},"newMember":true,
               "loginEmail":"a@example.com","contactEmail":"","blocked":"","history":null}}"""
        ).result!!.toEntity()

        assertTrue(state.newMember)
        assertTrue(state.history.isEmpty())
        assertFalse(state.subscribed)
    }

    @Test
    fun `마지막 동의 기록과 거절을 구분한다`() {
        val state = json.decodeFromString<ConsentStateDto>(
            """{"latest":{"terms":{"kind":"terms","version":"2026-12-28","granted":true,"source":"signup","wording":"","created":1798400000000},
               "newsletter":{"kind":"newsletter","version":"","granted":false,"source":"profile","wording":"문구","created":1798400000000}},
               "newMember":true,"loginEmail":"","contactEmail":"","blocked":"relay","history":[]}"""
        ).toEntity()

        assertEquals("2026-12-28", state.agreedTerms)
        assertFalse(state.subscribed)
        assertEquals("relay", state.blocked)
    }
}
