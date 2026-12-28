package me.data.remote.api

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import me.data.remote.dto.auth.ConsentItemDto
import me.data.remote.dto.auth.ConsentRequestDto
import me.data.remote.dto.auth.SignupConsentDto
import me.data.remote.dto.auth.SignupRequestDto
import me.data.remote.dto.auth.VerifyCodeRequestDto
import me.data.remote.dto.board.RemovePostRequestDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory

class NuboApiDeclarationTest {
    private val json = "application/json".toMediaType()
    private var sent: Request? = null

    // 서버에 연결하지 않고 요청만 잡아 둔다.
    private val client = OkHttpClient.Builder().addInterceptor { chain ->
        sent = chain.request()
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("""{"success":true,"error":"","code":0,"result":null}""".toResponseBody(json))
            .build()
    }.build()

    // Retrofit은 잘못된 선언을 호출할 때에야 거부하므로 모든 API를 미리 검사한다.
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://example.com/goapi/")
        .client(client)
        .validateEagerly(true)
        .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory(json))
        .build()

    @Test
    fun `every api method is a valid retrofit declaration`() {
        listOf(
            NuboAuthApi::class.java,
            NuboBoardApi::class.java,
            NuboConsentApi::class.java,
            NuboNotificationApi::class.java,
            NuboUserApi::class.java
        ).forEach { retrofit.create(it) }
    }

    @Test
    fun `removing a post sends its ids in the delete body`() = runBlocking {
        val response = retrofit.create(NuboBoardApi::class.java)
            .removePost("Bearer token", RemovePostRequestDto(boardUid = 2, postUid = 101))

        assertTrue(response.success)
        val request = checkNotNull(sent)
        assertEquals("DELETE", request.method)
        assertEquals("/goapi/board/remove/post", request.url.encodedPath)
        assertEquals("""{"boardUid":2,"postUid":101}""", sentBody())
    }

    // 폼으로 보내면 서버가 오류 없이 문서 날짜를 버리므로 형식과 이름을 고정한다.
    @Test
    fun `signing up sends the consent as json`() = runBlocking {
        val api = retrofit.create(NuboAuthApi::class.java)
        val consent = SignupConsentDto("2026-12-28", "2026-12-28", age14 = true)

        runCatching { api.signUp(SignupRequestDto("a@example.com", "pw", "이름", consent = consent)) }
        assertEquals("application/json", checkNotNull(sent?.body?.contentType()).run { "$type/$subtype" })
        assertEquals("/goapi/auth/signup", checkNotNull(sent).url.encodedPath)
        // 묻지 않은 소식 받기는 거절로 남지 않도록 이름째 빠져야 한다.
        assertEquals(
            """{"id":"a@example.com","password":"pw","name":"이름","consent":""" +
                """{"termsVersion":"2026-12-28","privacyVersion":"2026-12-28","age14":true}}""",
            sentBody()
        )

        api.verifyCode(
            VerifyCodeRequestDto(12, "123456", "a@example.com", "pw", "이름", consent.copy(newsletter = false))
        )
        assertEquals("application/json", checkNotNull(sent?.body?.contentType()).run { "$type/$subtype" })
        assertEquals(
            """{"target":12,"code":"123456","id":"a@example.com","password":"pw","name":"이름","consent":""" +
                """{"termsVersion":"2026-12-28","privacyVersion":"2026-12-28","age14":true,"newsletter":false}}""",
            sentBody()
        )
    }

    @Test
    fun `consent items keep a refusal and drop an empty version`() = runBlocking {
        retrofit.create(NuboConsentApi::class.java).saveConsent(
            "Bearer token",
            ConsentRequestDto(
                listOf(ConsentItemDto("terms", true, "2026-12-28"), ConsentItemDto("newsletter", false)),
                source = "welcome"
            )
        )

        assertEquals("/goapi/auth/user/consent", checkNotNull(sent).url.encodedPath)
        assertEquals(
            """{"items":[{"kind":"terms","granted":true,"version":"2026-12-28"},""" +
                """{"kind":"newsletter","granted":false}],"source":"welcome"}""",
            sentBody()
        )
    }

    @Test
    fun `policy versions come from the web server instead of goapi`() = runBlocking {
        runCatching { retrofit.create(NuboConsentApi::class.java).getLegalVersions() }

        assertEquals("https://example.com/api/legal/versions", checkNotNull(sent).url.toString())
    }

    private fun sentBody(): String =
        Buffer().also { checkNotNull(sent?.body).writeTo(it) }.readUtf8()
}
