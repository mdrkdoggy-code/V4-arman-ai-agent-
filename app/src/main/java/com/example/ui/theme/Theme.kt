package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.stringsFor
import com.example.data.model.AppLanguage

private val ArmanDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ChampagneGoldDark,
    primaryContainer = ChampagneGoldContainer,
    onPrimaryContainer = ChampagneGoldOnContainer,
    secondary = StudioTeal,
    onSecondary = StudioTealDark,
    secondaryContainer = StudioTealContainer,
    onSecondaryContainer = StudioTealOnContainer,
    tertiary = SteelMuted,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = PearlText,
    surface = SlateSurface,
    onSurface = PearlText,
    surfaceVariant = SlateSurfaceContainer,
    onSurfaceVariant = SteelMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurfaceLow,
    surfaceContainer = SlateSurfaceContainer,
    surfaceContainerHigh = SlateSurfaceHigh,
    outline = HairlineOutline,
    outlineVariant = HairlineSubtle,
    error = CoralError,
    onError = CoralErrorDark,
    errorContainer = CoralErrorContainer,
    onErrorContainer = CoralErrorOnContainer
)

private val ArmanShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ArmanAgentTheme(
    language: AppLanguage = AppLanguage.FA,
    content: @Composable () -> Unit
) {
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = ArmanDarkColorScheme,
            typography = buildArmanTypography(language),
            shapes = ArmanShapes,
            content = content
        )
    }
}
