package me.sensta.editor

import java.util.Locale

internal fun shouldTranscodeForUpload(mimeType: String?, fileName: String?): Boolean {
    val type = mimeType?.substringBefore(';')?.lowercase(Locale.ROOT)
    if (type != null) {
        return type !in setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
    }

    val extension = fileName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)
    return extension !in setOf("jpg", "jpeg", "png", "webp")
}
