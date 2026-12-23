package me.sensta.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.asIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import me.domain.model.board.NuboBoard
import me.domain.model.board.NuboComment
import javax.inject.Inject

@HiltViewModel
class CommonViewModel @Inject constructor() : ViewModel() {
    private val _postUid = mutableIntStateOf(0)
    val postUid = _postUid.asIntState()

    private val _fullImagePath = mutableStateOf<String>("")
    val fullImagePath: State<String> get() = _fullImagePath

    private val _fullImageContentDescription = mutableStateOf("")
    val fullImageContentDescription: State<String> get() = _fullImageContentDescription

    private val _showFullScreen = mutableStateOf(false)
    val showFullScreen: State<Boolean> get() = _showFullScreen

    private val _pagerIndex = mutableIntStateOf(0)
    val pagerIndex = _pagerIndex.asIntState()

    private var _showCommentDialog = mutableStateOf(false)
    val showCommentDialog: State<Boolean> get() = _showCommentDialog

    // 댓글 작성 다이얼로그가 등록할 게시글. 사진 상세의 postUid와 섞이지 않게 따로 둔다.
    private val _commentPostUid = mutableIntStateOf(0)
    val commentPostUid = _commentPostUid.asIntState()

    private val _commentBoard = mutableStateOf(NuboBoard.PHOTO)
    val commentBoard: State<NuboBoard> get() = _commentBoard

    private val _commentReplyTarget = mutableStateOf<NuboComment?>(null)
    val commentReplyTarget: State<NuboComment?> get() = _commentReplyTarget

    // 이미 목록에서 가져왔던 사진 정보들 저장하기
    fun updatePostUid(postUid: Int) {
        _pagerIndex.intValue = 0
        _postUid.intValue = postUid
    }

    // 여러 장의 사진을 좌우로 넘길 때마다 페이저 인덱스도 업데이트
    fun updatePagerIndex(index: Int) {
        _pagerIndex.intValue = index
    }

    // 댓글 달기용 다이얼로그 띄우기
    fun openWriteCommentDialog(postUid: Int, board: NuboBoard = NuboBoard.PHOTO) {
        _commentPostUid.intValue = postUid
        _commentBoard.value = board
        _commentReplyTarget.value = null
        _showCommentDialog.value = true
    }

    // 선택한 댓글을 답글 대상으로 지정하고 작성 다이얼로그를 연다.
    fun openReplyCommentDialog(comment: NuboComment, board: NuboBoard = NuboBoard.PHOTO) {
        _commentPostUid.intValue = comment.postUid
        _commentBoard.value = board
        _commentReplyTarget.value = comment
        _showCommentDialog.value = true
    }

    // 댓글 달기용 다이얼로그 닫기
    fun closeWriteCommentDialog() {
        _showCommentDialog.value = false
        _commentReplyTarget.value = null
    }

    // 이미지 전체 화면으로 보기
    fun openFullScreen(imagePath: String, contentDescription: String) {
        _fullImagePath.value = imagePath
        _fullImageContentDescription.value = contentDescription
        _showFullScreen.value = true
    }

    // 이미지 전체 화면 닫기
    fun closeFullScreen() {
        _fullImagePath.value = ""
        _fullImageContentDescription.value = ""
        _showFullScreen.value = false
    }
}
