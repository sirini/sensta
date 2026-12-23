package me.data.repository

import me.data.env.Env
import me.data.remote.api.NuboBoardApi
import me.data.remote.dto.board.BoardReactionRequestDto
import me.data.remote.dto.board.CommentReactionRequestDto
import me.data.remote.dto.board.ModifyCommentRequestDto
import me.data.remote.dto.board.ReactionResponseDto
import me.data.remote.dto.board.RemovePostRequestDto
import me.data.remote.dto.board.toEntity
import me.data.remote.dto.common.toEntity
import me.data.remote.dto.home.toEntity
import me.data.util.Upload
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.domain.model.board.NuboBoard
import me.domain.model.board.NuboBoardViewResponse
import me.domain.model.board.NuboComment
import me.domain.model.board.NuboEditorConfig
import me.domain.model.board.NuboGetPostsParam
import me.domain.model.board.NuboModifyCommentParam
import me.domain.model.board.NuboModifyPostParam
import me.domain.model.board.NuboPost
import me.domain.model.board.NuboPublicUserSummary
import me.domain.model.board.NuboReactionState
import me.domain.model.board.NuboRecentHashtagResponse
import me.domain.model.board.NuboSetReactionParam
import me.domain.model.board.NuboStudio
import me.domain.model.board.NuboStudioParam
import me.domain.model.board.NuboTagSuggestion
import me.domain.model.board.NuboWriteCommentParam
import me.domain.model.board.NuboWritePostParam
import me.domain.model.board.NuboWriteResponse
import me.domain.model.common.NuboResponseNothing
import me.domain.model.home.NuboLatestPost
import me.domain.repository.NuboBoardRepository
import me.domain.repository.NuboResponse
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class NuboBoardRepositoryImpl @Inject constructor(
    private val api: NuboBoardApi
) : NuboBoardRepository {

    override suspend fun getEditorConfig(
        boardId: String,
        token: String
    ): NuboResponse<NuboEditorConfig> {
        return try {
            val response = api.getEditorConfig(token.toAuthorizationHeader(), boardId)
            val result = response.result
            if (!response.success || result == null || result.config.uid < 1 || result.categories.isEmpty()) {
                NuboResponse.Error(response.error.ifBlank { "업로드 설정을 불러오지 못했습니다" })
            } else {
                NuboResponse.Success(result.toEntity())
            }
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "업로드 설정을 불러오지 못했습니다", cause = e)
        }
    }

    override suspend fun getTagSuggestions(
        query: String,
        limit: Int,
        token: String
    ): NuboResponse<List<NuboTagSuggestion>> {
        return try {
            val response = api.getTagSuggestions(token.toAuthorizationHeader(), query, limit)
            if (!response.success) {
                NuboResponse.Error(response.error.ifBlank { "태그 추천을 불러오지 못했습니다" })
            } else {
                NuboResponse.Success(response.result.map { it.toEntity() })
            }
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "태그 추천을 불러오지 못했습니다", cause = e)
        }
    }

    override suspend fun getPublicUserSummary(
        boardId: String,
        targetUserUid: Int
    ): NuboResponse<NuboPublicUserSummary> {
        return try {
            val response = api.getPublicUserSummary(boardId, targetUserUid)
            val result = response.result
            if (!response.success || result == null) {
                NuboResponse.Error(response.error.ifBlank { "사진가 통계를 불러오지 못했습니다" })
            } else {
                NuboResponse.Success(result.toEntity())
            }
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "사진가 통계를 불러오지 못했습니다", cause = e)
        }
    }

    // 로그인한 사용자의 작품과 누적 성과 가져오기
    override suspend fun getMyStudio(param: NuboStudioParam): NuboResponse<NuboStudio> {
        return try {
            val response = api.getMyStudio(
                authorization = param.token.toAuthorizationHeader(),
                id = Env.BOARD_ID,
                page = param.page,
                limit = param.limit,
                sort = param.sort.queryValue
            )
            if (!response.success || response.result == null) {
                NuboResponse.Error(response.error.ifBlank { "작품 정보를 불러오지 못했습니다" })
            } else {
                NuboResponse.Success(response.toEntity())
            }
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    // 게시글에 달린 댓글 목록 가져오기
    override suspend fun getComments(
        postUid: Int,
        token: String,
        board: NuboBoard
    ): NuboResponse<List<NuboComment>> {
        return try {
            val response = api.getComments(
                authorization = token.toAuthorizationHeader(),
                boardUid = board.uid,
                postUid = postUid,
                page = 1,
                limit = 100
            )
            NuboResponse.Success(response.toEntity().result.comments)
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    // 지정된 게시판의 최근글 목록 가져오기
    override suspend fun getHomeLatestPosts(
        limit: Int,
        token: String
    ): NuboResponse<List<NuboLatestPost>> {
        return try {
            val response = api.getHomeLatestPosts(
                authorization = token.toAuthorizationHeader(),
                id = Env.BOARD_ID,
                limit = limit
            )
            NuboResponse.Success(response.toEntity().result.items)
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    // 게시글 목록 가져오기
    override suspend fun getPosts(param: NuboGetPostsParam): NuboResponse<List<NuboPost>> {
        return try {
            val response = api.getPosts(
                authorization = param.token.toAuthorizationHeader(),
                id = param.board.id,
                page = param.page,
                option = param.option,
                keyword = param.keyword
            )
            val result = response.toEntity().result
            // 차단한 사용자의 콘텐츠는 홈과 탐색 어디에서도 노출하지 않는다.
            NuboResponse.Success(
                result.posts.filterNot { post -> post.writer.uid in result.blackList }
            )
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    // 게시글 내용 가져오기
    override suspend fun getPost(
        postUid: Int,
        token: String,
        needUpdateHit: Boolean,
        board: NuboBoard
    ): NuboResponse<NuboBoardViewResponse> {
        return try {
            val response = api.getPost(
                authorization = token.toAuthorizationHeader(),
                id = board.id,
                postUid = postUid,
                needUpdateHit = if (needUpdateHit) 1 else 0,
                latestLimit = 3
            )
            NuboResponse.Success(response.toEntity())
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    // 최근 사용된 해시태그들 목록 가져오기
    override suspend fun getRecentHashtags(
        boardUid: Int,
        limit: Int
    ): NuboResponse<NuboRecentHashtagResponse> {
        return try {
            val response = api.getRecentHashtags(
                boardUid = boardUid,
                limit = limit
            )
            NuboResponse.Success(response.toEntity())
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    // 댓글 삭제하기
    override suspend fun removeComment(
        boardUid: Int,
        removeTargetUid: Int,
        token: String
    ): NuboResponse<NuboResponseNothing> {
        return try {
            val response = api.removeComment(
                authorization = "Bearer $token",
                boardUid = boardUid,
                removeTargetUid = removeTargetUid
            )
            NuboResponse.Success(response.toEntity())
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    // 게시글 삭제하기
    override suspend fun removePost(
        boardUid: Int,
        postUid: Int,
        token: String
    ): NuboResponse<NuboResponseNothing> {
        return try {
            val response = api.removePost(
                authorization = "Bearer $token",
                request = RemovePostRequestDto(boardUid = boardUid, postUid = postUid)
            )
            NuboResponse.Success(response.toEntity())
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    // 기존 첨부 사진은 보내지 않으면 유지되므로 텍스트와 태그만 수정한다.
    override suspend fun modifyPost(param: NuboModifyPostParam): NuboResponse<NuboResponseNothing> {
        return try {
            val response = api.modifyPost(
                authorization = param.token.toAuthorizationHeader(),
                boardUid = param.boardUid.toString().toRequestBody(),
                postUid = param.postUid.toString().toRequestBody(),
                categoryUid = param.categoryUid.toString().toRequestBody(),
                isNotice = if (param.isNotice) "1".toRequestBody() else "0".toRequestBody(),
                isSecret = if (param.isSecret) "1".toRequestBody() else "0".toRequestBody(),
                title = param.title.toRequestBody(),
                content = param.content.toRequestBody(),
                tags = param.tags.joinToString(",").toRequestBody()
            )
            NuboResponse.Success(response.toEntity())
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    override suspend fun modifyComment(
        param: NuboModifyCommentParam
    ): NuboResponse<NuboResponseNothing> {
        return try {
            val response = api.modifyComment(
                authorization = param.token.toAuthorizationHeader(),
                request = ModifyCommentRequestDto(
                    boardUid = param.boardUid,
                    postUid = param.postUid,
                    modifyTargetUid = param.commentUid,
                    content = param.content
                )
            )
            NuboResponse.Success(response.toEntity())
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    override suspend fun setPostReaction(
        param: NuboSetReactionParam
    ): NuboResponse<NuboReactionState> = reactionResponse {
        api.setPostReaction(
            authorization = param.token.toAuthorizationHeader(),
            request = BoardReactionRequestDto(
                boardUid = param.board.uid,
                postUid = param.targetUid,
                reaction = param.reaction?.key
            )
        )
    }

    override suspend fun setCommentReaction(
        param: NuboSetReactionParam
    ): NuboResponse<NuboReactionState> = reactionResponse {
        api.setCommentReaction(
            authorization = param.token.toAuthorizationHeader(),
            request = CommentReactionRequestDto(
                boardUid = param.board.uid,
                commentUid = param.targetUid,
                reaction = param.reaction?.key
            )
        )
    }

    private suspend fun reactionResponse(
        request: suspend () -> ReactionResponseDto
    ): NuboResponse<NuboReactionState> = try {
        val response = request()
        val state = response.result
        if (!response.success || state == null) {
            NuboResponse.Error(response.error.ifBlank { "리액션을 남기지 못했습니다" })
        } else {
            NuboResponse.Success(state.toEntity())
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        NuboResponse.Error(message = e.localizedMessage ?: "리액션을 남기지 못했습니다", cause = e)
    }

    // 댓글 작성하기
    override suspend fun writeComment(param: NuboWriteCommentParam): NuboResponse<NuboWriteResponse> {
        return try {
            val response = param.replyTargetUid?.let { replyTargetUid ->
                api.replyComment(
                    authorization = "Bearer ${param.token}",
                    boardUid = param.boardUid,
                    postUid = param.postUid,
                    replyTargetUid = replyTargetUid,
                    content = param.content
                )
            } ?: api.writeComment(
                    authorization = "Bearer ${param.token}",
                    boardUid = param.boardUid,
                    postUid = param.postUid,
                    content = param.content
                )
            NuboResponse.Success(response.toEntity())
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        }
    }

    // 게시글 작성하기
    override suspend fun writePost(param: NuboWritePostParam): NuboResponse<NuboWriteResponse> {
        val tagString = param.tags.joinToString(",")
        val preparedFiles = mutableListOf<Upload.PreparedFile>()
        withContext(Dispatchers.IO) {
            for (uri in param.attachments) {
                val prepared = Upload.prepareImage(
                    context = param.context,
                    uri = uri,
                    name = "attachments[]"
                ) ?: break
                preparedFiles += prepared
            }
        }
        if (!hasExpectedUploadedImages(param.attachments.size, preparedFiles.size)) {
            preparedFiles.cleanUp()
            return NuboResponse.Error("사진 업로드를 준비하지 못했습니다")
        }
        val attachmentsMultipart = preparedFiles.map { it.part }

        val boardUidBody = param.boardUid.toString().toRequestBody()
        val categoryUidBody = param.categoryUid.toString().toRequestBody()
        val isNoticeBody = if (param.isNotice) "1".toRequestBody() else "0".toRequestBody()
        val isSecretBody = if (param.isSecret) "1".toRequestBody() else "0".toRequestBody()
        val titleBody = param.title.toRequestBody()
        val contentBody = param.content.toRequestBody()
        val tagsBody = tagString.toRequestBody()

        return try {
            val response = api.writePost(
                authorization = "Bearer ${param.token}",
                boardUid = boardUidBody,
                categoryUid = categoryUidBody,
                isNotice = isNoticeBody,
                isSecret = isSecretBody,
                title = titleBody,
                content = contentBody,
                tags = tagsBody,
                attachments = attachmentsMultipart
            )
            NuboResponse.Success(response.toEntity())
        } catch (e: Exception) {
            NuboResponse.Error(message = e.localizedMessage ?: "An unexpected error occurred", cause = e)
        } finally {
            withContext(Dispatchers.IO) { preparedFiles.cleanUp() }
        }
    }
}

// 비로그인 요청에는 불필요한 Bearer 접두사를 보내지 않는다.
private fun String.toAuthorizationHeader() = if (isBlank()) "" else "Bearer $this"

// 업로드 완료 여부와 관계없이 앱 캐시에 복사한 임시 파일을 정리한다.
private fun List<Upload.PreparedFile>.cleanUp() = forEach { it.cleanUp() }

internal fun hasExpectedUploadedImages(expectedCount: Int, actualCount: Int): Boolean =
    expectedCount > 0 && actualCount == expectedCount
