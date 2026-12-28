package me.sensta.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.domain.model.auth.ConsentKind
import me.domain.model.auth.ConsentSource
import me.domain.model.auth.NuboConsentItem
import me.domain.model.auth.NuboConsentState
import me.domain.model.auth.NuboLegalVersions
import me.domain.model.auth.NuboSignupConsent
import me.domain.model.auth.PolicyNotice
import me.domain.model.auth.needsConsentToUpload
import me.domain.model.auth.needsWelcome
import me.domain.model.auth.noticeFor
import me.domain.model.auth.seenPolicies
import me.domain.repository.ContactRequestResult
import me.domain.repository.NuboConsentRepository
import me.domain.repository.NuboResponse
import me.domain.usecase.auth.GetUserInfoUseCase
import me.sensta.diagnostics.AppDiagnostics
import me.sensta.policy.CommunityPolicyManager
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class ConsentAnswers(
    val terms: Boolean = false,
    val age14: Boolean = false,
    val newsletter: Boolean = false
)

/** 약관 동의와 안내, 소식 받기, 연락받을 메일. 읽지 못해도 가입·로그인·업로드는 막지 않는다. */
@HiltViewModel
class ConsentViewModel @Inject constructor(
    private val repository: NuboConsentRepository,
    private val getUserInfoUseCase: GetUserInfoUseCase,
    private val policyManager: CommunityPolicyManager
) : ViewModel() {
    private val _legal = mutableStateOf<NuboLegalVersions?>(null)
    val legal: State<NuboLegalVersions?> get() = _legal

    private val _state = mutableStateOf<NuboConsentState?>(null)
    val state: State<NuboConsentState?> get() = _state

    private val _isSaving = mutableStateOf(false)
    val isSaving: State<Boolean> get() = _isSaving

    // 연락받을 메일로 확인 코드를 보냈으면 그 주소
    private val _pendingContact = mutableStateOf("")
    val pendingContact: State<String> get() = _pendingContact

    private val _contactError = mutableStateOf<String?>(null)
    val contactError: State<String?> get() = _contactError

    private val _message = MutableSharedFlow<String>()
    val message = _message.asSharedFlow()

    private val signedInUid = mutableStateOf(0)
    private val postponed = mutableStateOf(false)
    private val seenOnDevice = mutableStateOf(policyManager.seen())
    private val acceptedOnDevice = mutableStateOf(policyManager.isAccepted())
    private var legalLoadedAt = 0L
    private var legalJob: Job? = null
    private var stateJob: Job? = null

    /** 소식 메일을 켠 사이트에서만 값이 있다. */
    val newsletterIntro: State<String> = derivedStateOf {
        _legal.value?.takeIf { it.mailReady }?.newsletterIntro.orEmpty()
    }

    val asksNewsletter: State<Boolean> = derivedStateOf {
        newsletterIntro.value.isNotBlank() &&
            _state.value?.latest?.containsKey(ConsentKind.NEWSLETTER) != true
    }

    val asksAge: State<Boolean> = derivedStateOf { _state.value?.needsWelcome() == true }

    val showWelcome: State<Boolean> = derivedStateOf {
        _legal.value != null && _state.value?.needsWelcome() == true && !postponed.value
    }

    val uploadNeedsConsent: State<Boolean> = derivedStateOf {
        needsConsentToUpload(_legal.value, _state.value, acceptedOnDevice.value)
    }

    val policyNotice: State<PolicyNotice?> = derivedStateOf {
        val state = _state.value
        when {
            // 회원의 기록을 읽기 전에는 이미 확인한 안내를 다시 띄울 수 있으므로 기다린다.
            signedInUid.value > 0 && state == null -> null
            state?.needsWelcome() == true -> null
            else -> _legal.value?.noticeFor(state?.seenPolicies() ?: seenOnDevice.value)
        }
    }

    fun loadLegal() {
        val fresh = System.currentTimeMillis() - legalLoadedAt < LEGAL_REFRESH_MILLIS
        if (legalJob?.isActive == true || (fresh && _legal.value != null)) return
        legalJob = viewModelScope.launch {
            when (val response = repository.getLegalVersions()) {
                is NuboResponse.Success -> {
                    _legal.value = response.data
                    legalLoadedAt = System.currentTimeMillis()
                }
                is NuboResponse.Error -> AppDiagnostics.report("약관 정보", response)
                NuboResponse.Loading -> Unit
            }
        }
    }

    /** 로그인한 회원이 바뀌거나 토큰이 갱신되면 내 동의 상태를 다시 읽는다. */
    fun onSession(uid: Int, token: String) {
        val userUid = if (token.isBlank()) 0 else uid.coerceAtLeast(0)
        if (signedInUid.value != userUid) {
            stateJob?.cancel()
            _state.value = null
            postponed.value = false
            _pendingContact.value = ""
            _contactError.value = null
            signedInUid.value = userUid
        }
        if (userUid > 0) refresh()
    }

    fun refresh() {
        val owner = signedInUid.value
        if (owner < 1) return
        stateJob?.cancel()
        stateJob = viewModelScope.launch {
            val token = token().ifBlank { return@launch }
            when (val response = repository.getConsent(token)) {
                is NuboResponse.Success -> keep(owner, response.data)
                is NuboResponse.Error -> AppDiagnostics.report("동의 상태", response)
                NuboResponse.Loading -> Unit
            }
        }
    }

    /** 가입 요청에 실을 동의. 시행 중인 문서를 모르면 보내지 않고 웹이 나중에 묻게 둔다. */
    fun signupConsent(answers: ConsentAnswers): NuboSignupConsent? = _legal.value?.let { legal ->
        NuboSignupConsent(
            termsVersion = legal.terms,
            privacyVersion = legal.privacy,
            age14 = answers.age14,
            newsletter = answers.newsletter.takeIf { newsletterIntro.value.isNotBlank() }
        )
    }

    fun acceptOnDevice() {
        policyManager.accept()
        acceptedOnDevice.value = true
    }

    /** 미루면 앱을 켜 둔 동안 다시 띄우지 않고 사진을 올릴 때 다시 묻는다. */
    fun postponeWelcome() {
        postponed.value = true
    }

    fun agreeWelcome(answers: ConsentAnswers) {
        if (!answers.terms || !answers.age14) return
        viewModelScope.launch {
            val saved = saveAgreement(answers, ConsentSource.WELCOME)
            if (saved) acceptOnDevice()
            _message.emit(if (saved) SAVED else SAVE_FAILED)
        }
    }

    /** 업로드 직전의 동의를 남긴다. 기록하지 못해도 업로드는 계속하고 다음에 다시 묻는다. */
    fun agreeToUpload(answers: ConsentAnswers, onDone: () -> Unit) {
        if (_isSaving.value) return
        viewModelScope.launch {
            if (_legal.value != null && _state.value != null) {
                saveAgreement(answers, ConsentSource.WRITE)
            }
            acceptOnDevice()
            onDone()
        }
    }

    fun acknowledgePolicyNotice() {
        val notice = policyNotice.value ?: return
        if (signedInUid.value < 1) {
            val seen = seenOnDevice.value
            seenOnDevice.value = seen.copy(
                terms = notice.terms?.version ?: seen.terms,
                privacy = notice.privacy?.version ?: seen.privacy
            )
            policyManager.saveSeen(seenOnDevice.value)
            return
        }
        viewModelScope.launch {
            val items = listOfNotNull(
                notice.terms?.let { NuboConsentItem(ConsentKind.TERMS_SEEN, true, it.version) },
                notice.privacy?.let { NuboConsentItem(ConsentKind.PRIVACY, true, it.version) }
            )
            if (!save(items, ConsentSource.NOTICE)) _message.emit(SAVE_FAILED)
        }
    }

    fun setNewsletter(granted: Boolean) {
        viewModelScope.launch {
            val saved = save(
                listOf(NuboConsentItem(ConsentKind.NEWSLETTER, granted)),
                ConsentSource.PROFILE
            )
            _message.emit(
                if (saved) newsletterMessage(granted, LocalDate.now(SEOUL)) else SAVE_FAILED
            )
        }
    }

    fun requestContact(email: String) = whileSaving {
        val address = email.trim()
        _contactError.value = null
        when (repository.requestContact(token(), address)) {
            ContactRequestResult.SENT -> _pendingContact.value = address
            ContactRequestResult.LIMITED ->
                _contactError.value = "오늘은 확인 메일을 더 보낼 수 없어요. 내일 다시 시도해 주세요."
            ContactRequestResult.INVALID ->
                _contactError.value = "이 주소로는 메일을 보낼 수 없어요. 다른 주소를 적어 주세요."
            ContactRequestResult.FAILED ->
                _contactError.value = "확인 메일을 보내지 못했어요. 잠시 후 다시 시도해 주세요."
        }
    }

    fun verifyContact(code: String) = whileSaving {
        val owner = signedInUid.value
        _contactError.value = null
        when (val response = repository.verifyContact(token(), code.trim())) {
            is NuboResponse.Success -> {
                keep(owner, response.data)
                _message.emit("이제 ${_pendingContact.value} 주소로 보내 드려요")
                _pendingContact.value = ""
            }
            else -> _contactError.value = "코드가 다르거나 시간이 지났어요. 다시 확인해 주세요."
        }
    }

    fun restartContact() {
        _pendingContact.value = ""
        _contactError.value = null
    }

    fun removeContact() = whileSaving {
        val owner = signedInUid.value
        when (val response = repository.removeContact(token())) {
            is NuboResponse.Success -> {
                keep(owner, response.data)
                _message.emit("연락받을 메일을 지웠어요")
            }
            else -> _message.emit(SAVE_FAILED)
        }
    }

    private suspend fun saveAgreement(answers: ConsentAnswers, source: ConsentSource): Boolean {
        val legal = _legal.value ?: return false
        val items = buildList {
            add(NuboConsentItem(ConsentKind.TERMS, true, legal.terms))
            add(NuboConsentItem(ConsentKind.PRIVACY, true, legal.privacy))
            if (asksAge.value) add(NuboConsentItem(ConsentKind.AGE14, true))
            if (asksNewsletter.value) {
                add(NuboConsentItem(ConsentKind.NEWSLETTER, answers.newsletter))
            }
        }
        return save(items, source)
    }

    private suspend fun save(items: List<NuboConsentItem>, source: ConsentSource): Boolean {
        val owner = signedInUid.value
        if (owner < 1 || _isSaving.value) return false
        _isSaving.value = true
        try {
            return when (val response = repository.saveConsent(token(), items, source)) {
                is NuboResponse.Success -> {
                    keep(owner, response.data)
                    true
                }
                is NuboResponse.Error -> {
                    AppDiagnostics.report("동의 저장", response)
                    false
                }
                NuboResponse.Loading -> false
            }
        } finally {
            _isSaving.value = false
        }
    }

    private fun whileSaving(block: suspend () -> Unit) {
        if (_isSaving.value || signedInUid.value < 1) return
        _isSaving.value = true
        viewModelScope.launch {
            try {
                block()
            } finally {
                _isSaving.value = false
            }
        }
    }

    // 로그아웃하거나 회원이 바뀐 뒤 늦게 온 응답은 버린다.
    private fun keep(owner: Int, state: NuboConsentState) {
        if (signedInUid.value == owner) _state.value = state
    }

    private suspend fun token(): String = getUserInfoUseCase().first().token

    private companion object {
        const val LEGAL_REFRESH_MILLIS = 60 * 60 * 1000L
        const val SAVED = "확인했어요. 기록은 내 정보에서 볼 수 있어요."
        const val SAVE_FAILED = "저장하지 못했어요. 잠시 후 다시 시도해 주세요."
        val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
    }
}

private val monthDay = DateTimeFormatter.ofPattern("M월 d일")

internal fun LocalDate.toMonthDay(): String = format(monthDay)

internal fun newsletterMessage(granted: Boolean, today: LocalDate): String =
    if (granted) {
        "${today.toMonthDay()}, 소식 받기를 시작했어요"
    } else {
        "${today.toMonthDay()}, 소식을 보내지 않기로 했어요"
    }
