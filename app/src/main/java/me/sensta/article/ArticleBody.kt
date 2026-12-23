package me.sensta.article

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import me.data.env.Env
import me.sensta.ui.theme.displayFontFamily

/** 본문 블록을 앱 글꼴과 색으로 그린다. 링크는 시스템 브라우저로 연다. */
@Composable
fun ArticleBody(html: String, modifier: Modifier = Modifier) {
    val blocks = remember(html) { parseArticle(html) }
    val body = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 29.sp)

    SelectionContainer(modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth()) {
            blocks.forEach { block ->
                when (block) {
                    is ArticleBlock.Heading -> Text(
                        text = inlineText(block.html),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = displayFontFamily,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp)
                    )

                    is ArticleBlock.Paragraph -> Text(
                        text = inlineText(block.html),
                        style = body,
                        modifier = Modifier.padding(bottom = 18.dp)
                    )

                    is ArticleBlock.Quote -> Row(
                        modifier = Modifier
                            .height(IntrinsicSize.Min)
                            .padding(bottom = 18.dp)
                    ) {
                        VerticalDivider(
                            modifier = Modifier.fillMaxHeight(),
                            thickness = 2.dp,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = inlineText(block.html),
                            style = body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 14.dp)
                        )
                    }

                    is ArticleBlock.ListItem -> Row(modifier = Modifier.padding(bottom = 10.dp)) {
                        Text(
                            text = block.number?.let { "$it." } ?: "•",
                            style = body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(24.dp)
                        )
                        Text(
                            text = inlineText(block.html),
                            style = body,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    is ArticleBlock.Image -> AsyncImage(
                        model = if (block.src.startsWith("/")) Env.DOMAIN + block.src else block.src,
                        contentDescription = block.description.ifBlank { null },
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp)
                    )

                    ArticleBlock.Divider -> HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun inlineText(html: String): AnnotatedString {
    val linkColor = MaterialTheme.colorScheme.onSurface
    return remember(html, linkColor) {
        AnnotatedString.fromHtml(
            htmlString = html,
            linkStyles = TextLinkStyles(
                style = SpanStyle(
                    color = linkColor,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline
                )
            )
        )
    }
}
