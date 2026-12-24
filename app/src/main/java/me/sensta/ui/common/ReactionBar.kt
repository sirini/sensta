package me.sensta.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.domain.model.board.NuboReaction
import me.domain.model.board.NuboReactionState
import me.sensta.ui.theme.LocalSenstaExtendedColors

/**
 * 웹 ReactionPicker와 같은 규칙의 리액션 줄. 좋아요는 0개여도 보이고 나머지는 누가 남긴 것만
 * 보인다. 칩을 누르면 바로 남기거나 취소하고, 마지막 버튼은 전체 목록을 연다.
 */
@Composable
fun ReactionBar(
    state: NuboReactionState,
    onSelect: (NuboReaction) -> Unit,
    modifier: Modifier = Modifier,
    maxKinds: Int = Int.MAX_VALUE
) {
    val haptic = LocalHapticFeedback.current
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val chips = remember(state, maxKinds) { visibleReactions(state, maxKinds) }
    val hiddenKinds = state.present.count { it !in chips }
    val select: (NuboReaction) -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        onSelect(it)
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        chips.forEach { reaction ->
            ReactionChip(
                reaction = reaction,
                count = state.count(reaction),
                selected = state.mine == reaction,
                onClick = { select(reaction) }
            )
        }
        Chip(
            selected = false,
            description = "리액션 추가",
            onClick = { showPicker = true }
        ) {
            Icon(
                imageVector = Icons.Outlined.AddReaction,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            if (hiddenKinds > 0) CountText("+$hiddenKinds")
        }
    }

    if (showPicker) {
        ReactionPickerSheet(
            state = state,
            onDismissRequest = { showPicker = false },
            onSelect = {
                showPicker = false
                select(it)
            }
        )
    }
}

/** 접을 때는 내 선택과 개수가 많은 종류를 남기되 표시 순서는 유지한다. */
internal fun visibleReactions(state: NuboReactionState, maxKinds: Int): List<NuboReaction> {
    val others = state.present.filter { it != NuboReaction.LIKE }
    val kept = others
        .sortedByDescending { if (it == state.mine) Int.MAX_VALUE else state.count(it) }
        .take(maxKinds)
        .toSet()
    return listOf(NuboReaction.LIKE) + others.filter { it in kept }
}

@Composable
private fun ReactionChip(
    reaction: NuboReaction,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scale = remember { Animatable(1f) }
    var wasSelected by remember { mutableStateOf(selected) }
    LaunchedEffect(selected) {
        if (selected && !wasSelected) {
            scale.snapTo(0.5f)
            scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
        }
        wasSelected = selected
    }

    Chip(
        selected = selected,
        description = "${reaction.label} ${count}개" + if (selected) ", 선택 취소" else "",
        onClick = onClick
    ) {
        if (reaction == NuboReaction.LIKE && !selected) {
            Icon(
                imageVector = Icons.Default.FavoriteBorder,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Text(
                text = reaction.emoji,
                fontSize = 15.sp,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
            )
        }
        if (count > 0) {
            AnimatedContent(
                targetState = count,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    slideInVertically { it * direction } togetherWith
                        slideOutVertically { -it * direction }
                },
                label = "리액션 개수"
            ) { CountText(it.toString()) }
        }
    }
}

@Composable
private fun CountText(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.SemiBold
)

@Composable
private fun Chip(
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val contentColor = LocalContentColor.current
    val dot = LocalSenstaExtendedColors.current.dot
    Surface(
        onClick = onClick,
        modifier = Modifier.semantics {
            contentDescription = description
            this.selected = selected
            role = Role.Button
        },
        shape = MaterialTheme.shapes.medium,
        color = if (selected) dot.copy(alpha = 0.16f) else contentColor.copy(alpha = 0.08f),
        contentColor = contentColor,
        border = BorderStroke(1.dp, if (selected) dot else Color.Transparent)
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 36.dp)
                .padding(horizontal = 10.dp)
                .clearAndSetSemantics { },
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) { content() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReactionPickerSheet(
    state: NuboReactionState,
    onDismissRequest: () -> Unit,
    onSelect: (NuboReaction) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // 선택 창은 별도 창이라 표시줄 색을 물려받지 않는다. 위쪽은 창을 연 화면의 글자색을 따른다.
        properties = ModalBottomSheetProperties(
            isAppearanceLightStatusBars = LocalContentColor.current.luminance() < 0.5f,
            isAppearanceLightNavigationBars = !isSystemInDarkTheme()
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = "마음에 드는 반응을 골라 보세요",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            items(NuboReaction.entries, key = { it.key }) { reaction ->
                val selected = state.mine == reaction
                Surface(
                    onClick = { onSelect(reaction) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) {
                        LocalSenstaExtendedColors.current.dot.copy(alpha = 0.16f)
                    } else {
                        Color.Transparent
                    },
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics {
                        contentDescription = "${reaction.label} ${state.count(reaction)}개" +
                            if (selected) ", 선택 취소" else ""
                    }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(vertical = 10.dp)
                            .clearAndSetSemantics { }
                    ) {
                        Text(text = reaction.emoji, fontSize = 28.sp)
                        Text(
                            text = reaction.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
