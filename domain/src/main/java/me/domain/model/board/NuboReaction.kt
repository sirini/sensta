package me.domain.model.board

// 웹과 같은 순서로 보여 주는 리액션 20종. key는 GOAPI가 주고받는 식별자다.
enum class NuboReaction(val key: String, val emoji: String, val label: String) {
    LIKE("like", "❤️", "좋아요"),
    THUMBSUP("thumbsup", "👍", "공감해요"),
    LOVE("love", "😍", "반했어요"),
    LAUGH("laugh", "😂", "웃겨요"),
    WOW("wow", "😮", "놀라워요"),
    CLAP("clap", "👏", "잘했어요"),
    CELEBRATE("celebrate", "🎉", "축하해요"),
    FIRE("fire", "🔥", "멋져요"),
    PERFECT("perfect", "💯", "완벽해요"),
    BEST("best", "🙌", "최고"),
    SUPPORT("support", "🫂", "응원해요"),
    THANKS("thanks", "🙏", "고마워요"),
    COFFEE("coffee", "☕", "수고했어요"),
    IDEA("idea", "💡", "유익해요"),
    CAMERA("camera", "📸", "잘 찍었어요"),
    ROCKET("rocket", "🚀", "기대돼요"),
    EYES("eyes", "👀", "주목해요"),
    HMM("hmm", "🤔", "글쎄요"),
    SAD("sad", "😢", "슬퍼요"),
    FACEPALM("facepalm", "🤦", "아차");

    companion object {
        fun fromKey(key: String?): NuboReaction? = entries.firstOrNull { it.key == key }
    }
}

/** 종류별 개수와 내가 남긴 리액션. 한 사람은 한 대상에 하나만 남길 수 있다. */
data class NuboReactionState(
    val counts: Map<NuboReaction, Int> = emptyMap(),
    val mine: NuboReaction? = null
) {
    val total: Int get() = counts.values.sum()

    fun count(reaction: NuboReaction): Int = counts[reaction] ?: 0

    /** 화면에 칩으로 보일 종류. 누가 남겼거나 내가 고른 것만 정해진 순서로 돌려준다. */
    val present: List<NuboReaction>
        get() = NuboReaction.entries.filter { count(it) > 0 || it == mine }

    /** 내 리액션을 next로 바꾼 상태. null이면 취소한다. */
    fun transitionTo(next: NuboReaction?): NuboReactionState {
        if (next == mine) return this
        val changed = counts.toMutableMap()
        mine?.let { changed[it] = (count(it) - 1).coerceAtLeast(0) }
        next?.let { changed[it] = count(it) + 1 }
        return NuboReactionState(counts = changed.filterValues { it > 0 }, mine = next)
    }
}

data class NuboSetReactionParam(
    val board: NuboBoard,
    val targetUid: Int,
    val reaction: NuboReaction?,
    val token: String
)
