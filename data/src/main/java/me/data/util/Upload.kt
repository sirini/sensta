package me.data.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.Locale

internal fun uploadImageSuffix(displayName: String?, mimeType: String?): String {
    val extension = displayName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)
    if (extension in setOf("jpg", "jpeg", "png", "webp")) return ".$extension"
    return when (mimeType?.substringBefore(';')?.lowercase(Locale.ROOT)) {
        "image/png" -> ".png"
        "image/webp" -> ".webp"
        else -> ".jpg"
    }
}

object Upload {
    data class PreparedFile(
        val part: MultipartBody.Part,
        val temporaryFile: File
    ) {
        fun cleanUp() {
            temporaryFile.delete()
        }
    }

    // 콘텐츠 URI를 앱 전용 임시 파일로 안전하게 복사해 업로드 파트로 변환한다.
    fun prepareImage(context: Context, uri: Uri, name: String): PreparedFile? {
        val resolver = context.contentResolver
        val displayName = getDisplayName(context, uri)
        val mimeType = runCatching { resolver.getType(uri) }.getOrNull()
        val suffix = uploadImageSuffix(displayName, mimeType)
        val temporaryFile = File.createTempFile("sensta-upload-", suffix, context.cacheDir)

        return try {
            val inputStream = resolver.openInputStream(uri)
            if (inputStream == null) {
                temporaryFile.delete()
                return null
            }
            inputStream.use { input ->
                temporaryFile.outputStream().use { output -> input.copyTo(output) }
            }

            val mediaType = mimeType
                ?.toMediaTypeOrNull()
                ?: when (suffix) {
                    ".png" -> "image/png".toMediaTypeOrNull()
                    ".webp" -> "image/webp".toMediaTypeOrNull()
                    else -> "image/jpeg".toMediaTypeOrNull()
                }
            val requestBody = temporaryFile.asRequestBody(mediaType)
            val uploadName = displayName?.let { fileName ->
                if (fileName.substringAfterLast('.', "").isEmpty()) "$fileName$suffix" else fileName
            } ?: temporaryFile.name
            PreparedFile(
                part = MultipartBody.Part.createFormData(name, uploadName, requestBody),
                temporaryFile = temporaryFile
            )
        } catch (_: Exception) {
            temporaryFile.delete()
            null
        }
    }

    private fun getDisplayName(context: Context, uri: Uri): String? =
        if (uri.scheme == "file") {
            uri.path?.let(::File)?.name
        } else {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
            }
        }
}
