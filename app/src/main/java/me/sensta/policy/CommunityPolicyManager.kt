package me.sensta.policy

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import me.domain.model.auth.SeenPolicies
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 이 기기에만 남기는 약관 확인 상태.
 * 동의의 기준은 서버 기록이고, 여기 값은 서버 정보를 읽지 못했거나 기록이 없는 기존 회원과 비회원에게만 쓴다.
 */
@Singleton
class CommunityPolicyManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun isAccepted(): Boolean = preferences.getString(KEY_ACCEPTED_VERSION, "") == POLICY_VERSION

    fun accept() {
        preferences.edit().putString(KEY_ACCEPTED_VERSION, POLICY_VERSION).apply()
    }

    fun seen() = SeenPolicies(
        terms = preferences.getString(KEY_SEEN_TERMS, "").orEmpty(),
        privacy = preferences.getString(KEY_SEEN_PRIVACY, "").orEmpty()
    )

    fun saveSeen(seen: SeenPolicies) {
        preferences.edit()
            .putString(KEY_SEEN_TERMS, seen.terms)
            .putString(KEY_SEEN_PRIVACY, seen.privacy)
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "community_policy"
        const val KEY_ACCEPTED_VERSION = "accepted_version"
        const val KEY_SEEN_TERMS = "seen_terms"
        const val KEY_SEEN_PRIVACY = "seen_privacy"

        // 업로드 전에 운영 원칙을 확인했다는 표시. 서버에 남기는 약관의 날짜와는 관계없다.
        const val POLICY_VERSION = "2026-08-21"
    }
}
