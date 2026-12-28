package me.sensta.ui.consent

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import me.domain.model.auth.PolicyNotice
import me.sensta.viewmodel.toMonthDay
import java.time.LocalDate

/** 약관 변경 안내. 사진 감상을 가리지 않게 화면 위에 겹치지 않고 목록 위에 자리를 차지한다. */
@Composable
fun PolicyNoticeCard(
    notice: PolicyNotice,
    isSaving: Boolean,
    onAcknowledge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = notice.title(), style = MaterialTheme.typography.titleMedium)
            Text(
                text = notice.schedule(),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            notice.documents.map { it.notice }.filter { it.isNotBlank() }.forEach {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            FlowRow {
                notice.terms?.let {
                    TextButton(onClick = { context.openPolicy("terms", it.version) }) {
                        Text("이용약관 보기")
                    }
                }
                notice.privacy?.let {
                    TextButton(onClick = { context.openPolicy("privacy", it.version) }) {
                        Text("개인정보처리방침 보기")
                    }
                }
            }
            Button(
                onClick = onAcknowledge,
                enabled = !isSaving,
                modifier = Modifier.align(Alignment.End)
            ) { Text("확인했어요") }
        }
    }
}

internal fun PolicyNotice.title(): String = when {
    documents.size > 1 && started -> "약관과 개인정보처리방침이 조금 바뀌었어요"
    documents.size > 1 -> "약관과 개인정보처리방침이 조금 바뀌어요"
    terms != null -> "이용약관: 바뀐 내용이 있어요"
    else -> "개인정보처리방침: 바뀐 내용이 있어요"
}

internal fun PolicyNotice.schedule(): String {
    val date = runCatching { LocalDate.parse(effective).toMonthDay() }.getOrDefault(effective)
    return if (started) "${date}부터 적용하고 있어요." else "${date}부터 적용해요."
}
