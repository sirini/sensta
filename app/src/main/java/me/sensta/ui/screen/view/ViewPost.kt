package me.sensta.ui.screen.view

import androidx.compose.runtime.Composable
import me.domain.model.board.NuboBoardViewResponse
import me.sensta.ui.screen.home.post.PostCarousel
import me.sensta.ui.screen.view.content.ViewPostActions
import me.sensta.ui.screen.view.content.ViewPostCenterButtons
import me.sensta.ui.screen.view.content.ViewPostContent
import me.sensta.ui.screen.view.content.ViewPostExifDescription

// 사진을 먼저 걸고, 리액션과 설명표를 그 아래에 붙인다.
@Composable
fun ViewPost(postView: NuboBoardViewResponse) {
    val result = postView.result

    if (result.images.isNotEmpty()) {
        PostCarousel(images = result.images, postTitle = result.post.title)
    }
    ViewPostActions(result = result)
    ViewPostContent(result = result)
    if (result.images.isNotEmpty()) {
        ViewPostExifDescription(images = result.images)
    }
    ViewPostCenterButtons(postUid = result.post.uid)
}
