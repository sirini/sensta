package me.domain.model.board

// 앱이 다루는 NUBO 게시판. 게시글 번호는 게시판 사이에서 겹치지 않는다.
enum class NuboBoard(val id: String, val uid: Int) {
    PHOTO(id = "photo", uid = 2),
    NEWS(id = "news", uid = 3)
}
