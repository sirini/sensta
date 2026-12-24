package me.data.remote.api

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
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
        val body = Buffer().also { checkNotNull(request.body).writeTo(it) }.readUtf8()
        assertEquals("""{"boardUid":2,"postUid":101}""", body)
    }
}
