package me.sensta.ui.screen.news

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import me.data.env.Env
import me.domain.model.board.NuboPost
import me.sensta.article.decodeEntities
import me.sensta.article.readingMinutes
import me.sensta.article.toPlainText
import me.sensta.ui.theme.displayFontFamily
import me.sensta.util.toPreviewImagePath
import me.sensta.util.toRelativeTime

// 가장 새로운 소식 한 편을 크게 보여 준다.
@Composable
fun NewsLead(post: NuboPost, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        if (post.cover.isNotBlank()) {
            AsyncImage(
                model = Env.DOMAIN + post.cover.toPreviewImagePath(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.6f)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
        Text(
            text = post.title.decodeEntities(),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = remember(post.content) { post.content.toPlainText() },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 10.dp)
        )
        NewsMeta(post = post, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
fun NewsRow(post: NuboPost, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = post.title.decodeEntities(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = displayFontFamily,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            NewsMeta(post = post, modifier = Modifier.padding(top = 8.dp))
        }
        if (post.cover.isNotBlank()) {
            AsyncImage(
                model = Env.DOMAIN + post.cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(108.dp)
                    .aspectRatio(1.35f)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}

@Composable
private fun NewsMeta(post: NuboPost, modifier: Modifier = Modifier) {
    val text = remember(post) {
        buildList {
            add(post.submitted.toRelativeTime())
            add("${readingMinutes(post.content)}분 읽기")
            if (post.reactions.total > 0) {
                val emojis = post.reactions.present
                    .sortedByDescending(post.reactions::count)
                    .take(3)
                    .joinToString("") { it.emoji }
                add("$emojis ${post.reactions.total}")
            }
            if (post.comment > 0) add("댓글 ${post.comment}")
        }.joinToString(" · ")
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}
