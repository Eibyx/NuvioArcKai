package com.nuvio.tv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import androidx.tv.material3.lightColorScheme
import com.nuvio.tv.core.fonts.OwnFontStore
import com.nuvio.tv.domain.model.AppFont
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.CustomThemeColors
import com.nuvio.tv.ui.kai.KaiAppearance
import com.nuvio.tv.domain.model.SettingsUiStyle

data class NuvioExtendedColors(
    val backgroundElevated: Color,
    val backgroundCard: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val focusRing: Color,
    val focusBackground: Color,
    val rating: Color
)

val LocalNuvioColors = staticCompositionLocalOf {
    NuvioColorScheme(ThemeColors.Ocean)
}

val LocalNuvioExtendedColors = staticCompositionLocalOf {
    NuvioExtendedColors(
        backgroundElevated = Color(0xFF1A1A1A),
        backgroundCard = Color(0xFF242424),
        textSecondary = Color(0xFFB3B3B3),
        textTertiary = Color(0xFF808080),
        focusRing = ThemeColors.Ocean.focusRing,
        focusBackground = ThemeColors.Ocean.focusBackground,
        rating = Color(0xFFFFD700)
    )
}

val LocalNuvioTextStyles = staticCompositionLocalOf { NuvioTextStyles }

val LocalAppTheme = staticCompositionLocalOf { AppTheme.NUVIO }

val LocalThemePalette = staticCompositionLocalOf { ThemeColors.Nuvio }

private val LocalDarkPalette = staticCompositionLocalOf { ThemeColors.Nuvio }

val LocalSettingsUiStyle = staticCompositionLocalOf { SettingsUiStyle.CLASSIC }

val LocalNuvioFocusRingStyle = staticCompositionLocalOf {
    createFocusRingStyle(ThemeColors.Ocean)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NuvioTheme(
    appTheme: AppTheme = AppTheme.WHITE,
    appFont: AppFont = AppFont.INTER,
    amoledMode: Boolean = false,
    amoledSurfacesMode: Boolean = false,
    settingsUiStyle: SettingsUiStyle = SettingsUiStyle.CLASSIC,
    customThemeColors: CustomThemeColors = CustomThemeColors.Default,
    lightMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkPalette = remember(appTheme, customThemeColors) {
        ThemeColors.getColorPalette(appTheme, customThemeColors)
    }
    val ownFont = rememberOwnFont()
    val typography = remember(appFont, ownFont) { buildNuvioTypography(ownFont ?: getFontFamily(appFont)) }
    CompositionLocalProvider(
        LocalAppTheme provides appTheme,
        LocalDarkPalette provides darkPalette,
        LocalSettingsUiStyle provides settingsUiStyle
    ) {
        ThemedColors(
            palette = if (lightMode) remember(darkPalette) { darkPalette.toLight() } else darkPalette,
            typography = typography,
            amoledMode = amoledMode && !lightMode,
            amoledSurfacesMode = amoledSurfacesMode && !lightMode,
            isLight = lightMode,
            content = content
        )
    }
}

/** The font the user brought, or null while the app uses one of its own. */
@Composable
private fun rememberOwnFont(): FontFamily? {
    val family = KaiAppearance.ownFont ?: return null
    val store = OwnFontStore.get(LocalContext.current)
    val files by store.files.collectAsState()
    return remember(family, files) { store.fontFamily(family) }
}

/**
 * The same theme with see-through surfaces, for the screens that lie on the colours of an artwork:
 * their cards, rows and fields become sheets of glass, and none of them paints its own background.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NuvioGlassTheme(content: @Composable () -> Unit) {
    val palette = NuvioTheme.palette
    val light = NuvioTheme.colors.isLight
    val cards = KaiAppearance.cards
    if (palette.background == Color.Transparent) {
        content()
        return
    }
    ThemedColors(
        palette = remember(palette, light, cards) { palette.toGlass(light, cards) },
        typography = MaterialTheme.typography,
        amoledMode = false,
        amoledSurfacesMode = false,
        isLight = light,
        content = content
    )
}

/** The same theme on dark, whatever the app shows: what sits on top of a video. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NuvioDarkTheme(content: @Composable () -> Unit) {
    if (!NuvioTheme.colors.isLight && NuvioTheme.palette.background != Color.Transparent) {
        content()
        return
    }
    ThemedColors(
        palette = LocalDarkPalette.current,
        typography = MaterialTheme.typography,
        amoledMode = false,
        amoledSurfacesMode = false,
        isLight = false,
        content = content
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ThemedColors(
    palette: ThemeColorPalette,
    typography: Typography,
    amoledMode: Boolean,
    amoledSurfacesMode: Boolean,
    isLight: Boolean,
    content: @Composable () -> Unit
) {
    val focusRingStyle = remember(palette) { createFocusRingStyle(palette) }
    val colorScheme = remember(palette, amoledMode, amoledSurfacesMode, isLight) {
        NuvioColorScheme(
            palette = palette,
            amoledMode = amoledMode,
            amoledSurfacesMode = amoledSurfacesMode,
            isLight = isLight
        )
    }
    val textStyles = remember(typography) { buildNuvioTextStyles(typography) }

    val materialColorScheme = remember(colorScheme) {
        if (isLight) {
            lightColorScheme(
                primary = colorScheme.Primary,
                onPrimary = colorScheme.OnPrimary,
                secondary = colorScheme.Secondary,
                onSecondary = colorScheme.OnSecondary,
                background = colorScheme.Background,
                surface = colorScheme.Surface,
                surfaceVariant = colorScheme.SurfaceVariant,
                onBackground = colorScheme.TextPrimary,
                onSurface = colorScheme.TextPrimary,
                onSurfaceVariant = colorScheme.TextSecondary,
                error = colorScheme.Error
            )
        } else {
            darkColorScheme(
                primary = colorScheme.Primary,
                onPrimary = colorScheme.OnPrimary,
                secondary = colorScheme.Secondary,
                onSecondary = colorScheme.OnSecondary,
                background = colorScheme.Background,
                surface = colorScheme.Surface,
                surfaceVariant = colorScheme.SurfaceVariant,
                onBackground = colorScheme.TextPrimary,
                onSurface = colorScheme.TextPrimary,
                onSurfaceVariant = colorScheme.TextSecondary,
                error = colorScheme.Error
            )
        }
    }

    val extendedColors = NuvioExtendedColors(
        backgroundElevated = colorScheme.BackgroundElevated,
        backgroundCard = colorScheme.BackgroundCard,
        textSecondary = colorScheme.TextSecondary,
        textTertiary = colorScheme.TextTertiary,
        focusRing = colorScheme.FocusRing,
        focusBackground = colorScheme.FocusBackground,
        rating = colorScheme.Rating
    )

    CompositionLocalProvider(
        LocalNuvioColors provides colorScheme,
        LocalNuvioExtendedColors provides extendedColors,
        LocalNuvioTextStyles provides textStyles,
        LocalThemePalette provides palette,
        LocalNuvioFocusRingStyle provides focusRingStyle
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = typography,
            content = content
        )
    }
}

object NuvioTheme {
    val palette: ThemeColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalThemePalette.current

    val colors: NuvioColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalNuvioColors.current

    val extendedColors: NuvioExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalNuvioExtendedColors.current

    val textStyles: NuvioTextStyleTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalNuvioTextStyles.current

    val spacing: NuvioSpacingTokens
        get() = NuvioSpacing.tokens

    val radii: NuvioRadiusTokens
        get() = NuvioRadii.tokens

    val shapes: NuvioShapeTokens
        get() = NuvioShapes.tokens

    val sizes: NuvioSizeTokens
        get() = NuvioSizes.tokens

    val strokes: NuvioStrokeTokens
        get() = NuvioStrokes.tokens

    val elevations: NuvioElevationTokens
        get() = NuvioElevations.tokens

    val effects: NuvioEffectTokens
        get() = NuvioEffects.tokens

    val motion: NuvioMotionTokens
        get() = NuvioMotion.tokens

    val focus: NuvioFocusTokens
        get() = NuvioFocus.tokens

    val focusRing: NuvioFocusRingStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalNuvioFocusRingStyle.current

    val layout: NuvioLayoutTokens
        get() = NuvioLayout.tokens

    val media: NuvioMediaTokens
        get() = NuvioMedia.tokens

    val components: NuvioComponentTokens
        get() = NuvioComponents.tokens

    val currentTheme: AppTheme
        @Composable
        @ReadOnlyComposable
        get() = LocalAppTheme.current

    val settingsUiStyle: SettingsUiStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalSettingsUiStyle.current
}
