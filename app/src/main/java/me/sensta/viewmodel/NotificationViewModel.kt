package me.sensta.viewmodel

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.domain.model.home.NotificationType
import me.domain.model.home.NuboNotification
import me.domain.repository.NuboResponse
import me.domain.repository.handle
import me.domain.usecase.auth.GetUserInfoUseCase
import me.domain.usecase.home.CheckAllNotificationUseCase
import me.domain.usecase.home.CheckNotificationUseCase
import me.domain.usecase.home.GetNotificationUseCase
import me.sensta.viewmodel.uievent.NotificationUiEvent
import me.sensta.push.PushEventBus
import javax.inject.Inject

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val getNotificationUseCase: GetNotificationUseCase,
    private val getUserInfoUseCase: GetUserInfoUseCase,
    private val checkNotificationUseCase: CheckNotificationUseCase,
    private val checkAllNotificationUseCase: CheckAllNotificationUseCase,
    private val pushEventBus: PushEventBus
) : ViewModel() {
    private val _notifications = mutableStateOf<NuboResponse<List<NuboNotification>>>(
        NuboResponse.Loading
    )
    val notifications: State<NuboResponse<List<NuboNotification>>> get() = _notifications

    private val _hasUncheckedNotification = mutableStateOf(false)
    val hasUncheckedNotification: State<Boolean> get() = _hasUncheckedNotification

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> get() = _isLoading

    private val _uiEvent = MutableSharedFlow<NotificationUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    init {
        loadNotifications()
        viewModelScope.launch {
            pushEventBus.events.collect { loadNotifications() }
        }
    }

    // 알림 가져오기 헬퍼 함수
    suspend fun getNotification(token: String, limit: Int) =
        getNotificationUseCase(token, limit).first()

    // 사용자에게 온 알림 목록 가져오기
    fun loadNotifications() {
        _isLoading.value = true
        viewModelScope.launch {
            val token = getUserInfoUseCase().first().token
            if (token.isEmpty()) {
                _notifications.value = NuboResponse.Success(emptyList())
                _hasUncheckedNotification.value = false
                _isLoading.value = false
                return@launch
            }

            _notifications.value = getNotification(token, 20)
            _notifications.value.handle { resp ->
                _hasUncheckedNotification.value = resp.count { !it.checked } > 0
                _uiEvent.emit(NotificationUiEvent.NotificationListUpdated)
            }
            _isLoading.value = false
        }
    }

    // 알림 종류에 맞는 아이콘
    fun notificationIcon(type: Int): ImageVector = when (type) {
        NotificationType.NOTI_LIKE_POST -> Icons.Default.Favorite
        NotificationType.NOTI_LIKE_COMMENT -> Icons.Default.FavoriteBorder
        NotificationType.NOTI_LEAVE_COMMENT -> Icons.AutoMirrored.Default.Comment
        NotificationType.NOTI_REPLY_COMMENT -> Icons.Default.AddComment
        NotificationType.NOTI_CHAT_MESSAGE -> Icons.Default.ChatBubbleOutline
        else -> Icons.Default.Notifications
    }

    // 개별 알림 확인 처리하기
    fun checkNotification(notiUid: Int) {
        viewModelScope.launch {
            val token = getUserInfoUseCase().first().token
            if (token.isEmpty()) return@launch

            checkNotificationUseCase(token, notiUid).collect {
                it.handle {
                    loadNotifications()
                }
            }
        }
    }

    // 전체 알림 확인 처리하기
    fun checkAllNotifications() {
        viewModelScope.launch {
            val token = getUserInfoUseCase().first().token
            if (token.isEmpty()) return@launch

            checkAllNotificationUseCase(token).collect {
                it.handle {
                    loadNotifications()
                    _uiEvent.emit(NotificationUiEvent.AllNotificationsChecked)
                }
            }
        }
    }
}
