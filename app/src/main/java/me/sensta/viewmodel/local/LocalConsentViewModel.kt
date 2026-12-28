package me.sensta.viewmodel.local

import androidx.compose.runtime.staticCompositionLocalOf
import me.sensta.viewmodel.ConsentViewModel

val LocalConsentViewModel = staticCompositionLocalOf<ConsentViewModel> {
    error("No consentViewModel provided")
}
