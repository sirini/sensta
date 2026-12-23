package me.sensta.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.domain.model.board.NuboBoard
import me.domain.model.board.NuboComment
import me.domain.model.board.NuboPost
import me.domain.model.board.NuboReaction
import me.domain.model.board.NuboReactionState
import me.domain.model.board.NuboSetReactionParam
import me.domain.repository.NuboResponse
import me.domain.usecase.auth.GetUserInfoUseCase
import me.domain.usecase.board.SetCommentReactionUseCase
import me.domain.usecase.board.SetPostReactionUseCase
import me.sensta.diagnostics.AppDiagnostics
import me.sensta.sync.BoardStateSync
import me.sensta.viewmodel.uievent.ReactionUiEvent
import javax.inject.Inject

/** 사진, 소식, 댓글의 리액션을 한곳에서 보내고 BoardStateSync로 모든 화면에 반영한다. */
@HiltViewModel
class ReactionViewModel @Inject constructor(
    private val getUserInfoUseCase: GetUserInfoUseCase,
    private val setPostReactionUseCase: SetPostReactionUseCase,
    private val setCommentReactionUseCase: SetCommentReactionUseCase,
    private val boardStateSync: BoardStateSync
) : ViewModel() {
    private val _uiEvent = MutableSharedFlow<ReactionUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private val pendingPosts = mutableSetOf<Int>()
    private val pendingComments = mutableSetOf<Int>()

    /** 이미 고른 리액션을 다시 고르면 취소한다. */
    fun toggle(board: NuboBoard, post: NuboPost, reaction: NuboReaction) = send(
        board = board,
        targetUid = post.uid,
        current = post.reactions,
        next = reaction.takeIf { it != post.reactions.mine },
        pending = pendingPosts,
        publish = boardStateSync::changePostReaction,
        request = setPostReactionUseCase::invoke
    )

    fun toggle(board: NuboBoard, comment: NuboComment, reaction: NuboReaction) = send(
        board = board,
        targetUid = comment.uid,
        current = comment.reactions,
        next = reaction.takeIf { it != comment.reactions.mine },
        pending = pendingComments,
        publish = boardStateSync::changeCommentReaction,
        request = setCommentReactionUseCase::invoke
    )

    private fun send(
        board: NuboBoard,
        targetUid: Int,
        current: NuboReactionState,
        next: NuboReaction?,
        pending: MutableSet<Int>,
        publish: (Int, NuboReactionState, Boolean) -> Unit,
        request: suspend (NuboSetReactionParam) -> NuboResponse<NuboReactionState>
    ) {
        if (!pending.add(targetUid)) return
        viewModelScope.launch {
            try {
                val token = getUserInfoUseCase().first().token
                if (token.isEmpty()) {
                    _uiEvent.emit(ReactionUiEvent.LoginRequired)
                    return@launch
                }

                publish(targetUid, current.transitionTo(next), false)
                when (val response = request(NuboSetReactionParam(board, targetUid, next, token))) {
                    is NuboResponse.Success -> publish(targetUid, response.data, true)
                    is NuboResponse.Error -> {
                        AppDiagnostics.report("리액션", response)
                        publish(targetUid, current, true)
                        _uiEvent.emit(ReactionUiEvent.Failed(response.message))
                    }
                    NuboResponse.Loading -> Unit
                }
            } finally {
                pending.remove(targetUid)
            }
        }
    }
}
