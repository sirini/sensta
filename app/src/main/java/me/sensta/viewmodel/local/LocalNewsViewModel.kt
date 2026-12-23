package me.sensta.viewmodel.local

import androidx.compose.runtime.staticCompositionLocalOf
import me.sensta.viewmodel.NewsViewModel

val LocalNewsViewModel = staticCompositionLocalOf<NewsViewModel> {
    error("No NewsViewModel provided")
}
