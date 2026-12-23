package me.sensta.util

import android.content.Context
import android.content.Intent
import me.data.env.Env
import me.domain.model.board.NuboBoard

fun postUrl(postUid: Int, board: NuboBoard = NuboBoard.PHOTO): String =
    "${Env.DOMAIN}/board/${board.id}/$postUid"

fun postShareText(postUid: Int, title: String, board: NuboBoard = NuboBoard.PHOTO): String =
    "${title.trim()}\n${postUrl(postUid, board)}"

fun sharePost(
    context: Context,
    postUid: Int,
    title: String,
    board: NuboBoard = NuboBoard.PHOTO
) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title.trim())
        putExtra(Intent.EXTRA_TEXT, postShareText(postUid, title, board))
    }
    context.startActivity(Intent.createChooser(sendIntent, if (board == NuboBoard.NEWS) "SENSTA 소식 공유" else "SENSTA 사진 공유"))
}
