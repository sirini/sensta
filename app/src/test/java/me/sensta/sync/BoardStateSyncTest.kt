package me.sensta.sync

import me.domain.model.board.NuboCategory
import me.domain.model.board.NuboComment
import me.domain.model.board.NuboPost
import me.domain.model.board.NuboReaction.FIRE
import me.domain.model.board.NuboReaction.LIKE
import me.domain.model.board.NuboReactionState
import me.domain.model.common.NuboWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class BoardStateSyncTest {
    private val writer = NuboWriter(7, "작가", "", "")

    private val before = NuboReactionState(mapOf(LIKE to 3), mine = null)
    private val after = before.transitionTo(LIKE)

    @Test
    fun `리액션 변경을 거듭 적용해도 결과가 같다`() {
        val mutation = BoardMutation.PostReactionChanged(postUid = 10, state = after)

        val changed = requireNotNull(post().applyMutation(mutation))

        assertEquals(after, changed.reactions)
        assertEquals(changed, changed.applyMutation(mutation))
    }

    @Test
    fun `요청이 끝나기 전에는 조회 결과보다 내 리액션을 우선한다`() {
        val sync = BoardStateSync()
        sync.changePostReaction(10, after, settled = false)

        assertEquals(after, requireNotNull(sync.applyToPost(post(reactions = before))).reactions)
    }

    @Test
    fun `확정 전에 시작한 조회만 무시하고 이후 서버 값은 받아들인다`() {
        val sync = BoardStateSync()
        val staleRevision = sync.revision
        sync.changePostReaction(10, after, settled = false)
        sync.changePostReaction(10, after, settled = true)
        // 확정한 뒤 웹에서 리액션을 바꾼 경우
        val fromWeb = NuboReactionState(mapOf(LIKE to 3, FIRE to 1), mine = FIRE)

        assertEquals(
            after,
            requireNotNull(sync.applyToPost(post(reactions = before), staleRevision)).reactions
        )
        assertEquals(fromWeb, requireNotNull(sync.applyToPost(post(reactions = fromWeb))).reactions)
    }

    @Test
    fun `댓글 리액션도 확정 전에는 이전 응답으로 되돌아가지 않는다`() {
        val sync = BoardStateSync()
        sync.changeCommentReaction(31, after, settled = false)

        val applied = sync.applyToComments(10, listOf(comment(reactions = before))).single()

        assertEquals(after, applied.reactions)
    }

    @Test
    fun `댓글 작성 보정은 서버 재조회 성공 뒤 중복 반영되지 않는다`() {
        val sync = BoardStateSync()
        val comment = comment(uid = 55)
        sync.addComment(comment)

        assertEquals(2, requireNotNull(sync.applyToPost(post(comment = 1))).comment)
        assertEquals(listOf(55), sync.applyToComments(10, emptyList()).map { it.uid })

        sync.reconcileComments(postUid = 10, serverComments = listOf(comment))
        assertEquals(2, requireNotNull(sync.applyToPost(post(comment = 2))).comment)
    }

    @Test
    fun `댓글 작성 전에 시작한 상세 조회는 늦게 끝나도 이전 댓글 수를 덮어쓰지 않는다`() {
        val sync = BoardStateSync()
        sync.applyToPost(post(comment = 1))
        val requestRevision = sync.revision

        sync.addComment(comment(uid = 56))
        sync.reconcileComments(postUid = 10, serverComments = listOf(comment(uid = 56)))

        val lateStaleResponse = requireNotNull(
            sync.applyToPost(post(comment = 1), requestRevision = requestRevision)
        )
        assertEquals(2, lateStaleResponse.comment)
    }

    @Test
    fun `댓글 재조회가 이전 목록이면 낙관적 댓글을 유지한다`() {
        val sync = BoardStateSync()
        val added = comment(uid = 57)
        sync.addComment(added)

        sync.reconcileComments(postUid = 10, serverComments = emptyList())

        assertEquals(listOf(57), sync.applyToComments(10, emptyList()).map { it.uid })
    }

    @Test
    fun `확정 후 갱신된 댓글 수도 더 오래된 응답으로 되돌아가지 않는다`() {
        val sync = BoardStateSync()
        sync.applyToPost(post(comment = 1))
        val staleRevision = sync.revision
        sync.addComment(comment(uid = 58))
        val currentRevision = sync.revision

        sync.applyToPost(post(comment = 2), requestRevision = currentRevision)
        sync.applyToPost(post(comment = 3), requestRevision = currentRevision)

        assertEquals(
            3,
            requireNotNull(sync.applyToPost(post(comment = 1), staleRevision)).comment
        )
    }

    @Test
    fun `삭제와 수정 이벤트가 모든 목록 모델에 적용된다`() {
        val edited = post().applyMutation(
            BoardMutation.PostEdited(10, "새 제목", "새 내용", listOf("태그"))
        )
        val removed = post().applyMutation(BoardMutation.PostRemoved(10))

        assertEquals("새 제목", edited?.title)
        assertEquals("새 내용", edited?.content)
        assertNull(removed)
    }

    @Test
    fun `댓글 리액션과 삭제도 원본 모델을 직접 바꾼다`() {
        val liked = listOf(comment()).applyCommentMutation(
            BoardMutation.CommentReactionChanged(commentUid = 31, state = after)
        )
        val removed = liked.applyCommentMutation(
            BoardMutation.CommentRemoved(commentUid = 31, postUid = 10, keepPlaceholder = false)
        )

        assertEquals(after, liked.single().reactions)
        assertTrue(removed.isEmpty())
    }

    private fun post(
        reactions: NuboReactionState = NuboReactionState(),
        comment: Int = 0
    ) = NuboPost(
        uid = 10,
        title = "제목",
        content = "내용",
        submitted = LocalDateTime.of(2026, 9, 1, 12, 0),
        hit = 0,
        status = 0,
        category = NuboCategory(5, "사진"),
        cover = "",
        comment = comment,
        reactions = reactions,
        writer = writer
    )

    private fun comment(uid: Int = 31, reactions: NuboReactionState = NuboReactionState()) = NuboComment(
        uid = uid,
        replyUid = uid,
        postUid = 10,
        writer = writer,
        reactions = reactions,
        submitted = LocalDateTime.of(2026, 9, 1, 12, 0),
        status = 0,
        content = "댓글 내용"
    )
}
