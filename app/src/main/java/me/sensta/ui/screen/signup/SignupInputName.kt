package me.sensta.ui.screen.signup

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import me.sensta.ui.consent.CONSENT_REQUIRED_MESSAGE
import me.sensta.ui.consent.ConsentFields
import me.sensta.ui.theme.displayFontFamily
import me.sensta.viewmodel.ConsentAnswers
import me.sensta.viewmodel.local.LocalAuthViewModel
import me.sensta.viewmodel.local.LocalConsentViewModel
import me.sensta.viewmodel.state.SignupState

@Composable
fun SignupInputName() {
    val context = LocalContext.current
    val authViewModel = LocalAuthViewModel.current
    val name by authViewModel.name
    val invite by authViewModel.invite
    val signupStatus by authViewModel.signupStatus
    val consentViewModel = LocalConsentViewModel.current
    val newsletterIntro by consentViewModel.newsletterIntro
    var answers by remember { mutableStateOf(ConsentAnswers()) }

    LaunchedEffect(Unit) { consentViewModel.loadLegal() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "ENTER YOUR NAME",
            modifier = Modifier.padding(bottom = 16.dp),
            fontFamily = displayFontFamily
        )

        OutlinedTextField(
            value = name,
            onValueChange = { authViewModel.setName(it) },
            label = { Text(text = "이름을 입력하세요") },
            singleLine = true
        )

        if (signupStatus?.requiresInvite == true) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = invite,
                onValueChange = authViewModel::setInvite,
                label = { Text(text = "초대 코드") },
                singleLine = true
            )
        }

        ConsentFields(
            answers = answers,
            onChange = { answers = it },
            askAge = true,
            newsletterIntro = newsletterIntro,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        SignupBottomRow(onBack = { authViewModel.setSignupState(SignupState.InputPassword) }) {
            if (answers.terms && answers.age14) {
                consentViewModel.acceptOnDevice()
                authViewModel.checkValidName(consentViewModel.signupConsent(answers))
            } else {
                Toast.makeText(context, CONSENT_REQUIRED_MESSAGE, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
