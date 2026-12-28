package me.domain.model.home

import me.domain.model.common.NuboWriter
import java.time.LocalDateTime

// 알림 내역 응답 엔티티
data class NuboNotification(
    val uid: Int,
    val fromUser: NuboWriter,
    val type: Int,
    val id: String,
    val boardType: Int,
    val postUid: Int,
    val checked: Boolean,
    val timestamp: LocalDateTime
)

// 알림 타입 변환
object NotificationType {
    const val NOTI_LIKE_POST = 0
    const val NOTI_LIKE_COMMENT = 1
    const val NOTI_LEAVE_COMMENT = 2
    const val NOTI_REPLY_COMMENT = 3
    const val NOTI_CHAT_MESSAGE = 4
    const val NOTI_TRADE_PRICE = 5
    const val NOTI_TRADE_STATUS = 6
    const val NOTI_TRADE_REQUEST = 7
    const val NOTI_TRADE_CONFIRMED = 8
    const val NOTI_TRADE_REVIEW = 9
    const val NOTI_DEAL_REPORT = 10
    const val NOTI_DEAL_CLOSED = 11
    const val NOTI_DEAL_POPULAR = 12
    const val NOTI_KEYWORD = 13
    const val NOTI_LEVEL_UP = 14
    const val NOTI_REMINDER = 15
    const val NOTI_SPOTLIGHT = 16
    const val NOTI_STICKER_REVIEWED = 17
}
