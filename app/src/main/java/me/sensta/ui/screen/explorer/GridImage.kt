package me.sensta.ui.screen.explorer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import me.data.env.Env
import me.domain.model.board.NuboPost
import me.sensta.article.decodeEntities
import me.sensta.ui.navigation.Screen
import me.sensta.ui.navigation.common.LocalNavController
import me.sensta.ui.theme.LocalSenstaExtendedColors
import me.sensta.viewmodel.local.LocalCommonViewModel
import me.sensta.viewmodel.local.LocalExplorerViewModel

@OptIn(FlowPreview::class)
@Composable
fun GridImage(posts: List<NuboPost>) {
    val navController = LocalNavController.current
    val commonViewModel = LocalCommonViewModel.current
    val explorerViewModel = LocalExplorerViewModel.current
    val gridState = rememberLazyStaggeredGridState()
    val currentPosts by rememberUpdatedState(posts)
    // 한 번 읽은 사진의 비율을 기억해 되돌아올 때 배치가 흔들리지 않게 한다.
    val ratios = remember { mutableStateMapOf<Int, Float>() }

    // 스크롤 상태를 감시해서 마지막 항목에 도달하면 이전 사진들 불러오기
    LaunchedEffect(gridState) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .debounce(500)
            .distinctUntilChanged()
            .collect { index ->
                index?.let {
                    if (currentPosts.isNotEmpty() && index >= currentPosts.lastIndex - 6) {
                        explorerViewModel.refresh(resetPaging = false)
                    }
                }
            }
    }

    LazyVerticalStaggeredGrid(
        state = gridState,
        columns = StaggeredGridCells.Fixed(2),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalItemSpacing = 20.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        items(posts, key = { it.uid }) { post ->
            Column(
                modifier = Modifier
                    .animateItem()
                    .clickable {
                        commonViewModel.updatePostUid(post.uid)
                        navController.navigate(Screen.View.route) {
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
            ) {
                AsyncImage(
                    model = Env.DOMAIN + post.cover,
                    contentDescription = post.title,
                    contentScale = ContentScale.Crop,
                    onSuccess = { state ->
                        val size = state.painter.intrinsicSize
                        if (size.isSpecified && size.height > 0f) {
                            ratios[post.uid] = (size.width / size.height).coerceIn(0.5f, 2f)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratios[post.uid] ?: DEFAULT_RATIO)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Text(
                    text = post.title.decodeEntities(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = post.writer.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (post.reactions.total > 0) ReactionDot(post.reactions.total)
                }
            }
        }
    }
}

// 사이트와 같은 빨간 스티커로 받은 리액션 수를 보여 준다.
@Composable
private fun ReactionDot(count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "리액션 ${count}개"
        }
    ) {
        Box(
            modifier = Modifier
                .padding(end = 5.dp)
                .size(7.dp)
                .background(LocalSenstaExtendedColors.current.dot, CircleShape)
        )
        Text(text = count.toString(), style = MaterialTheme.typography.labelMedium)
    }
}

private const val DEFAULT_RATIO = 1.5f
