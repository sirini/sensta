package me.sensta.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.domain.model.board.NuboBoard
import me.domain.model.board.NuboPost
import me.domain.repository.NuboResponse
import me.domain.usecase.auth.GetUserInfoUseCase
import me.domain.usecase.board.GetPostListUseCase
import me.sensta.diagnostics.AppDiagnostics
import me.sensta.sync.BoardMutation
import me.sensta.sync.BoardStateSync
import me.sensta.sync.applyPostMutation
import javax.inject.Inject

@HiltViewModel
class NewsViewModel @Inject constructor(
    private val getPostListUseCase: GetPostListUseCase,
    private val getUserInfoUseCase: GetUserInfoUseCase,
    private val boardStateSync: BoardStateSync
) : ViewModel() {
    private val _posts = mutableStateOf<NuboResponse<List<NuboPost>>>(NuboResponse.Loading)
    val posts: State<NuboResponse<List<NuboPost>>> get() = _posts

    // 홈 피드에 흘려 보내는 최신 소식. 태그로 좁힌 목록과 따로 둔다.
    private val _headlines = mutableStateOf<List<NuboPost>>(emptyList())
    val headlines: State<List<NuboPost>> get() = _headlines

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> get() = _isLoading

    private val _tag = mutableStateOf("")
    val tag: State<String> get() = _tag

    private var nextPage = FIRST_PAGE
    private var reachedEnd = false
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            boardStateSync.mutations.collect(::applyMutation)
        }
        refresh()
    }

    fun refresh() = load(FIRST_PAGE)

    fun loadMore() {
        if (_isLoading.value || reachedEnd || _posts.value !is NuboResponse.Success) return
        load(nextPage)
    }

    /** 빈 문자열이면 전체 소식을 보여 준다. */
    fun filterByTag(tag: String) {
        if (_tag.value == tag) return
        _tag.value = tag
        _posts.value = NuboResponse.Loading
        load(FIRST_PAGE)
    }

    private fun load(page: Int) {
        loadJob?.cancel()
        _isLoading.value = true
        loadJob = viewModelScope.launch {
            val requestRevision = boardStateSync.revision
            val requestTag = _tag.value
            val response = getPostListUseCase(
                page = page,
                option = if (requestTag.isEmpty()) TITLE_OPTION else TAG_OPTION,
                keyword = requestTag,
                token = getUserInfoUseCase().first().token,
                board = NuboBoard.NEWS
            ).first()

            when (response) {
                is NuboResponse.Success -> applyLoaded(page, requestTag, response.data, requestRevision)
                is NuboResponse.Error -> {
                    AppDiagnostics.report("소식 목록", response)
                    // 이미 읽던 목록이 있으면 오류 화면으로 바꾸지 않는다.
                    if (_posts.value !is NuboResponse.Success) _posts.value = response
                }
                NuboResponse.Loading -> Unit
            }
            _isLoading.value = false
        }
    }

    private fun applyLoaded(page: Int, tag: String, loaded: List<NuboPost>, requestRevision: Long) {
        val posts = boardStateSync.applyToPosts(loaded, requestRevision)
        val previous = if (page == FIRST_PAGE) {
            emptyList()
        } else {
            (_posts.value as? NuboResponse.Success)?.data.orEmpty()
        }
        _posts.value = NuboResponse.Success((previous + posts).distinctBy(NuboPost::uid))
        if (page == FIRST_PAGE && tag.isEmpty()) _headlines.value = posts.take(HEADLINE_COUNT)
        reachedEnd = loaded.isEmpty()
        nextPage = page + 1
    }

    private fun applyMutation(mutation: BoardMutation) {
        val current = (_posts.value as? NuboResponse.Success)?.data ?: return
        _posts.value = NuboResponse.Success(current.applyPostMutation(mutation))
    }

    private companion object {
        const val FIRST_PAGE = 1
        const val TITLE_OPTION = 0
        const val TAG_OPTION = 3
        const val HEADLINE_COUNT = 5
    }
}
