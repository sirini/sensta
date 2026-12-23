package me.sensta.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import me.data.env.Env
import me.domain.model.auth.hasCompleteSession
import me.domain.model.board.NuboBoard
import me.domain.model.board.NuboBoardViewResult
import me.domain.repository.NuboResponse
import me.sensta.article.ArticleBody
import me.sensta.article.decodeEntities
import me.sensta.article.readingMinutes
import me.sensta.ui.common.LocalScrollBehavior
import me.sensta.ui.common.ReactionBar
import me.sensta.ui.navigation.Screen
import me.sensta.ui.navigation.common.LocalNavController
import me.sensta.ui.screen.view.comment.CommentCard
import me.sensta.ui.screen.view.content.ViewPostTag
import me.sensta.util.CustomTime
import me.sensta.util.sharePost
import me.sensta.viewmodel.NewsArticleViewModel
import me.sensta.viewmodel.local.LocalAuthViewModel
import me.sensta.viewmodel.local.LocalCommentViewModel
import me.sensta.viewmodel.local.LocalCommonViewModel
import me.sensta.viewmodel.local.LocalNewsViewModel
import me.sensta.viewmodel.local.LocalReactionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsArticleScreen(articleViewModel: NewsArticleViewModel = hiltViewModel()) {
    val navController = LocalNavController.current
    val authViewModel = LocalAuthViewModel.current
    val commentViewModel = LocalCommentViewModel.current
    val commonViewModel = LocalCommonViewModel.current
    val scrollBehavior = LocalScrollBehavior.current
    val user by authViewModel.user
    val article by articleViewModel.article
    val comments by commentViewModel.comments

    LaunchedEffect(articleViewModel.postUid) {
        scrollBehavior.state.heightOffset = 0f
        commentViewModel.refresh(articleViewModel.postUid, NuboBoard.NEWS)
    }

    when (val response = article) {
        NuboResponse.Loading -> LoadingScreen()
        is NuboResponse.Error -> NewsMessage(
            message = "소식을 불러오지 못했습니다.",
            action = "다시 시도하기",
            onAction = articleViewModel::load
        )
        is NuboResponse.Success -> LazyColumn(
            contentPadding = PaddingValues(bottom = 32.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "article") { Article(response.data.result) }

            val commentList = (comments as? NuboResponse.Success)?.data.orEmpty()
            item(key = "comment-header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (commentList.isEmpty()) "댓글" else "댓글 ${commentList.size}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Button(onClick = {
                        if (user.hasCompleteSession) {
                            commonViewModel.openWriteCommentDialog(
                                articleViewModel.postUid,
                                NuboBoard.NEWS
                            )
                        } else {
                            navController.navigate(Screen.Login.route) { launchSingleTop = true }
                        }
                    }) { Text("댓글 남기기") }
                }
            }
            items(commentList, key = { it.uid }) { CommentCard(it) }
        }
    }
}

@Composable
private fun Article(result: NuboBoardViewResult) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val newsViewModel = LocalNewsViewModel.current
    val reactionViewModel = LocalReactionViewModel.current
    val post = result.post
    val title = remember(post.title) { post.title.decodeEntities() }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${post.submitted.format(CustomTime.simpleDate)} · " +
                        "${readingMinutes(post.content)}분 읽기 · 조회 ${post.hit}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { sharePost(context, post.uid, title, NuboBoard.NEWS) }) {
                    Icon(Icons.Outlined.Share, contentDescription = "소식 공유")
                }
            }
        }

        result.images.forEach { image ->
            AsyncImage(
                model = Env.DOMAIN + image.thumbnail.large,
                contentDescription = image.description.ifBlank { title },
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
                    .padding(bottom = 20.dp)
            )
        }

        ArticleBody(html = post.content, modifier = Modifier.padding(horizontal = 20.dp))

        if (result.tags.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                result.tags.forEach { tag ->
                    ViewPostTag(tag) {
                        newsViewModel.filterByTag(tag.name)
                        navController.navigate(Screen.News.route) {
                            popUpTo(Screen.News.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            }
        }

        ReactionBar(
            state = post.reactions,
            onSelect = { reactionViewModel.toggle(NuboBoard.NEWS, post, it) },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
