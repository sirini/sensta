package me.domain.model.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuboConsentTest {
    private val upcoming = LegalAnnouncement("2026-12-28", "2027-01-06", started = false, notice = "안내")
    private val legal = NuboLegalVersions(
        terms = "2026-12-25",
        termsReagree = "",
        termsAnnouncement = upcoming,
        privacy = "2026-12-25",
        privacyAnnouncement = upcoming,
        mailReady = false,
        newsletterIntro = ""
    )

    private fun state(newMember: Boolean, vararg versions: Pair<String, String>) = NuboConsentState(
        latest = versions.associate { (kind, version) ->
            kind to NuboConsentRecord(kind, version, true, "signup", "", 0)
        },
        newMember = newMember,
        loginEmail = "",
        contactEmail = "",
        blocked = "",
        history = emptyList()
    )

    @Test
    fun `기록이 없는 새 회원에게만 환영 창을 띄운다`() {
        assertTrue(state(newMember = true).needsWelcome())
        assertFalse(state(newMember = false).needsWelcome())
        assertFalse(state(newMember = true, ConsentKind.TERMS to "2026-12-25").needsWelcome())
    }

    @Test
    fun `중요한 변경만 다시 동의를 받는다`() {
        val agreed = state(newMember = true, ConsentKind.TERMS to "2026-12-28")
        val existing = state(newMember = false)
        assertFalse(agreed.needsTermsAgreement(legal))
        assertFalse(existing.needsTermsAgreement(legal))

        val major = legal.copy(terms = "2027-05-01", termsReagree = "2027-05-01")
        assertTrue(agreed.needsTermsAgreement(major))
        assertTrue(existing.needsTermsAgreement(major))
        assertFalse(state(true, ConsentKind.TERMS to "2027-05-01").needsTermsAgreement(major))
    }

    @Test
    fun `약관 정보를 읽지 못하면 이 기기의 동의로 업로드를 판단한다`() {
        val fresh = state(newMember = true)
        assertFalse(needsConsentToUpload(null, fresh, acceptedOnDevice = true))
        assertFalse(needsConsentToUpload(legal, null, acceptedOnDevice = true))
        assertTrue(needsConsentToUpload(null, null, acceptedOnDevice = false))
    }

    @Test
    fun `서버 기록이 있으면 기기와 관계없이 그 기록을 따른다`() {
        assertTrue(needsConsentToUpload(legal, state(newMember = true), acceptedOnDevice = true))
        assertFalse(
            needsConsentToUpload(legal, state(true, ConsentKind.TERMS to "2026-12-25"), acceptedOnDevice = false)
        )
        assertFalse(needsConsentToUpload(legal, state(newMember = false), acceptedOnDevice = true))
        assertTrue(needsConsentToUpload(legal, state(newMember = false), acceptedOnDevice = false))
    }

    @Test
    fun `이미 확인한 변경은 다시 알리지 않는다`() {
        assertEquals(2, legal.noticeFor(SeenPolicies())?.documents?.size)
        assertEquals(1, legal.noticeFor(SeenPolicies(terms = "2026-12-28"))?.documents?.size)
        assertNull(legal.noticeFor(SeenPolicies("2026-12-28", "2026-12-28")))

        val seen = state(false, ConsentKind.TERMS to "2026-12-25", ConsentKind.TERMS_SEEN to "2026-12-28")
        assertEquals(SeenPolicies(terms = "2026-12-28"), seen.seenPolicies())
    }
}
