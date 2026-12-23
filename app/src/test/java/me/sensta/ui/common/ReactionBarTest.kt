package me.sensta.ui.common

import me.domain.model.board.NuboReaction.CLAP
import me.domain.model.board.NuboReaction.FIRE
import me.domain.model.board.NuboReaction.LIKE
import me.domain.model.board.NuboReaction.SAD
import me.domain.model.board.NuboReaction.WOW
import me.domain.model.board.NuboReactionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReactionBarTest {
    @Test
    fun `아무도 남기지 않아도 좋아요는 보인다`() {
        assertEquals(listOf(LIKE), visibleReactions(NuboReactionState(), 3))
    }

    @Test
    fun `접을 때 내 선택과 많은 종류를 남기고 순서는 지킨다`() {
        val state = NuboReactionState(mapOf(WOW to 5, CLAP to 1, FIRE to 9, SAD to 1), mine = SAD)

        assertEquals(listOf(LIKE, FIRE, SAD), visibleReactions(state, 2))
    }

    @Test
    fun `다른 리액션으로 바꾸면 이전 개수를 줄이고 취소하면 비운다`() {
        val state = NuboReactionState(mapOf(LIKE to 1), mine = LIKE)
        val changed = state.transitionTo(FIRE)

        assertEquals(mapOf(FIRE to 1), changed.counts)
        assertEquals(0, changed.transitionTo(null).total)
        assertNull(changed.transitionTo(null).mine)
    }
}
