@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.core.util.tr
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Process
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.LocaleCache
import com.nuvio.tv.R
import com.nuvio.tv.core.artwork.FanartKeyStore
import com.nuvio.tv.domain.model.AppIconOption
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.CustomThemeColors
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.kai.ArtColors
import com.nuvio.tv.ui.kai.KaiAppearance
import com.nuvio.tv.ui.kai.KaiArtwork
import com.nuvio.tv.ui.kai.KaiBackdropStyle
import com.nuvio.tv.ui.kai.KaiCardStyle
import com.nuvio.tv.ui.kai.KaiGlass
import com.nuvio.tv.ui.kai.KaiHeading
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiTextField
import com.nuvio.tv.ui.kai.KaiThemeMode
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiSolid
import com.nuvio.tv.ui.kai.lit
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.ThemeColors
import com.nuvio.tv.ui.theme.accentBrush
import com.nuvio.tv.ui.theme.getFontFamily
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun ThemeSettingsScreen(
    viewModel: ThemeSettingsViewModel = hiltViewModel(),
    onBackPress: () -> Unit
) {
    BackHandler { onBackPress() }

    SettingsStandaloneScaffold(
        title = tr("Apariencia", "Appearance"),
        subtitle = ""
    ) {
        ThemeSettingsContent(viewModel = viewModel)
    }
}

@Composable
fun ThemeSettingsContent(
    viewModel: ThemeSettingsViewModel = hiltViewModel(),
    initialFocusRequester: FocusRequester? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appIconState by viewModel.appIconState.collectAsStateWithLifecycle()
    var showFontDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAppIconDialog by remember { mutableStateOf(false) }
    var showCustomThemeDialog by remember(uiState.customThemeGradientEnabled) { mutableStateOf(false) }
    var restoreCustomThemeFocus by remember { mutableStateOf(false) }
    var appIconConfirmation by remember { mutableStateOf<AppIconOption?>(null) }
    var pendingLanguageRestart by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val strLanguageSystem = stringResource(R.string.appearance_language_system)
    val supportedLocales = remember(strLanguageSystem) {
        val tags = listOf(
            "en", "ru", "ar", "bg", "bs", "da", "de", "el", "es", "es-419", "hu", "fr", "in", "it",
            "no", "pl", "pt-PT", "pt-BR", "tr", "uk", "cs", "sk", "sl", "sq", "sr-Latn", "sv", "ta", "ro", "ja",
            "nl", "vi", "hi", "lt", "he", "zh-CN", "zh-TW", "bn", "hr"
        )
        listOf(null to strLanguageSystem) + tags.map { tag ->
            val locale = Locale.forLanguageTag(tag)
            tag to locale.getDisplayName(locale).replaceFirstChar { it.uppercase() }
        }.sortedBy { it.second }
    }
    var selectedTag by remember {
        mutableStateOf(
            context.getSharedPreferences("app_locale", android.content.Context.MODE_PRIVATE)
                .getString("locale_tag", null)?.takeIf { it.isNotEmpty() }
        )
    }
    val currentLocaleName = supportedLocales.firstOrNull { it.first == selectedTag }?.second ?: stringResource(R.string.appearance_language_system)
    val strRestartHint = stringResource(R.string.appearance_language_restart_hint)

    LaunchedEffect(pendingLanguageRestart, showLanguageDialog) {
        if (pendingLanguageRestart && !showLanguageDialog) {
            // Let the dialog window detach before recreating the Activity to avoid focus/window ANRs.
            delay(150)
            context.findActivity()?.recreate()
                ?: Toast.makeText(context, strRestartHint, Toast.LENGTH_LONG).show()
            pendingLanguageRestart = false
        }
    }

    val modeRequesters = remember { KaiThemeMode.entries.associateWith { FocusRequester() } }
    val backdropRequesters = remember { KaiBackdropStyle.entries.associateWith { FocusRequester() } }
    val cardRequesters = remember { KaiCardStyle.entries.associateWith { FocusRequester() } }
    val customThemeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(showCustomThemeDialog) {
        if (!showCustomThemeDialog && restoreCustomThemeFocus) {
            restoreCustomThemeFocus = false
            customThemeFocusRequester.requestFocusAfterFrames()
        }
    }

    SettingsScroll(
        title = tr("Apariencia", "Appearance"),
        explanation = tr("Los colores, el fondo y la letra de toda la app. Lo que elijas se ve al instante.", "The colors, background and font of the whole app. What you choose shows right away.")
    ) {
        SettingsBlockTitle(tr("Tema", "Theme"))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier)
                .settingsOptionRow(modeRequesters.getValue(KaiAppearance.mode)),
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            KaiThemeMode.entries.forEach { mode ->
                ThemeModeCard(
                    mode = mode,
                    selected = KaiAppearance.mode == mode,
                    onClick = { KaiAppearance.chooseMode(mode) },
                    modifier = Modifier.weight(1f).focusRequester(modeRequesters.getValue(mode))
                )
            }
        }

        SettingsBlockTitle(tr("Estilo", "Style"), tr("De qué están hechas las tarjetas, los botones y las ventanas de toda la app.", "What the cards, buttons and windows of the whole app are made of."))
        Row(
            modifier = Modifier.fillMaxWidth().settingsOptionRow(cardRequesters.getValue(KaiAppearance.cards)),
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            KaiCardStyle.entries.forEach { style ->
                CardStyleCard(
                    style = style,
                    selected = KaiAppearance.cards == style,
                    onClick = { KaiAppearance.chooseCards(style) },
                    modifier = Modifier.weight(1f).focusRequester(cardRequesters.getValue(style))
                )
            }
        }

        SettingsBlockTitle("Color", tr("Pinta la línea de lo que eliges, los botones y las barras. Todos están libres.", "Paints the line around what you select, the buttons and the bars. All of them are free."))
        ColorPanel(
            themes = uiState.availableThemes,
            customColors = uiState.customThemeColors,
            selected = uiState.selectedTheme,
            customRequester = customThemeFocusRequester,
            onPick = { theme ->
                if (theme == AppTheme.CUSTOM) {
                    restoreCustomThemeFocus = true
                    showCustomThemeDialog = true
                } else {
                    viewModel.onEvent(ThemeSettingsEvent.SelectTheme(theme))
                }
            }
        )

        SettingsBlockTitle(tr("Fondo", "Background"), tr("Lo que hay detrás de las pantallas. Con la imagen, los colores de la app cambian según la serie o película.", "What is behind the screens. With the image, the colors of the app change with each series or movie."))
        Row(
            modifier = Modifier.fillMaxWidth().settingsOptionRow(backdropRequesters.getValue(KaiAppearance.backdrop)),
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            listOf(KaiBackdropStyle.IMAGE, KaiBackdropStyle.GRADIENT, KaiBackdropStyle.PLAIN).forEach { style ->
                BackdropCard(
                    style = style,
                    selected = KaiAppearance.backdrop == style,
                    onClick = { KaiAppearance.chooseBackdrop(style) },
                    modifier = Modifier.weight(1f).focusRequester(backdropRequesters.getValue(style))
                )
            }
        }
        SettingsToggleRow(
            title = tr("Negro total", "Pure black"),
            subtitle = tr("En el tema oscuro cambia el gris por negro puro. Sirve en pantallas OLED; en una TV LED casi no se nota.", "In the dark theme it swaps gray for pure black. Useful on OLED screens; on an LED TV you will hardly notice."),
            checked = uiState.amoledMode,
            onToggle = { viewModel.onEvent(ThemeSettingsEvent.ToggleAmoledMode(!uiState.amoledMode)) }
        )
        if (uiState.amoledMode) {
            SettingsToggleRow(
                title = tr("También en ventanas y tarjetas", "Windows and cards too"),
                subtitle = tr("El negro puro llega a las ventanas, los menús y las tarjetas, no solo al fondo.", "Pure black reaches windows, menus and cards, not only the background."),
                checked = uiState.amoledSurfacesMode,
                onToggle = {
                    viewModel.onEvent(ThemeSettingsEvent.ToggleAmoledSurfacesMode(!uiState.amoledSurfacesMode))
                }
            )
        }

        SettingsBlockTitle(tr("Logos, fondos y pósters", "Logos, backgrounds and posters"))
        FanartKeyRow()

        SettingsBlockTitle(tr("Letra, idioma e ícono", "Font, language and icon"))
        SettingsActionRow(
            title = tr("Letra de la app", "App font"),
            subtitle = tr("La letra de los menús y los textos. La de los subtítulos se elige aparte, en Subtítulos y letras.", "The font of the menus and texts. The one for subtitles is chosen apart, in Subtitles and fonts."),
            value = uiState.selectedFont.displayName,
            onClick = { showFontDialog = true }
        )
        SettingsActionRow(
            title = tr("Idioma de la app", "App language"),
            subtitle = tr("En qué idioma están los menús. Al cambiarlo, la app se vuelve a abrir sola.", "The language of the menus. When you change it, the app opens again by itself."),
            value = currentLocaleName,
            onClick = { showLanguageDialog = true }
        )
        SettingsActionRow(
            title = tr("Ícono y portada en la TV", "Icon and banner on the TV"),
            subtitle = tr("El dibujo con el que aparece la app en el menú de tu TV. Al cambiarlo se cierra y la abres de nuevo.", "The picture of the app in the menu of your TV. When you change it, the app closes and you open it again."),
            value = appIconState.selected.localizedName(),
            enabled = appIconState.pending == null,
            onClick = {
                viewModel.onEvent(ThemeSettingsEvent.DismissAppIconFailure)
                showAppIconDialog = true
            }
        )

        AmbientModeSettingsCard()
    }

    if (showCustomThemeDialog && AppTheme.CUSTOM in uiState.availableThemes) {
        CustomThemeDialog(
            initialColors = uiState.customThemeColors,
            allowGradient = uiState.customThemeGradientEnabled,
            onSave = { colors ->
                viewModel.onEvent(ThemeSettingsEvent.SaveCustomTheme(colors))
                showCustomThemeDialog = false
            },
            onDismiss = { showCustomThemeDialog = false }
        )
    }

    if (showFontDialog) {
        SettingsSingleChoiceDialog(
            title = stringResource(R.string.appearance_font_dialog_title),
            options = uiState.availableFonts.map { font ->
                SettingsPickerOption(font, font.displayName, titleFontFamily = getFontFamily(font))
            },
            selectedValue = uiState.selectedFont,
            onOptionSelected = { font ->
                viewModel.onEvent(ThemeSettingsEvent.SelectFont(font))
                showFontDialog = false
            },
            onDismiss = { showFontDialog = false },
            width = 400.dp,
            maxHeight = 280.dp
        )
    }

    if (showLanguageDialog) {
        SettingsSingleChoiceDialog(
            title = stringResource(R.string.appearance_language_dialog_title),
            options = supportedLocales.map { (tag, name) ->
                SettingsPickerOption(tag, name)
            },
            selectedValue = selectedTag,
            onOptionSelected = { tag ->
                val previousTag = selectedTag
                val newTag = tag ?: ""
                context.getSharedPreferences("app_locale", android.content.Context.MODE_PRIVATE)
                    .edit().putString("locale_tag", newTag).apply()
                LocaleCache.localeTag = newTag
                selectedTag = tag
                showLanguageDialog = false
                if (previousTag != tag) {
                    pendingLanguageRestart = true
                }
            },
            onDismiss = { showLanguageDialog = false },
            width = 400.dp,
            maxHeight = 280.dp
        )
    }

    if (showAppIconDialog && appIconConfirmation == null) {
        AppIconPickerDialog(
            state = appIconState,
            onSelected = { option ->
                viewModel.onEvent(ThemeSettingsEvent.DismissAppIconFailure)
                if (option != appIconState.selected) {
                    appIconConfirmation = option
                }
            },
            onDismiss = {
                viewModel.onEvent(ThemeSettingsEvent.DismissAppIconFailure)
                showAppIconDialog = false
            }
        )
    }

    appIconConfirmation?.let { option ->
        AppIconChangeConfirmationDialog(
            option = option,
            onConfirm = {
                appIconConfirmation = null
                if (viewModel.selectAppIcon(option)) {
                    context.findActivity()?.finishAffinity()
                    Process.killProcess(Process.myPid())
                }
            },
            onDismiss = { appIconConfirmation = null }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Title of a group of choices, with a line that says what they change. */
@Composable
internal fun SettingsBlockTitle(text: String, note: String? = null) {
    KaiHeading(text = text, note = note, modifier = Modifier.padding(start = 4.dp, top = 9.dp, bottom = 1.dp))
}

@Composable
private fun ThemeModeCard(mode: KaiThemeMode, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(17.dp)
    val name = when (mode) {
        KaiThemeMode.DARK -> tr("Oscuro", "Dark")
        KaiThemeMode.LIGHT -> tr("Claro", "Light")
        KaiThemeMode.BY_TIME -> tr("Según la hora", "By the hour")
    }
    val explanation = when (mode) {
        KaiThemeMode.DARK -> tr("Para ver de noche", "To watch at night")
        KaiThemeMode.LIGHT -> tr("Fondos blancos, letras oscuras", "White backgrounds, dark letters")
        KaiThemeMode.BY_TIME -> tr("Claro de 7 a. m. a 7 p. m.", "Light from 7 a.m. to 7 p.m.")
    }
    val ink = kaiInk()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        KaiPressable(
            onClick = onClick,
            shape = shape,
            focusedScale = 1.03f,
            modifier = Modifier.semantics {
                contentDescription = name
                role = Role.RadioButton
                this.selected = selected
            }
        ) { focused ->
            ThemePreview(
                mode = mode,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .clip(shape)
                    // In focus it already has the line of the theme on its edge, and two would show.
                    .then(
                        if (focused) Modifier
                        else Modifier.border(if (selected) 2.dp else 1.dp, if (selected) kaiSolid() else ink.copy(alpha = 0.16f), shape)
                    )
            )
        }
        Row(
            modifier = Modifier.padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = ink, modifier = Modifier.size(15.dp))
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = ink,
                    maxLines = 1
                )
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    color = ink.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** The home screen in small, drawn with the colours in use: no pictures to load. */
@Composable
private fun ThemePreview(mode: KaiThemeMode, modifier: Modifier) {
    val art = KaiArtwork.current ?: rememberFlatArt()
    val accent = NuvioTheme.focusRing.brush()
    val dark = remember(art) { art.page(false) }
    val light = remember(art) { art.page(true) }
    Canvas(modifier) {
        fun screen(isLight: Boolean) {
            drawImage(
                image = if (isLight) light else dark,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.Low
            )
            val ink = if (isLight) art.tint.lightInk else Color.White
            val left = size.width * 0.07f
            fun bar(top: Float, width: Float, height: Float, alpha: Float) = drawRoundRect(
                color = ink.copy(alpha = alpha),
                topLeft = Offset(left, size.height * top),
                size = Size(size.width * width, size.height * height),
                cornerRadius = CornerRadius(size.height * height / 2f)
            )
            bar(top = 0.13f, width = 0.36f, height = 0.13f, alpha = 0.95f)
            bar(top = 0.33f, width = 0.28f, height = 0.045f, alpha = 0.6f)
            bar(top = 0.41f, width = 0.22f, height = 0.045f, alpha = 0.4f)
            val cardTop = size.height * 0.58f
            val cardHeight = size.height * 0.32f
            val cardWidth = size.width * 0.115f
            val gap = size.width * 0.02f
            val round = CornerRadius(size.height * 0.05f)
            repeat(6) { index ->
                val wide = if (index == 0) cardWidth * 1.9f else cardWidth
                val x = left + if (index == 0) 0f else cardWidth * 1.9f + gap + (index - 1) * (cardWidth + gap)
                val glass = if (isLight) Color.White.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.2f)
                drawRoundRect(glass, Offset(x, cardTop), Size(wide, cardHeight), round)
                if (index == 0) {
                    drawRoundRect(accent, Offset(x, cardTop), Size(wide, cardHeight), round, style = Stroke(1.6.dp.toPx()))
                }
            }
        }
        when (mode) {
            KaiThemeMode.DARK -> screen(false)
            KaiThemeMode.LIGHT -> screen(true)
            KaiThemeMode.BY_TIME -> {
                screen(false)
                val slice = Path().apply {
                    moveTo(size.width * 0.62f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height)
                    lineTo(size.width * 0.38f, size.height)
                    close()
                }
                clipPath(slice) { screen(true) }
            }
        }
    }
}

@Composable
private fun rememberFlatArt(): ArtColors {
    val accent = NuvioTheme.colors.Secondary
    return remember(accent) { ArtColors.flat(accent) }
}

@Composable
private fun ColorPanel(
    themes: List<AppTheme>,
    customColors: CustomThemeColors,
    selected: AppTheme,
    customRequester: FocusRequester,
    onPick: (AppTheme) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .kaiGlass(KaiGlass.quiet(NuvioTheme.colors.isLight), settingsGroupShape())
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        themes.chunked(COLORS_PER_ROW).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { theme ->
                    ColorCircle(
                        theme = theme,
                        customColors = customColors,
                        selected = theme == selected,
                        onClick = { onPick(theme) },
                        requester = customRequester.takeIf { theme == AppTheme.CUSTOM },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(COLORS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ColorCircle(
    theme: AppTheme,
    customColors: CustomThemeColors,
    selected: Boolean,
    onClick: () -> Unit,
    requester: FocusRequester?,
    modifier: Modifier
) {
    val palette = remember(theme, customColors) { ThemeColors.getColorPalette(theme, customColors) }
    val paint = if (theme == AppTheme.CUSTOM && !selected) RainbowBrush else palette.accentBrush()
    val name = theme.spanishName()
    val ink = kaiInk()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        KaiPressable(
            onClick = onClick,
            shape = CircleShape,
            focusedScale = 1.1f,
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
                .semantics {
                    contentDescription = name
                    role = Role.RadioButton
                    this.selected = selected
                }
        ) {
            Box(
                modifier = Modifier
                    .size(41.dp)
                    .background(paint, CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = palette.onSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = ink.copy(alpha = if (selected) 1f else 0.84f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BackdropCard(style: KaiBackdropStyle, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isLight = NuvioTheme.colors.isLight
    val art = KaiArtwork.current ?: rememberFlatArt()
    val (name, explanation) = when (style) {
        KaiBackdropStyle.IMAGE -> tr("Imagen", "Image") to tr("La del título, en toda la pantalla", "The one of the title, on the whole screen")
        KaiBackdropStyle.GRADIENT -> tr("Degradado", "Gradient") to tr("Solo los colores de la imagen", "Only the colors of the image")
        KaiBackdropStyle.PLAIN -> tr("Liso", "Flat") to tr("Un color parejo, el más liviano", "One flat color, the lightest to run")
    }
    // The surfaces of the page are see-through, so the colour behind them is written here.
    val plain = if (isLight) Color(0xFFE9EBF1) else Color(0xFF0D0D12)
    ChoiceCard(name, explanation, selected, onClick, modifier) {
        val whole = IntSize(size.width.roundToInt(), size.height.roundToInt())
        if (style == KaiBackdropStyle.PLAIN) drawRect(plain) else drawImage(art.page(isLight), dstSize = whole)
        if (style == KaiBackdropStyle.IMAGE) {
            // Hills under a moon: a picture, without loading one.
            val tone = if (isLight) art.tint.lightInk else Color.White
            drawCircle(tone.copy(alpha = 0.5f), size.height * 0.13f, Offset(size.width * 0.7f, size.height * 0.3f))
            listOf(0.55f to 0.22f, 0.72f to 0.34f).forEachIndexed { index, (top, alpha) ->
                val hills = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, size.height * (top + 0.12f))
                    lineTo(size.width * (0.28f + index * 0.12f), size.height * top)
                    lineTo(size.width * (0.55f + index * 0.1f), size.height * (top + 0.16f))
                    lineTo(size.width * (0.82f - index * 0.06f), size.height * (top + 0.02f))
                    lineTo(size.width, size.height * (top + 0.14f))
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(hills, tone.copy(alpha = alpha))
            }
        }
    }
}

/** One of the three styles, with a card made of it over the colours of the page. */
@Composable
private fun CardStyleCard(style: KaiCardStyle, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isLight = NuvioTheme.colors.isLight
    val art = KaiArtwork.current ?: rememberFlatArt()
    val paint = KaiGlass.sample(style, isLight)
    val ring = NuvioTheme.focusRing.brush()
    val (name, explanation) = when (style) {
        KaiCardStyle.NORMAL -> "Normal" to tr("Tarjetas lisas, sin transparencia", "Flat cards, not see-through")
        KaiCardStyle.GLASS -> "Glass" to tr("Vidrio que deja ver la imagen", "Glass that lets the image show")
        KaiCardStyle.GRADIENT -> tr("Gradiente", "Gradient") to tr("Con los colores de tu tema", "With the colors of your theme")
    }
    ChoiceCard(name, explanation, selected, onClick, modifier) {
        drawImage(art.page(isLight), dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
        val stripe = if (isLight) art.tint.lightInk else Color.White
        // Something behind the card, to see whether it lets it through.
        drawCircle(stripe.copy(alpha = 0.55f), size.height * 0.24f, Offset(size.width * 0.74f, size.height * 0.36f))
        val card = Size(size.width * 0.76f, size.height * 0.56f)
        val round = CornerRadius(size.height * 0.16f)
        translate((size.width - card.width) / 2f, (size.height - card.height) / 2f) {
            val fill = paint.across?.let { Brush.linearGradient(it, Offset.Zero, Offset(card.width, card.height)) }
                ?: Brush.verticalGradient(listOf(paint.top, paint.bottom), 0f, card.height)
            drawRoundRect(fill, size = card, cornerRadius = round)
            drawRoundRect(ring, size = card, cornerRadius = round, style = Stroke(1.4.dp.toPx()))
        }
    }
}

/** A choice with its picture at the left, drawn by [picture]. */
@Composable
private fun ChoiceCard(
    name: String,
    explanation: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    picture: DrawScope.() -> Unit
) {
    val shape = RoundedCornerShape(17.dp)
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    val ink = kaiInk()
    KaiPressable(
        onClick = onClick,
        shape = shape,
        focusedScale = 1.02f,
        modifier = modifier.semantics {
            contentDescription = name
            role = Role.RadioButton
            this.selected = selected
        }
    ) { focused ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .kaiGlass(if (focused || selected) glass.lit() else glass, shape)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Canvas(Modifier.size(width = 66.dp, height = 54.dp).clip(RoundedCornerShape(11.dp)), picture)
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
                    color = ink,
                    maxLines = 2
                )
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    color = ink.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = ink, modifier = Modifier.size(17.dp))
        }
    }
}

/** The key of Fanart.tv: more artwork to choose from. It is written once and never shown again. */
@Composable
private fun FanartKeyRow(viewModel: FanartKeyViewModel = hiltViewModel()) {
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    var asking by remember { mutableStateOf(false) }
    SettingsActionRow(
        title = tr("Clave de Fanart.tv", "Fanart.tv key"),
        subtitle = tr("Con tu clave gratuita de fanart.tv salen muchos más logos, fondos y pósters cuando cambias la imagen de una serie. Se guarda cifrada en esta TV.", "Your free fanart.tv key brings many more logos, backgrounds and posters when you change the artwork of a series. It is stored encrypted on this TV."),
        value = if (hasKey) tr("Puesta", "Set") else tr("Sin clave", "No key"),
        onClick = { asking = true }
    )
    if (!asking) return
    var typed by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    LaunchedEffect(Unit) { field.requestFocusAfterFrames() }
    val save = {
        viewModel.save(typed) { saved -> if (saved) asking = false else wrong = true }
    }
    NuvioDialog(
        onDismiss = { asking = false },
        title = tr("Clave de Fanart.tv", "Fanart.tv key"),
        subtitle = tr("Créala gratis en fanart.tv, en tu perfil, donde dice “API key”. Son 32 letras y números.", "Create it for free on fanart.tv, in your profile, where it says “API key”. It is 32 letters and digits."),
        width = 560.dp
    ) {
        KaiTextField(
            value = typed,
            onValueChange = { typed = it; wrong = false },
            hint = if (hasKey) tr("Ya hay una puesta. Escribe otra para cambiarla", "There is one already. Type another to change it") else tr("Escribe tu clave", "Type your key"),
            secret = true,
            onDone = { save() },
            focusRequester = field
        )
        if (wrong) {
            Text(
                text = tr("Esa clave no tiene la forma correcta. Son 32 letras y números, sin espacios.", "That key does not have the right form. It is 32 letters and digits, without spaces."),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.Error
            )
        }
        SettingsDialogActionRow {
            SettingsDialogActionButton(text = tr("Guardar", "Save"), onClick = { save() }, primary = true, enabled = typed.isNotBlank())
            if (hasKey) {
                SettingsDialogActionButton(text = tr("Quitar la clave", "Remove the key"), onClick = { viewModel.save("") { asking = false } })
            }
            SettingsDialogActionButton(text = tr("Cerrar", "Close"), onClick = { asking = false })
        }
    }
}

@HiltViewModel
internal class FanartKeyViewModel @Inject constructor(private val store: FanartKeyStore) : ViewModel() {
    val hasKey: StateFlow<Boolean> = store.hasKey

    init {
        viewModelScope.launch { store.key() }
    }

    fun save(key: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(store.save(key)) }
    }
}

private const val COLORS_PER_ROW = 10

private val RainbowBrush = Brush.sweepGradient(
    listOf(
        Color(0xFFFF6B6B), Color(0xFFFFD166), Color(0xFF7BE495), Color(0xFF4DD6F5),
        Color(0xFF6C8CFF), Color(0xFFC77DFF), Color(0xFFFF6B6B)
    )
)

private fun AppTheme.spanishName(): String = when (this) {
    AppTheme.NUVIO -> "Nuvio"
    AppTheme.CUSTOM -> tr("El tuyo", "Yours")
    AppTheme.GOLD -> tr("Oro", "Gold")
    AppTheme.JADE -> "Jade"
    AppTheme.ROSE_GOLD -> tr("Oro rosa", "Rose gold")
    AppTheme.ARCTIC_BLUE -> tr("Azul ártico", "Arctic blue")
    AppTheme.GRAPHITE -> tr("Grafito", "Graphite")
    AppTheme.AMETHYST -> tr("Amatista", "Amethyst")
    AppTheme.BLOSSOM -> tr("Flor", "Blossom")
    AppTheme.LAGOON -> tr("Laguna", "Lagoon")
    AppTheme.SUNSET -> tr("Atardecer", "Sunset")
    AppTheme.SKY -> tr("Cielo", "Sky")
    AppTheme.CRIMSON -> tr("Carmesí", "Crimson")
    AppTheme.OCEAN -> tr("Océano", "Ocean")
    AppTheme.VIOLET -> tr("Violeta", "Violet")
    AppTheme.EMERALD -> tr("Esmeralda", "Emerald")
    AppTheme.AMBER -> tr("Ámbar", "Amber")
    AppTheme.ROSE -> tr("Rosa", "Rose")
    AppTheme.WHITE -> tr("Blanco", "White")
}
