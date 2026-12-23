package me.sensta.util

import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object CustomTime {
    val fullDate = DateTimeFormatter.ofPattern("yy년 MM월 dd일 HH시 mm분")
    val simpleDate = DateTimeFormatter.ofPattern("yy년 MM월 dd일")
    val commentDate = DateTimeFormatter.ofPattern("yy/MM/dd HH:mm")
}

/** 하루가 안 지났으면 경과 시간, 일주일까지는 며칠 전, 그 뒤에는 날짜로 보여 준다. */
fun LocalDateTime.toRelativeTime(
    now: LocalDateTime = LocalDateTime.now(ZoneId.of("Asia/Seoul"))
): String {
    val elapsed = Duration.between(this, now)
    return when {
        elapsed.toMinutes() < 1 -> "방금 전"
        elapsed.toHours() < 1 -> "${elapsed.toMinutes()}분 전"
        elapsed.toDays() < 1 -> "${elapsed.toHours()}시간 전"
        elapsed.toDays() < 7 -> "${elapsed.toDays()}일 전"
        else -> format(CustomTime.simpleDate)
    }
}

fun CustomTime.now(): LocalDateTime {
    return ZonedDateTime.of(LocalDateTime.now(), ZoneId.of("Asia/Seoul")).toLocalDateTime()
}
