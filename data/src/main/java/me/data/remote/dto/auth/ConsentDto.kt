package me.data.remote.dto.auth

import kotlinx.serialization.Serializable
import me.domain.model.auth.LegalAnnouncement
import me.domain.model.auth.NuboConsentItem
import me.domain.model.auth.NuboConsentRecord
import me.domain.model.auth.NuboConsentState
import me.domain.model.auth.NuboLegalVersions
import me.domain.model.auth.NuboSignupConsent

// 가입 요청은 반드시 JSON으로 보낸다. 폼으로 보내면 서버가 오류 없이 문서 날짜를 버린다.
@Serializable
data class SignupRequestDto(
    val id: String,
    val password: String,
    val name: String,
    val invite: String = "",
    val consent: SignupConsentDto? = null
)

@Serializable
data class VerifyCodeRequestDto(
    val target: Int,
    val code: String,
    val id: String,
    val password: String,
    val name: String,
    val consent: SignupConsentDto? = null
)

// newsletter는 기본값 null일 때 본문에서 빠진다. 묻지 않은 것을 거절로 남기지 않기 위해서다.
@Serializable
data class SignupConsentDto(
    val termsVersion: String,
    val privacyVersion: String,
    val age14: Boolean,
    val newsletter: Boolean? = null
)

fun NuboSignupConsent.toDto() = SignupConsentDto(termsVersion, privacyVersion, age14, newsletter)

@Serializable
data class ConsentRequestDto(val items: List<ConsentItemDto>, val source: String)

@Serializable
data class ConsentItemDto(val kind: String, val granted: Boolean, val version: String? = null)

fun NuboConsentItem.toDto() = ConsentItemDto(kind, granted, version)

@Serializable
data class ContactRequestDto(val email: String)

@Serializable
data class ContactVerifyRequestDto(val code: String)

@Serializable
data class ConsentResponseDto(
    val success: Boolean,
    val error: String,
    val code: Int,
    val result: ConsentStateDto? = null
)

// Go는 빈 목록을 null로 보낼 수 있다.
@Serializable
data class ConsentStateDto(
    val latest: Map<String, ConsentRecordDto>? = null,
    val newMember: Boolean = false,
    val loginEmail: String = "",
    val contactEmail: String = "",
    val blocked: String = "",
    val history: List<ConsentRecordDto>? = null
)

@Serializable
data class ConsentRecordDto(
    val kind: String,
    val version: String = "",
    val granted: Boolean,
    val source: String = "",
    val wording: String = "",
    val created: Long = 0
)

fun ConsentRecordDto.toEntity() =
    NuboConsentRecord(kind, version, granted, source, wording, created)

fun ConsentStateDto.toEntity() = NuboConsentState(
    latest = latest.orEmpty().mapValues { it.value.toEntity() },
    newMember = newMember,
    loginEmail = loginEmail,
    contactEmail = contactEmail,
    blocked = blocked,
    history = history.orEmpty().map { it.toEntity() }
)

@Serializable
data class LegalVersionsDto(
    val terms: LegalDocumentDto,
    val privacy: LegalDocumentDto,
    val mailReady: Boolean = false,
    val newsletterIntro: String = ""
)

@Serializable
data class LegalDocumentDto(
    val current: String,
    val reagree: String = "",
    val announcement: LegalAnnouncementDto? = null
)

@Serializable
data class LegalAnnouncementDto(
    val version: String,
    val effective: String,
    val started: Boolean,
    val notice: LegalNoticeDto = LegalNoticeDto()
)

@Serializable
data class LegalNoticeDto(val ko: String = "")

private fun LegalAnnouncementDto.toEntity() =
    LegalAnnouncement(version, effective, started, notice.ko)

fun LegalVersionsDto.toEntity() = NuboLegalVersions(
    terms = terms.current,
    termsReagree = terms.reagree,
    termsAnnouncement = terms.announcement?.toEntity(),
    privacy = privacy.current,
    privacyAnnouncement = privacy.announcement?.toEntity(),
    mailReady = mailReady,
    newsletterIntro = newsletterIntro
)
