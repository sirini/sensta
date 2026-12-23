package me.sensta.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import me.domain.model.board.NuboPost
import me.domain.repository.NuboResponse
import me.sensta.ui.common.LocalScrollBehavior
import me.sensta.ui.navigation.Screen
import me.sensta.ui.navigation.common.LocalNavController
import me.sensta.ui.screen.news.NewsLead
import me.sensta.ui.screen.news.NewsRow
import me.sensta.viewmodel.local.LocalNewsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen() {
    val newsViewModel = LocalNewsViewModel.current
    val scrollBehavior = LocalScrollBehavior.current
    val posts by newsViewModel.posts
    val isLoading by newsViewModel.isLoading
    val tag by newsViewModel.tag

    LaunchedEffect(Unit) { scrollBehavior.state.heightOffset = 0f }
    BackHandler(enabled = tag.isNotEmpty()) { newsViewModel.filterByTag("") }

    PullToRefreshBox(
        isRefreshing = isLoading && posts is NuboResponse.Success,
        onRefresh = newsViewModel::refresh,
        modifier = Modifier.fillMaxSize()
    ) {
        when (val response = posts) {
            NuboResponse.Loading -> LoadingScreen()
            is NuboResponse.Error -> NewsMessage(
                message = "소식을 불러오지 못했습니다.",
                action = "다시 시도하기",
                onAction = newsViewModel::refresh
            )
            is NuboResponse.Success -> NewsList(
                posts = response.data,
                tag = tag,
                isLoading = isLoading,
                onClearTag = { newsViewModel.filterByTag("") },
                onLoadMore = newsViewModel::loadMore
            )
        }
    }
}

@Composable
private fun NewsList(
    posts: List<NuboPost>,
    tag: String,
    isLoading: Boolean,
    onClearTag: () -> Unit,
    onLoadMore: () -> Unit
) {
    val navController = LocalNavController.current
    val listState = rememberLazyListState()
    val open: (NuboPost) -> Unit = { navController.navigate(Screen.News.article(it.uid)) }

    // 마지막 소식에 가까워지면 다음 묶음을 미리 불러온다.
    LaunchedEffect(listState, posts.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .filter { it >= posts.size - PREFETCH_DISTANCE }
            .collect { onLoadMore() }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 32.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "header") {
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp)) {
                Text(text = "소식", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "카메라와 사진, IT 업계의 새로운 소식",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (tag.isNotEmpty()) {
                    InputChip(
                        selected = true,
                        onClick = onClearTag,
                        label = { Text("#$tag") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "태그 해제",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        if (posts.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = "아직 소식이 없습니다.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }

        itemsIndexed(posts, key = { _, post -> post.uid }) { index, post ->
            if (index == 0 && tag.isEmpty()) {
                NewsLead(post = post, onClick = { open(post) })
            } else {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                NewsRow(post = post, onClick = { open(post) })
            }
        }

        if (isLoading && posts.isNotEmpty()) {
            item(key = "loading") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                ) { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) }
            }
        }
    }
}

@Composable
internal fun NewsMessage(message: String, action: String, onAction: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = message)
            Button(onClick = onAction, modifier = Modifier.padding(top = 20.dp)) { Text(action) }
        }
    }
}

private const val PREFETCH_DISTANCE = 4
