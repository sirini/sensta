package me.domain.usecase.auth

import kotlinx.coroutines.flow.flow
import me.domain.model.auth.NuboSignupConsent
import me.domain.repository.NuboAuthRepository
import javax.inject.Inject

// 회원가입 하기
class SignUpUseCase @Inject constructor(
    private val repository: NuboAuthRepository
) {
    operator fun invoke(
        id: String,
        password: String,
        name: String,
        invite: String,
        consent: NuboSignupConsent?
    ) = flow { emit(repository.signUp(id, password, name, invite, consent)) }
}
