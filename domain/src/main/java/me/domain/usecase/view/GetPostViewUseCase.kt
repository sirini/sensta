package me.domain.usecase.view

import kotlinx.coroutines.flow.flow
import me.domain.model.board.NuboBoard
import me.domain.repository.NuboBoardRepository
import javax.inject.Inject

// 게시글 내용 및 연관 정보들 가져오기
class GetPostViewUseCase @Inject constructor(
    private val repository: NuboBoardRepository
) {
    operator fun invoke(
        postUid: Int,
        token: String,
        needUpdateHit: Boolean = false,
        board: NuboBoard = NuboBoard.PHOTO
    ) = flow {
        emit(repository.getPost(postUid, token, needUpdateHit, board))
    }
}
