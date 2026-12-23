package me.sensta.viewmodel.local

import androidx.compose.runtime.staticCompositionLocalOf
import me.sensta.viewmodel.ReactionViewModel

val LocalReactionViewModel = staticCompositionLocalOf<ReactionViewModel> {
    error("No ReactionViewModel provided")
}
