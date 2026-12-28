package me.data.repository

import kotlinx.coroutines.CancellationException
import me.data.remote.api.NuboConsentApi
import me.data.remote.dto.auth.ConsentRequestDto
import me.data.remote.dto.auth.ConsentResponseDto
import me.data.remote.dto.auth.ContactRequestDto
import me.data.remote.dto.auth.ContactVerifyRequestDto
import me.data.remote.dto.auth.toDto
import me.data.remote.dto.auth.toEntity
import me.domain.model.auth.ConsentSource
import me.domain.model.auth.NuboConsentItem
import me.domain.model.auth.NuboConsentState
import me.domain.model.auth.NuboLegalVersions
import me.domain.repository.ContactRequestResult
import me.domain.repository.NuboConsentRepository
import me.domain.repository.NuboResponse
import javax.inject.Inject

class NuboConsentRepositoryImpl @Inject constructor(
    private val api: NuboConsentApi
) : NuboConsentRepository {

    override suspend fun getLegalVersions(): NuboResponse<NuboLegalVersions> = try {
        NuboResponse.Success(api.getLegalVersions().toEntity())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        NuboResponse.Error(message = e.localizedMessage ?: "약관 정보를 불러오지 못했습니다", cause = e)
    }

    override suspend fun getConsent(token: String) = state { api.getConsent("Bearer $token") }

    override suspend fun saveConsent(
        token: String,
        items: List<NuboConsentItem>,
        source: ConsentSource
    ) = state {
        api.saveConsent("Bearer $token", ConsentRequestDto(items.map { it.toDto() }, source.value))
    }

    override suspend fun requestContact(token: String, email: String): ContactRequestResult = try {
        val response = api.requestContact("Bearer $token", ContactRequestDto(email))
        when {
            response.success -> ContactRequestResult.SENT
            response.code == CODE_RATE_LIMITED -> ContactRequestResult.LIMITED
            response.code == CODE_INVALID_PARAMETER -> ContactRequestResult.INVALID
            else -> ContactRequestResult.FAILED
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        ContactRequestResult.FAILED
    }

    override suspend fun verifyContact(token: String, code: String) =
        state { api.verifyContact("Bearer $token", ContactVerifyRequestDto(code)) }

    override suspend fun removeContact(token: String) = state { api.removeContact("Bearer $token") }

    // 동의 관련 요청은 모두 바뀐 뒤의 전체 상태를 돌려준다.
    private suspend fun state(
        request: suspend () -> ConsentResponseDto
    ): NuboResponse<NuboConsentState> = try {
        val response = request()
        val result = response.result
        if (response.success && result != null) {
            NuboResponse.Success(result.toEntity())
        } else {
            NuboResponse.Error(response.error.ifBlank { "동의 정보를 처리하지 못했습니다" })
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        NuboResponse.Error(message = e.localizedMessage ?: "동의 정보를 처리하지 못했습니다", cause = e)
    }

    private companion object {
        const val CODE_RATE_LIMITED = 10
        const val CODE_INVALID_PARAMETER = 3
    }
}
