package me.domain.model.auth

/** 동의 기록의 종류. TERMS_SEEN과 PRIVACY는 동의가 아니라 안내를 확인했다는 뜻이다. */
object ConsentKind {
    const val TERMS = "terms"
    const val TERMS_SEEN = "terms_seen"
    const val PRIVACY = "privacy"
    const val AGE14 = "age14"
    const val NEWSLETTER = "newsletter"
}

/** 동의를 고른 화면. 서버가 아는 값만 보낸다. */
enum class ConsentSource(val value: String) {
    WELCOME("welcome"),
    WRITE("write"),
    NOTICE("notice"),
    PROFILE("profile")
}

data class NuboConsentItem(
    val kind: String,
    val granted: Boolean,
    val version: String? = null
)

data class NuboConsentRecord(
    val kind: String,
    val version: String,
    val granted: Boolean,
    val source: String,
    val wording: String,
    val created: Long
)

data class NuboConsentState(
    val latest: Map<String, NuboConsentRecord>,
    val newMember: Boolean,
    val loginEmail: String,
    val contactEmail: String,
    val blocked: String,
    val history: List<NuboConsentRecord>
) {
    val subscribed: Boolean get() = latest[ConsentKind.NEWSLETTER]?.granted == true
    val agreedTerms: String
        get() = latest[ConsentKind.TERMS]?.takeIf { it.granted }?.version.orEmpty()
}

/** 가입 요청에 함께 싣는 동의. newsletter는 묻지 않았으면 null이고, false는 거절로 남는다. */
data class NuboSignupConsent(
    val termsVersion: String,
    val privacyVersion: String,
    val age14: Boolean,
    val newsletter: Boolean?
)

data class LegalAnnouncement(
    val version: String,
    val effective: String,
    val started: Boolean,
    val notice: String
)

/** 웹이 알려 주는 시행 중인 문서와 예정된 변경. */
data class NuboLegalVersions(
    val terms: String,
    val termsReagree: String,
    val termsAnnouncement: LegalAnnouncement?,
    val privacy: String,
    val privacyAnnouncement: LegalAnnouncement?,
    val mailReady: Boolean,
    val newsletterIntro: String
)

/** 이미 확인한 문서의 날짜. 비회원은 기기에, 회원은 서버에 남는다. */
data class SeenPolicies(val terms: String = "", val privacy: String = "")

data class PolicyNotice(
    val terms: LegalAnnouncement?,
    val privacy: LegalAnnouncement?
) {
    val documents: List<LegalAnnouncement> get() = listOfNotNull(terms, privacy)
    val effective: String get() = documents.minOf { it.effective }
    val started: Boolean get() = documents.minBy { it.effective }.started
}

fun NuboConsentState.seenPolicies() = SeenPolicies(
    terms = maxOf(agreedTerms, latest[ConsentKind.TERMS_SEEN]?.version.orEmpty()),
    privacy = latest[ConsentKind.PRIVACY]?.version.orEmpty()
)

/** 소셜 로그인으로 막 가입해 아직 약관에 답하지 않은 회원인지. 기존 회원에게는 묻지 않는다. */
fun NuboConsentState.needsWelcome(): Boolean = newMember && agreedTerms.isEmpty()

/** 약관에 새로 동의해야 하는지. 기존 회원은 중요한 변경이 시행됐을 때만 그렇다. */
fun NuboConsentState.needsTermsAgreement(legal: NuboLegalVersions): Boolean =
    needsWelcome() || agreedTerms < legal.termsReagree

/**
 * 사진을 올리기 전에 약관을 물어야 하는지.
 * 서버 기록이 있으면 그것을 따르고, 기록이 없는 기존 회원과 서버 상태를 읽지 못한 회원은 이 기기의 동의로 판단한다.
 */
fun needsConsentToUpload(
    legal: NuboLegalVersions?,
    state: NuboConsentState?,
    acceptedOnDevice: Boolean
): Boolean = when {
    legal == null || state == null -> !acceptedOnDevice
    state.needsTermsAgreement(legal) -> true
    state.agreedTerms.isNotEmpty() -> false
    else -> !acceptedOnDevice
}

fun NuboLegalVersions.noticeFor(seen: SeenPolicies): PolicyNotice? {
    val notice = PolicyNotice(
        terms = termsAnnouncement?.takeIf { it.version > seen.terms },
        privacy = privacyAnnouncement?.takeIf { it.version > seen.privacy }
    )
    return notice.takeIf { it.documents.isNotEmpty() }
}
