package me.sensta.util

import me.domain.model.home.NotificationType

// 보낸 사람이 본인이라 이름을 붙이지 않는 알림
private val ownTexts = mapOf(
    NotificationType.NOTI_DEAL_CLOSED to "여러 회원이 알려 주어 내 구매 글을 종료로 바꿨습니다",
    NotificationType.NOTI_DEAL_POPULAR to "내 구매 정보가 추천을 받아 포인트를 받았습니다",
    NotificationType.NOTI_LEVEL_UP to "레벨이 올랐습니다",
    NotificationType.NOTI_REMINDER to "다시 보기로 한 글을 볼 시간입니다",
    NotificationType.NOTI_SPOTLIGHT to "내 글이 첫 화면에 다시 소개됐습니다",
    NotificationType.NOTI_STICKER_REVIEWED to "올린 이모티콘의 검토가 끝났습니다"
)

private val actionTexts = mapOf(
    NotificationType.NOTI_LIKE_POST to "내 게시글을 좋아합니다",
    NotificationType.NOTI_LIKE_COMMENT to "내 댓글을 좋아합니다",
    NotificationType.NOTI_LEAVE_COMMENT to "내 게시글에 댓글을 남겼습니다",
    NotificationType.NOTI_REPLY_COMMENT to "내 댓글에 답글을 남겼습니다",
    NotificationType.NOTI_CHAT_MESSAGE to "나에게 메시지를 보냈습니다",
    NotificationType.NOTI_TRADE_PRICE to "찜한 상품의 가격을 내렸습니다",
    NotificationType.NOTI_TRADE_STATUS to "찜한 상품의 거래 상태를 바꿨습니다",
    NotificationType.NOTI_TRADE_REQUEST to "거래 완료 확인을 요청했습니다",
    NotificationType.NOTI_TRADE_CONFIRMED to "거래 완료를 확인했습니다",
    NotificationType.NOTI_TRADE_REVIEW to "거래 후기를 남겼습니다",
    NotificationType.NOTI_DEAL_REPORT to "내 구매 정보가 끝난 것 같다고 알려 주었습니다",
    NotificationType.NOTI_KEYWORD to "관심 키워드가 들어간 글을 올렸습니다"
)

/** 알림 한 줄. 앱보다 서버가 먼저 새 종류를 보낼 수 있으므로 모르는 종류를 메시지로 단정하지 않는다. */
fun notificationText(senderName: String, type: Int): String =
    ownTexts[type]
        ?: actionTexts[type]?.let { "${senderName}님이 $it" }
        ?: "새 알림이 있습니다"
