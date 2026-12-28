package me.sensta.ui.consent

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.data.env.Env
import me.sensta.viewmodel.ConsentAnswers

/** 소셜 로그인으로 막 가입한 회원에게 한 번 묻는다. 미뤄도 사진을 볼 수 있다. */
@Composable
fun WelcomeConsentDialog(
    newsletterIntro: String,
    isSaving: Boolean,
    onAgree: (ConsentAnswers) -> Unit,
    onLater: () -> Unit
) {
    var answers by remember { mutableStateOf(ConsentAnswers()) }

    AlertDialog(
        onDismissRequest = onLater,
        title = { Text("${Env.TITLE}에 오신 걸 환영해요") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("시작하기 전에 두 가지만 확인할게요.")
                ConsentFields(
                    answers = answers,
                    onChange = { answers = it },
                    askAge = true,
                    newsletterIntro = newsletterIntro,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAgree(answers) },
                enabled = !isSaving && answers.terms && answers.age14
            ) { Text("동의하고 시작하기") }
        },
        dismissButton = {
            TextButton(onClick = onLater, enabled = !isSaving) { Text("나중에") }
        }
    )
}
