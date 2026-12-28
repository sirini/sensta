package me.sensta.ui.consent

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import me.data.env.Env
import me.sensta.viewmodel.ConsentAnswers

const val CONSENT_REQUIRED_MESSAGE = "이용약관 동의와 만 14세 이상 확인이 필요해요"

/** 가입, 첫 로그인, 업로드에서 함께 쓰는 동의 항목. 방침은 동의가 아니라 안내이므로 링크만 둔다. */
@Composable
fun ConsentFields(
    answers: ConsentAnswers,
    onChange: (ConsentAnswers) -> Unit,
    askAge: Boolean,
    newsletterIntro: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxWidth()) {
        ConsentCheck(
            text = "이용약관에 동의합니다 (필수)",
            checked = answers.terms,
            onCheckedChange = { onChange(answers.copy(terms = it)) }
        )
        if (askAge) {
            ConsentCheck(
                text = "만 14세 이상입니다 (필수)",
                checked = answers.age14,
                onCheckedChange = { onChange(answers.copy(age14 = it)) }
            )
        }
        if (newsletterIntro.isNotBlank()) {
            ConsentCheck(
                text = "$newsletterIntro (선택)",
                detail = NEWSLETTER_DETAIL,
                checked = answers.newsletter,
                onCheckedChange = { onChange(answers.copy(newsletter = it)) }
            )
        }
        Text(
            text = "개인정보를 어떻게 다루는지는 개인정보처리방침에 적어 두었어요.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            TextButton(onClick = { context.openPolicy("terms") }) { Text("이용약관 보기") }
            TextButton(onClick = { context.openPolicy("privacy") }) { Text("개인정보처리방침 보기") }
        }
    }
}

@Composable
private fun ConsentCheck(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    detail: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Column {
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
            detail?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

internal const val NEWSLETTER_DETAIL =
    "새 소식, 행사, 이벤트를 이메일로 보내 드려요. 광고가 담길 수 있고, 언제든 그만 받을 수 있어요."

internal fun Context.openPolicy(document: String, version: String? = null) {
    val query = version?.let { "?version=$it" }.orEmpty()
    startActivity(Intent(Intent.ACTION_VIEW, "${Env.DOMAIN}/$document$query".toUri()))
}
