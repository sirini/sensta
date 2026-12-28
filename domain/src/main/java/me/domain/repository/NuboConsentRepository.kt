package me.domain.repository

import me.domain.model.auth.ConsentSource
import me.domain.model.auth.NuboConsentItem
import me.domain.model.auth.NuboConsentState
import me.domain.model.auth.NuboLegalVersions

// 약관 동의, 소식 받기, 연락받을 메일
interface NuboConsentRepository {
    suspend fun getLegalVersions(): NuboResponse<NuboLegalVersions>
    suspend fun getConsent(token: String): NuboResponse<NuboConsentState>
    suspend fun saveConsent(
        token: String,
        items: List<NuboConsentItem>,
        source: ConsentSource
    ): NuboResponse<NuboConsentState>

    suspend fun requestContact(token: String, email: String): ContactRequestResult
    suspend fun verifyContact(token: String, code: String): NuboResponse<NuboConsentState>
    suspend fun removeContact(token: String): NuboResponse<NuboConsentState>
}

enum class ContactRequestResult { SENT, LIMITED, INVALID, FAILED }
