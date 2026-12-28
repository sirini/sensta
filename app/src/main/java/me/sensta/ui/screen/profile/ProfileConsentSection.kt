package me.sensta.ui.screen.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import me.domain.model.auth.ConsentKind
import me.domain.model.auth.NuboConsentRecord
import me.domain.model.auth.NuboConsentState
import me.sensta.ui.consent.NEWSLETTER_DETAIL
import me.sensta.viewmodel.local.LocalConsentViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 소식 받기, 연락받을 메일, 내 동의 기록. 서버 상태를 읽지 못하면 아무것도 보여 주지 않는다. */
@Composable
fun ProfileConsentSection() {
    val consentViewModel = LocalConsentViewModel.current
    val state by consentViewModel.state
    val legal by consentViewModel.legal
    val newsletterIntro by consentViewModel.newsletterIntro
    val isSaving by consentViewModel.isSaving
    val current = state ?: return

    val showNewsletter = newsletterIntro.isNotBlank() || current.subscribed
    val showContact = legal?.mailReady == true || current.contactEmail.isNotBlank()
    if (!showNewsletter && !showContact && current.history.isEmpty()) return

    Text(
        text = "소식과 동의",
        modifier = Modifier.padding(top = 32.dp, bottom = 8.dp, start = 8.dp),
        style = MaterialTheme.typography.bodySmall
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        if (showNewsletter) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = current.subscribed,
                        enabled = !isSaving,
                        role = Role.Switch,
                        onValueChange = consentViewModel::setNewsletter
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("소식 받기")
                    if (newsletterIntro.isNotBlank()) SupportingText(newsletterIntro)
                    SupportingText(NEWSLETTER_DETAIL)
                }
                Switch(checked = current.subscribed, onCheckedChange = null, enabled = !isSaving)
            }
        }
        if (showNewsletter && showContact) SectionDivider()
        if (showContact) ContactEmail(current, canAdd = legal?.mailReady == true)
        if ((showNewsletter || showContact) && current.history.isNotEmpty()) SectionDivider()
        if (current.history.isNotEmpty()) ConsentHistory(current.history)
    }
}

@Composable
private fun ContactEmail(state: NuboConsentState, canAdd: Boolean) {
    val consentViewModel = LocalConsentViewModel.current
    val isSaving by consentViewModel.isSaving
    val pending by consentViewModel.pendingContact
    val error by consentViewModel.contactError
    var email by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(pending) { code = "" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("연락받을 메일")
        blockedMessage(state.blocked)?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        when {
            state.contactEmail.isNotBlank() -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = state.contactEmail, modifier = Modifier.weight(1f))
                    TextButton(onClick = consentViewModel::removeContact, enabled = !isSaving) {
                        Text("삭제")
                    }
                }
                SupportingText("알림과 소식을 이 주소로 보내요. 지우면 로그인 메일로 돌아가요.")
            }
            !canAdd -> Unit
            pending.isBlank() -> {
                SupportingText(
                    "알림과 소식을 로그인 메일이 아닌 다른 주소로 받고 싶을 때 적어 주세요. 로그인에는 쓰지 않아요."
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("이메일 주소") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { consentViewModel.requestContact(email) },
                    enabled = !isSaving && email.isNotBlank(),
                    modifier = Modifier.align(Alignment.End)
                ) { Text("확인 메일 받기") }
            }
            else -> {
                SupportingText("$pending 주소로 6자리 코드를 보냈어요. 10분 안에 입력해 주세요.")
                OutlinedTextField(
                    value = code,
                    onValueChange = { input -> code = input.filter(Char::isDigit).take(6) },
                    label = { Text("확인 코드") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.align(Alignment.End)) {
                    TextButton(onClick = consentViewModel::restartContact, enabled = !isSaving) {
                        Text("다른 주소 적기")
                    }
                    Button(
                        onClick = { consentViewModel.verifyContact(code) },
                        enabled = !isSaving && code.length == 6
                    ) { Text("확인") }
                }
            }
        }
        error?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun ConsentHistory(history: List<NuboConsentRecord>) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("내 동의 기록")
            Text(if (expanded) "접기" else "${history.size}건 보기")
        }
        if (expanded) {
            history.forEach { record ->
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(text = record.title(), style = MaterialTheme.typography.bodyMedium)
                    SupportingText(remember(record) { record.detail() })
                    if (record.wording.isNotBlank()) SupportingText(record.wording)
                }
            }
        }
    }
}

@Composable
private fun SupportingText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f)
    )
}

/** 메일이 닿지 않는 까닭. 되돌아온 주소의 이유는 종류가 정해져 있지 않다. */
internal fun blockedMessage(blocked: String): String? = when (blocked) {
    "" -> null
    "relay" -> "애플의 가리기 메일 주소로는 알림이 닿지 않아요. 다른 주소를 적어 주세요."
    "none" -> "메일을 받을 수 있는 주소가 없어요. 알림을 받으려면 주소를 적어 주세요."
    else -> "이 주소로 보낸 메일이 되돌아와서 더 보내지 않고 있어요. 다른 주소를 적어 주세요."
}

internal fun NuboConsentRecord.title(): String = when (kind) {
    ConsentKind.TERMS -> "이용약관 동의"
    ConsentKind.TERMS_SEEN -> "이용약관 변경 안내 확인"
    ConsentKind.PRIVACY -> "개인정보처리방침 확인"
    ConsentKind.AGE14 -> "만 14세 이상 확인"
    ConsentKind.NEWSLETTER -> if (granted) "소식 받기 동의" else "소식 받지 않음"
    else -> kind
}

private val recordTime = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm")

internal fun NuboConsentRecord.detail(): String {
    val time = Instant.ofEpochMilli(created).atZone(ZoneId.of("Asia/Seoul")).format(recordTime)
    val place = when (source) {
        "signup" -> "회원가입"
        "welcome" -> "첫 로그인"
        "notice" -> "변경 안내"
        "card" -> "소식 받기 안내"
        "profile" -> "프로필"
        "write" -> "글쓰기"
        "mail" -> "메일 속 링크"
        else -> source
    }
    return listOf(time, place, version.takeIf { it.isNotBlank() }?.let { "$it 문서" }.orEmpty())
        .filter { it.isNotBlank() }
        .joinToString(" · ")
}
