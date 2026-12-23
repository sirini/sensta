package me.data.remote.dto.board

import kotlinx.serialization.Serializable

// 게시글 삭제 요청
@Serializable
data class RemovePostRequestDto(
    val boardUid: Int,
    val postUid: Int
)

// 댓글 수정 요청
@Serializable
data class ModifyCommentRequestDto(
    val boardUid: Int,
    val postUid: Int,
    val modifyTargetUid: Int,
    val content: String
)
