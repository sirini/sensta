package me.sensta.ui.screen.home.post

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import me.data.env.Env
import me.sensta.ui.theme.LocalSenstaExtendedColors

@Composable
fun FeedCover(
    path: String,
    title: String,
    onClick: () -> Unit,
    onDoubleClick: () -> Unit,
    onLongClick: () -> Unit,
    isCurrent: Boolean,
    pageOffset: () -> Float,
    modifier: Modifier = Modifier
) {
    // 멈춰 있는 사진은 아주 천천히 다가오고, 넘길 때는 시차를 두고 따라온다.
    val zoom = remember { Animatable(1f) }
    LaunchedEffect(isCurrent) {
        if (isCurrent) zoom.animateTo(MAX_ZOOM, tween(ZOOM_MILLIS, easing = LinearOutSlowInEasing))
        else zoom.snapTo(1f)
    }
    val mediaColor = LocalSenstaExtendedColors.current.media

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(mediaColor)
            .combinedClickable(
                onClickLabel = "게시글 상세 보기",
                onLongClickLabel = "배경화면으로 설정",
                onClick = onClick,
                onDoubleClick = onDoubleClick,
                onLongClick = onLongClick
            )
    ) {
        AsyncImage(
            model = Env.DOMAIN + path,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom.value
                    scaleY = zoom.value
                    // 페이지보다 덜 움직이게 해 드러나는 빈 부분을 항상 화면 밖에 둔다.
                    translationY = -pageOffset() * size.height * PARALLAX
                }
        )
    }
}

private const val MAX_ZOOM = 1.06f
private const val ZOOM_MILLIS = 9_000
private const val PARALLAX = 0.25f
