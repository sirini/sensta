package me.sensta.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.domain.model.board.NuboBoard
import me.domain.model.board.NuboComment
import me.domain.model.board.NuboModifyCommentParam
import me.domain.model.board.NuboReactionState
import me.domain.model.common.NuboWriter
import me.domain.repository.NuboResponse
import me.domain.repository.handle
import me.domain.usecase.auth.GetUserInfoUseCase
import me.domain.usecase.board.RemoveCommentUseCase
import me.domain.usecase.board.ModifyCommentUseCase
import me.domain.usecase.board.WriteCommentUseCase
import me.domain.usecase.view.GetCommentListUseCase
import me.sensta.viewmodel.uievent.CommentUiEvent
import me.sensta.sync.BoardMutation
import me.sensta.sync.BoardStateSync
import me.sensta.sync.applyCommentMutation
import me.sensta.diagnostics.AppDiagnostics
import java.time.LocalDateTime
import me.sensta.util.CommentSticker
import javax.inject.Inject

@HiltViewModel
class CommentViewModel @Inject constructor(
    private val getUserInfoUseCase: GetUserInfoUseCase,
    private val getCommentListUseCase: GetCommentListUseCase,
    private val removeCommentUseCase: RemoveCommentUseCase,
    private val modifyCommentUseCase: ModifyCommentUseCase,
    private val writeCommentUseCase: WriteCommentUseCase,
    private val boardStateSync: BoardStateSync
) : ViewModel() {
    private val _comments =
        mutableStateOf<NuboResponse<List<NuboComment>>>(NuboResponse.Loading)
    val comments: State<NuboResponse<List<NuboComment>>> get() = _comments

    private val _uiEvent = MutableSharedFlow<CommentUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()
    private var loadedPostUid: Int? = null

    // 지금 보고 있는 댓글 목록이 속한 게시판. 수정과 삭제도 이 게시판으로 보낸다.
    var board: NuboBoard = NuboBoard.PHOTO
        private set
    private var commentLoadJob: Job? = null

    init {
        viewModelScope.launch {
            boardStateSync.mutations.collect(::applyMutation)
        }
    }

    // 댓글 목록 가져오기
    private fun loadComments(postUid: Int, board: NuboBoard, settlePending: Boolean = false) {
        commentLoadJob?.cancel()
        this.board = board
        loadedPostUid = postUid
        if (!settlePending) _comments.value = NuboResponse.Loading
        val requestRevision = boardStateSync.revision
        commentLoadJob = viewModelScope.launch {
            val token = getUserInfoUseCase().first().token
            getCommentListUseCase(postUid, token, board).collect { response ->
                when (response) {
                    is NuboResponse.Loading -> {
                        if (!settlePending) _comments.value = response
                    }
                    is NuboResponse.Error -> {
                        AppDiagnostics.report("댓글 목록", response)
                        if (!settlePending) _comments.value = response
                    }
                    is NuboResponse.Success -> {
                        if (settlePending) {
                            boardStateSync.reconcileComments(postUid, response.data)
                        }
                        _comments.value = NuboResponse.Success(
                            boardStateSync.applyToComments(postUid, response.data, requestRevision)
                        )
                    }
                }
            }
        }
    }

    // 댓글 목록 업데이트
    fun refresh(postUid: Int, board: NuboBoard = NuboBoard.PHOTO) {
        loadComments(postUid, board)
    }

    // 내가 작성한 댓글 삭제하기
    fun remove(removeTargetUid: Int, postUid: Int) {
        val board = board
        viewModelScope.launch {
            val token = getUserInfoUseCase().first().token
            if (token.isEmpty()) {
                _uiEvent.emit(CommentUiEvent.FailedToRemoveComment("로그인이 필요합니다"))
                return@launch
            }

            removeCommentUseCase(
                boardUid = board.uid,
                removeTargetUid = removeTargetUid,
                token = token
            ).collect { result ->
                result.handle(
                    onError = { error ->
                        _uiEvent.emit(CommentUiEvent.FailedToRemoveComment(error.message))
                    }
                ) { resp ->
                    if (resp.success) {
                        val comments = (_comments.value as? NuboResponse.Success)?.data.orEmpty()
                        val hasReplies = comments.any {
                            it.uid != removeTargetUid && it.replyUid == removeTargetUid
                        }
                        boardStateSync.removeComment(removeTargetUid, postUid, hasReplies)
                        _uiEvent.emit(CommentUiEvent.CommentRemoved)
                        loadComments(postUid, board, settlePending = true)
                    } else {
                        _uiEvent.emit(CommentUiEvent.FailedToRemoveComment(resp.error))
                    }
                }
            }
        }
    }

    // 댓글 작성하기
    fun write(
        postUid: Int,
        content: String,
        replyTargetUid: Int? = null,
        board: NuboBoard = NuboBoard.PHOTO
    ) {
        viewModelScope.launch {
            val trimmedContent = content.trim()
            if (trimmedContent.length < 10) {
                _uiEvent.emit(CommentUiEvent.FailedToWriteComment("댓글은 10자 이상 입력해 주세요"))
                return@launch
            }
            if (replyTargetUid != null && replyTargetUid < 1) {
                _uiEvent.emit(CommentUiEvent.FailedToWriteComment("답글 대상을 확인할 수 없습니다"))
                return@launch
            }
            val user = getUserInfoUseCase().first()
            val token = user.token
            if (token.isEmpty()) {
                _uiEvent.emit(CommentUiEvent.FailedToWriteComment("로그인이 필요합니다"))
                return@launch
            }

            writeCommentUseCase(
                boardUid = board.uid,
                postUid = postUid,
                content = trimmedContent,
                token = token,
                replyTargetUid = replyTargetUid
            ).collect { result ->
                result.handle(
                    onError = { error ->
                        _uiEvent.emit(CommentUiEvent.FailedToWriteComment(error.message))
                    }
                ) { resp ->
                    if (resp.success) {
                        boardStateSync.addComment(
                            NuboComment(
                                uid = resp.result,
                                replyUid = replyTargetUid ?: resp.result,
                                postUid = postUid,
                                writer = NuboWriter(
                                    uid = user.uid,
                                    name = user.name,
                                    profile = user.profile,
                                    signature = user.signature
                                ),
                                reactions = NuboReactionState(),
                                submitted = LocalDateTime.now(),
                                status = 0,
                                content = trimmedContent
                            )
                        )
                        _uiEvent.emit(CommentUiEvent.WroteComment)
                        loadComments(postUid, board, settlePending = true)
                    } else {
                        _uiEvent.emit(CommentUiEvent.FailedToWriteComment(resp.error))
                    }
                }
            }
        }
    }

    // 이모티콘은 글자만 고쳐도 남아 있어야 하므로 원래 태그를 본문 뒤에 다시 붙인다.
    fun modify(
        commentUid: Int,
        postUid: Int,
        content: String,
        stickers: List<CommentSticker> = emptyList()
    ) {
        val board = board
        viewModelScope.launch {
            val trimmedContent = content.trim()
            if (trimmedContent.length < 2) {
                _uiEvent.emit(CommentUiEvent.FailedToEditComment("댓글 내용을 입력해 주세요"))
                return@launch
            }
            val token = getUserInfoUseCase().first().token
            if (token.isEmpty()) {
                _uiEvent.emit(CommentUiEvent.FailedToEditComment("로그인이 필요합니다"))
                return@launch
            }

            val savedContent = editedCommentHtml(trimmedContent, stickers)
            modifyCommentUseCase(
                NuboModifyCommentParam(
                    boardUid = board.uid,
                    postUid = postUid,
                    commentUid = commentUid,
                    content = savedContent,
                    token = token
                )
            ).collect { response ->
                response.handle(
                    onError = { error ->
                        _uiEvent.emit(CommentUiEvent.FailedToEditComment(error.message))
                    }
                ) { result ->
                    if (result.success) {
                        boardStateSync.editComment(commentUid, savedContent)
                        _uiEvent.emit(CommentUiEvent.CommentEdited)
                    } else {
                        _uiEvent.emit(CommentUiEvent.FailedToEditComment(result.error))
                    }
                }
            }
        }
    }

    private fun applyMutation(mutation: BoardMutation) {
        val current = (_comments.value as? NuboResponse.Success)?.data ?: return
        if (mutation is BoardMutation.CommentAdded && mutation.comment.postUid != loadedPostUid) return
        if (mutation is BoardMutation.CommentRemoved && mutation.postUid != loadedPostUid) return
        _comments.value = NuboResponse.Success(current.applyCommentMutation(mutation))
    }
}

internal fun editedCommentHtml(content: String, stickers: List<CommentSticker>): String =
    content.toSafeCommentHtml() + stickers.joinToString("") { "<p>${it.html}</p>" }

internal fun String.toSafeCommentHtml(): String = replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&#39;")
