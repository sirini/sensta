package me.domain.usecase.board

import me.domain.model.board.NuboReactionState
import me.domain.model.board.NuboSetReactionParam
import me.domain.repository.NuboBoardRepository
import me.domain.repository.NuboResponse
import javax.inject.Inject

// 게시글 리액션 남기기, 바꾸기, 취소하기
class SetPostReactionUseCase @Inject constructor(
    private val repository: NuboBoardRepository
) {
    suspend operator fun invoke(param: NuboSetReactionParam): NuboResponse<NuboReactionState> =
        repository.setPostReaction(param)
}

// 댓글 리액션 남기기, 바꾸기, 취소하기
class SetCommentReactionUseCase @Inject constructor(
    private val repository: NuboBoardRepository
) {
    suspend operator fun invoke(param: NuboSetReactionParam): NuboResponse<NuboReactionState> =
        repository.setCommentReaction(param)
}
