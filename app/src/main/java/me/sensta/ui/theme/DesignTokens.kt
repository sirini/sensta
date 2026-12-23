package me.sensta.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// sensta.me의 전시(Exhibit) 스킨과 같은 무채색 벽이다. 사진의 색을 왜곡하지 않도록 유채색은
// 리액션과 새 알림을 뜻하는 dot 하나만 쓴다.
internal val NuboLightColorScheme = lightColorScheme(
    primary = Color(0xFF262626),
    onPrimary = Color(0xFFF5F5F5),
    primaryContainer = Color(0xFFBEBEBE),
    onPrimaryContainer = Color(0xFF1F1F1F),
    secondary = Color(0xFF474747),
    onSecondary = Color(0xFFF5F5F5),
    secondaryContainer = Color(0xFFBEBEBE),
    onSecondaryContainer = Color(0xFF1F1F1F),
    tertiary = Color(0xFF595959),
    onTertiary = Color(0xFFF7F7F7),
    tertiaryContainer = Color(0xFFBDBDBD),
    onTertiaryContainer = Color(0xFF1F1F1F),
    error = Color(0xFFA3121F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF3D3D5),
    onErrorContainer = Color(0xFF410006),
    background = Color(0xFFCCCCCC),
    onBackground = Color(0xFF1F1F1F),
    surface = Color(0xFFCCCCCC),
    onSurface = Color(0xFF1F1F1F),
    surfaceVariant = Color(0xFFB8B8B8),
    onSurfaceVariant = Color(0xFF474747),
    outline = Color(0xFF7A7A7A),
    outlineVariant = Color(0xFFADADAD),
    inverseSurface = Color(0xFF303030),
    inverseOnSurface = Color(0xFFEDEDED),
    inversePrimary = Color(0xFFEDEDED),
    surfaceContainerLowest = Color(0xFFF7F7F7),
    surfaceContainerLow = Color(0xFFDADADA),
    surfaceContainer = Color(0xFFD6D6D6),
    surfaceContainerHigh = Color(0xFFF2F2F2),
    surfaceContainerHighest = Color(0xFFC2C2C2)
)

internal val NuboDarkColorScheme = darkColorScheme(
    primary = Color(0xFFEDEDED),
    onPrimary = Color(0xFF262626),
    primaryContainer = Color(0xFF4B4B4B),
    onPrimaryContainer = Color(0xFFEDEDED),
    secondary = Color(0xFFBABABA),
    onSecondary = Color(0xFF262626),
    secondaryContainer = Color(0xFF545454),
    onSecondaryContainer = Color(0xFFEDEDED),
    tertiary = Color(0xFFC4C4C4),
    onTertiary = Color(0xFF262626),
    tertiaryContainer = Color(0xFF4B4B4B),
    onTertiaryContainer = Color(0xFFEDEDED),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF7A1620),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF303030),
    onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF303030),
    onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF3F3F3F),
    onSurfaceVariant = Color(0xFFBABABA),
    outline = Color(0xFF8A8A8A),
    outlineVariant = Color(0xFF545454),
    inverseSurface = Color(0xFFEDEDED),
    inverseOnSurface = Color(0xFF262626),
    inversePrimary = Color(0xFF262626),
    surfaceContainerLowest = Color(0xFF454545),
    surfaceContainerLow = Color(0xFF3B3B3B),
    surfaceContainer = Color(0xFF383838),
    surfaceContainerHigh = Color(0xFF3F3F3F),
    surfaceContainerHighest = Color(0xFF484848)
)

internal val SenstaShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

@Immutable
data class SenstaExtendedColors(
    val media: Color,
    val onMedia: Color,
    val success: Color,
    val warning: Color,
    val dot: Color,
    // 작품 설명표. 벽보다 밝은 종이 한 장처럼 보인다.
    val placard: Color,
    val onPlacard: Color
)

internal val SenstaLightExtendedColors = SenstaExtendedColors(
    media = Color(0xFF131416),
    onMedia = Color(0xFFF4F4F4),
    success = Color(0xFF256B49),
    warning = Color(0xFF7D4D08),
    dot = Color(0xFFC8102E),
    placard = Color(0xFFF7F7F7),
    onPlacard = Color(0xFF222222)
)

internal val SenstaDarkExtendedColors = SenstaExtendedColors(
    media = Color(0xFF0F1012),
    onMedia = Color(0xFFF4F4F4),
    success = Color(0xFF64B88A),
    warning = Color(0xFFE0AE55),
    dot = Color(0xFFEC4A5F),
    placard = Color(0xFF454545),
    onPlacard = Color(0xFFF2F2F2)
)

internal val LocalSenstaExtendedColors = staticCompositionLocalOf { SenstaLightExtendedColors }
