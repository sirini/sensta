package me.sensta.viewmodel.uievent

// ReactionViewModel UI 이벤트용 인터페이스
sealed interface ReactionUiEvent {
    data object LoginRequired : ReactionUiEvent
    data class Failed(val message: String) : ReactionUiEvent
}
