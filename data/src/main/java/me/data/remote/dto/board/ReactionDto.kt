package me.data.remote.dto.board

import kotlinx.serialization.Serializable
import me.domain.model.board.NuboReaction
import me.domain.model.board.NuboReactionState

// 게시글 리액션 변경 요청. 취소는 null을 그대로 보내야 하므로 reaction에 기본값을 두지 않는다.
@Serializable
data class BoardReactionRequestDto(
    val boardUid: Int,
    val postUid: Int,
    val reaction: String?
)

// 댓글 리액션 변경 요청
@Serializable
data class CommentReactionRequestDto(
    val boardUid: Int,
    val commentUid: Int,
    val reaction: String?
)

@Serializable
data class ReactionStateDto(
    val reactions: Map<String, Int>,
    val myReaction: String? = null
)

@Serializable
data class ReactionResponseDto(
    val success: Boolean,
    val error: String,
    val code: Int,
    val result: ReactionStateDto? = null
)

fun ReactionStateDto.toEntity() = reactionState(reactions, myReaction, like = 0, liked = false)

/** 앱이 모르는 새 종류는 무시하고, reactions가 없는 구버전 응답은 좋아요만 옮긴다. */
internal fun reactionState(
    reactions: Map<String, Int>?,
    myReaction: String?,
    like: Int,
    liked: Boolean
): NuboReactionState {
    if (reactions == null) {
        return NuboReactionState(
            counts = if (like > 0) mapOf(NuboReaction.LIKE to like) else emptyMap(),
            mine = NuboReaction.LIKE.takeIf { liked }
        )
    }
    val counts = NuboReaction.entries
        .associateWith { reactions[it.key] ?: 0 }
        .filterValues { it > 0 }
    return NuboReactionState(counts = counts, mine = NuboReaction.fromKey(myReaction))
}
