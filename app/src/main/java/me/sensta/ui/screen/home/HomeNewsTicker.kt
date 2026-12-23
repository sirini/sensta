package me.sensta.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import me.domain.model.board.NuboPost
import me.sensta.article.decodeEntities
import me.sensta.ui.theme.LocalSenstaExtendedColors

/** 홈 사진 위에서 최신 소식 제목을 차례로 보여 준다. 제목은 기사로, 머리말은 목록으로 이동한다. */
@Composable
fun HomeNewsTicker(
    headlines: List<NuboPost>,
    onOpenArticle: (NuboPost) -> Unit,
    onOpenList: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (headlines.isEmpty()) return
    val lifecycleOwner = LocalLifecycleOwner.current
    var index by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(headlines.size, lifecycleOwner) {
        if (headlines.size < 2) return@LaunchedEffect
        // 화면이 보이지 않을 때는 넘기지 않는다.
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(TICK_MILLIS)
                index = (index + 1) % headlines.size
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = Color.Black.copy(alpha = 0.42f),
        contentColor = LocalSenstaExtendedColors.current.onMedia
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "소식",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable(onClickLabel = "소식 목록 보기", onClick = onOpenList)
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            )
            AnimatedContent(
                targetState = headlines[index % headlines.size],
                contentKey = { it.uid },
                transitionSpec = {
                    (slideInVertically { it } + fadeIn()) togetherWith
                        (slideOutVertically { -it } + fadeOut())
                },
                label = "최신 소식",
                modifier = Modifier.weight(1f)
            ) { post ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClickLabel = "소식 읽기") { onOpenArticle(post) }
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = post.title.decodeEntities(),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private const val TICK_MILLIS = 5_000L
