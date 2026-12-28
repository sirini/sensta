package me.data.remote.api

import me.data.remote.dto.auth.ConsentRequestDto
import me.data.remote.dto.auth.ConsentResponseDto
import me.data.remote.dto.auth.ContactRequestDto
import me.data.remote.dto.auth.ContactVerifyRequestDto
import me.data.remote.dto.auth.LegalVersionsDto
import me.data.remote.dto.common.ResponseNothingDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface NuboConsentApi {
    // GOAPI가 아니라 웹이 주는 정보이므로 앞의 빗금으로 /goapi/를 벗어난다.
    @GET("/api/legal/versions")
    suspend fun getLegalVersions(): LegalVersionsDto

    @GET("auth/user/consent")
    suspend fun getConsent(
        @Header("Authorization") authorization: String
    ): ConsentResponseDto

    @POST("auth/user/consent")
    suspend fun saveConsent(
        @Header("Authorization") authorization: String,
        @Body request: ConsentRequestDto
    ): ConsentResponseDto

    @POST("auth/user/contact")
    suspend fun requestContact(
        @Header("Authorization") authorization: String,
        @Body request: ContactRequestDto
    ): ResponseNothingDto

    @POST("auth/user/contact/verify")
    suspend fun verifyContact(
        @Header("Authorization") authorization: String,
        @Body request: ContactVerifyRequestDto
    ): ConsentResponseDto

    @DELETE("auth/user/contact")
    suspend fun removeContact(
        @Header("Authorization") authorization: String
    ): ConsentResponseDto
}
