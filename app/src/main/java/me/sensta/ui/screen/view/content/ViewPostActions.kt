package me.sensta.ui.screen.view.content

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import kotlinx.coroutines.launch
import me.domain.model.board.NuboBoard
import me.domain.model.board.NuboBoardViewResult
import me.sensta.ui.common.CommonDialog
import me.sensta.ui.common.ReactionBar
import me.sensta.ui.common.UserReportDialog
import me.sensta.util.sharePost
import me.sensta.viewmodel.local.LocalAuthViewModel
import me.sensta.viewmodel.local.LocalPostViewViewModel
import me.sensta.viewmodel.local.LocalReactionViewModel
import me.sensta.viewmodel.local.LocalUserChatViewModel
import me.sensta.viewmodel.uievent.ChatUiEvent
import me.sensta.ui.screen.view.ViewPostEditDialog

@Composable
fun ViewPostActions(result: NuboBoardViewResult) {
    val post = result.post
    val reactionViewModel = LocalReactionViewModel.current
    val authViewModel = LocalAuthViewModel.current
    val postViewViewModel = LocalPostViewViewModel.current
    val userChatViewModel = LocalUserChatViewModel.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val userInfo by authViewModel.user
    var isReallyRemove by remember { mutableStateOf(false) }
    var isEditDialogVisible by remember { mutableStateOf(false) }
    var isReportDialogVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        userChatViewModel.uiEvent.collect { event ->
            when (event) {
                is ChatUiEvent.UserReported -> {
                    Toast.makeText(context, "사진 신고가 접수되었습니다", Toast.LENGTH_SHORT).show()
                }
                is ChatUiEvent.FailedToReport -> {
                    Toast.makeText(context, "사진 신고에 실패했습니다 (${event.message})", Toast.LENGTH_SHORT).show()
                }
                else -> Unit
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 4.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ReactionBar(
            state = post.reactions,
            onSelect = { reactionViewModel.toggle(NuboBoard.PHOTO, post, it) },
            modifier = Modifier.weight(1f)
        )
        if (userInfo.uid == post.writer.uid) {
            IconButton(onClick = { isEditDialogVisible = true }) {
                Icon(Icons.Outlined.Edit, contentDescription = "사진 정보 수정")
            }
            IconButton(onClick = { isReallyRemove = true }) {
                Icon(Icons.Outlined.Delete, contentDescription = "사진 삭제")
            }
        } else if (userInfo.token.isNotBlank()) {
            IconButton(onClick = { isReportDialogVisible = true }) {
                Icon(Icons.Outlined.Report, contentDescription = "사진 신고")
            }
        }
        IconButton(onClick = { sharePost(context, post.uid, post.title) }) {
            Icon(Icons.Outlined.Share, contentDescription = "게시물 공유")
        }
    }

    if (isReallyRemove) {
        CommonDialog(
            onDismissRequest = { isReallyRemove = false },
            onConfirm = {
                isReallyRemove = false
                coroutineScope.launch {
                    if (authViewModel.refreshForProtectedRequest()) {
                        postViewViewModel.remove(post.uid)
                    } else {
                        Toast.makeText(
                            context,
                            "로그인 세션을 갱신하지 못했습니다. 다시 시도해 주세요.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            icon = Icons.Outlined.Delete,
            content = {
                Text(
                    text = "작성하신 게시글을 정말로 삭제 할까요?",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        )
    }

    if (isEditDialogVisible) {
        ViewPostEditDialog(
            result = result,
            onDismissRequest = { isEditDialogVisible = false }
        ) { title, content, tags ->
            postViewViewModel.modify(
                postUid = post.uid,
                categoryUid = post.category.uid,
                status = post.status,
                title = title,
                content = content,
                tags = tags
            )
            isEditDialogVisible = false
        }
    }


    if (isReportDialogVisible) {
        UserReportDialog(
            title = "사진 신고",
            description = "이 사진이 커뮤니티 운영 원칙을 위반한 이유를 알려주세요.",
            onDismissRequest = { isReportDialogVisible = false },
            onReport = { reason ->
                userChatViewModel.reportUser(
                    targetUserUid = post.writer.uid,
                    content = "사진 #${post.uid} 신고: $reason"
                )
                isReportDialogVisible = false
            }
        )
    }
}
