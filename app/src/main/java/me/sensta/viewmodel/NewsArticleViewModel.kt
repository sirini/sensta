package me.sensta.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.domain.model.board.NuboBoard
import me.domain.model.board.NuboBoardViewResponse
import me.domain.repository.NuboResponse
import me.domain.usecase.auth.GetUserInfoUseCase
import me.domain.usecase.view.GetPostViewUseCase
import me.sensta.diagnostics.AppDiagnostics
import me.sensta.sync.BoardStateSync
import me.sensta.sync.applyMutation
import javax.inject.Inject

/** 소식 한 편. 내비게이션 항목마다 하나씩 생기므로 이전 기사로 돌아가도 내용이 남는다. */
@HiltViewModel
class NewsArticleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getUserInfoUseCase: GetUserInfoUseCase,
    private val getPostViewUseCase: GetPostViewUseCase,
    private val boardStateSync: BoardStateSync
) : ViewModel() {
    val postUid: Int = savedStateHandle.get<String>(POST_UID)?.toIntOrNull() ?: 0

    private val _article = mutableStateOf<NuboResponse<NuboBoardViewResponse>>(NuboResponse.Loading)
    val article: State<NuboResponse<NuboBoardViewResponse>> get() = _article

    private var countedHit = false
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            boardStateSync.mutations.collect { mutation ->
                val current = (_article.value as? NuboResponse.Success)?.data ?: return@collect
                _article.value = NuboResponse.Success(current.applyMutation(mutation))
            }
        }
        load()
    }

    fun load() {
        loadJob?.cancel()
        _article.value = NuboResponse.Loading
        loadJob = viewModelScope.launch {
            val requestRevision = boardStateSync.revision
            val response = getPostViewUseCase(
                postUid = postUid,
                token = getUserInfoUseCase().first().token,
                needUpdateHit = !countedHit,
                board = NuboBoard.NEWS
            ).first()
            _article.value = when (response) {
                is NuboResponse.Success -> {
                    countedHit = true
                    NuboResponse.Success(boardStateSync.applyToPostView(response.data, requestRevision))
                }
                is NuboResponse.Error -> {
                    AppDiagnostics.report("소식 본문", response)
                    response
                }
                NuboResponse.Loading -> response
            }
        }
    }

    companion object {
        const val POST_UID = "postUid"
    }
}
