@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import androidx.annotation.RawRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.CardBorder
import androidx.tv.material3.CardColors
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.kai.KaiGlass
import com.nuvio.tv.ui.kai.KaiGlassPaint
import com.nuvio.tv.ui.kai.KaiHeading
import com.nuvio.tv.ui.kai.KaiOption
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiSwitch
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiGlassPanel
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiOnSolid
import com.nuvio.tv.ui.kai.kaiRing
import com.nuvio.tv.ui.kai.kaiSolid
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioRadii
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.rememberRawSvgPainter

/*
 * Pieces every page of the settings is built with: rows of glass over the colours of the artwork.
 * Each option has its name and, under it, what it does.
 */

internal val SettingsContainerRadius = 26.dp
internal val SettingsPillRadius = NuvioRadii.tokens.full
internal val SettingsSecondaryCardRadius = 18.dp
internal val SettingsRailItemHeight = 36.dp

/** Space between one option and the next. */
internal val SettingsRowGap = 9.dp

private val RowShape = RoundedCornerShape(SettingsSecondaryCardRadius)
private val GroupShape = RoundedCornerShape(22.dp)

internal fun settingsGroupShape(): RoundedCornerShape = GroupShape

internal fun settingsRowShape(): RoundedCornerShape = RowShape

internal fun settingsTallRowShape(): RoundedCornerShape = RowShape

/**
 * Marks a row that holds several options side by side. Without it, moving into the row uses a
 * geometric search and lands on whichever option sits nearest the full width row above, which is
 * the middle one. With it, coming back to the row takes the option last used, and anything else
 * takes [fallbackOption], which callers point at the first option.
 *
 * The fallback has to be named. Left at the default it hands the choice back to the same geometric
 * search, which puts focus in the middle again.
 */
internal fun Modifier.settingsOptionRow(fallbackOption: FocusRequester): Modifier = this
    .focusRestorer(fallbackOption)
    .focusGroup()

@Composable
@androidx.compose.runtime.ReadOnlyComposable
internal fun settingsFocusFillColor(): Color = kaiInk().copy(alpha = 0.18f)

/** Colours for the cards that draw their own content and cannot be a [KaiOption]. */
@Composable
internal fun settingsRowColors(): CardColors {
    val light = NuvioTheme.colors.isLight
    return CardDefaults.colors(
        containerColor = Color.White.copy(alpha = if (light) 0.46f else 0.11f),
        focusedContainerColor = Color.White.copy(alpha = if (light) 0.74f else 0.21f)
    )
}

@Composable
internal fun settingsRowBorder(
    contentAlpha: Float = 1f,
    shape: RoundedCornerShape = settingsRowShape()
): CardBorder = CardDefaults.border(
    focusedBorder = kaiRing(
        cornerRadius = if (shape == GroupShape) 22.dp else SettingsSecondaryCardRadius
    ).takeIf { contentAlpha > 0.5f } ?: androidx.tv.material3.Border.None
)

internal object SettingsTestTags {
    const val ROW_ICON = "settings_row_icon"
}

internal data class SettingsPickerOption<T>(
    val value: T,
    val title: String,
    val description: String? = null,
    val trailing: String? = null,
    val titleFontFamily: FontFamily? = null
)

@Composable
internal fun SettingsStandaloneScaffold(
    title: String,
    subtitle: String,
    classicContainer: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 48.dp, end = 48.dp, top = 30.dp),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg),
        content = content
    )
}

/** Room for a whole page of settings. The colours of the artwork are behind it already. */
@Composable
internal fun SettingsWorkspaceSurface(
    modifier: Modifier = Modifier,
    classicContainer: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier, content = content)
}

@Composable
internal fun SettingsRailButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onFocused: () -> Unit = {},
    icon: ImageVector? = null,
    rawIconRes: Int? = null,
    suppressSelectedVisual: Boolean = false
) {
    val shape = RoundedCornerShape(13.dp)
    KaiPressable(
        onClick = onClick,
        shape = shape,
        focusedScale = 1.02f,
        onFocus = { if (it) onFocused() },
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .fillMaxWidth()
            .semantics {
                contentDescription = title
                role = Role.Tab
                this.selected = isSelected
            }
    ) { focused ->
        val solid = focused || (isSelected && !suppressSelectedVisual)
        val ink = if (solid) kaiOnSolid() else kaiInk()
        val fill = kaiSolid()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(SettingsRailItemHeight)
                .then(if (solid) Modifier.kaiGlass(KaiGlassPaint(fill, fill, fill, fill), shape) else Modifier)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (rawIconRes != null) {
                Image(
                    painter = rememberRawSvgPainter(rawIconRes),
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(ink)
                )
            } else if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = ink, modifier = Modifier.size(17.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = if (solid) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).clearAndSetSemantics {}
            )
        }
    }
}

@Composable
internal fun SettingsDetailHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val ink = kaiInk()
    Column(modifier = modifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 25.sp, fontWeight = FontWeight.SemiBold),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = ink.copy(alpha = 0.76f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/**
 * Options that belong together, under their own title. With [panel] they sit on one sheet of glass,
 * which is for results and charts: the options bring their own.
 */
@Composable
internal fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    panel: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SettingsRowGap)
    ) {
        if (!title.isNullOrBlank()) {
            KaiHeading(
                text = title,
                note = subtitle,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 1.dp)
            )
        }
        if (panel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kaiGlass(KaiGlass.quiet(NuvioTheme.colors.isLight), GroupShape)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        } else {
            content()
        }
    }
}

@Composable
internal fun SettingsToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    enabled: Boolean = true,
    titleTrailingIcon: ImageVector? = null,
    titleTrailingIconTint: Color = NuvioTheme.colors.TextPrimary,
    expandSubtitleOnFocus: Boolean = false
) {
    KaiOption(
        name = title,
        explanation = subtitle,
        checked = checked,
        onClick = { if (enabled) onToggle() },
        enabled = enabled,
        nameIcon = titleTrailingIcon,
        nameIconTint = titleTrailingIconTint,
        explanationLines = if (expandSubtitleOnFocus) 8 else 4,
        onFocus = { if (it) onFocused() },
        modifier = modifier
            .focusProperties { canFocus = enabled }
            .semantics {
                if (!enabled) disabled()
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
    )
}

@Composable
internal fun SettingsActionRow(
    title: String,
    subtitle: String?,
    value: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    enabled: Boolean = true,
    trailingIcon: ImageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
    titleTrailingIcon: ImageVector? = null,
    titleTrailingIconTint: Color = NuvioTheme.colors.TextPrimary,
    leadingIcon: ImageVector? = null,
    @RawRes leadingRawIconRes: Int? = null,
    leadingArtworkSize: Dp = 26.dp,
    valueColor: Color = Color.Unspecified
) {
    KaiOption(
        name = title,
        explanation = subtitle,
        value = value,
        valueColor = valueColor,
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        nameIcon = titleTrailingIcon,
        nameIconTint = titleTrailingIconTint,
        explanationLines = 4,
        onFocus = { if (it) onFocused() },
        leading = when {
            leadingRawIconRes != null -> {
                {
                    Image(
                        painter = rememberRawSvgPainter(leadingRawIconRes, leadingArtworkSize),
                        contentDescription = null,
                        modifier = Modifier.size(leadingArtworkSize).alpha(if (enabled) 1f else 0.4f),
                        contentScale = ContentScale.Fit
                    )
                }
            }
            leadingIcon != null -> {
                {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = kaiInk().copy(alpha = if (enabled) 1f else 0.4f),
                        modifier = Modifier.size(21.dp).testTag(SettingsTestTags.ROW_ICON)
                    )
                }
            }
            else -> null
        },
        trailing = {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = kaiInk().copy(alpha = if (enabled) 0.7f else 0.3f),
                modifier = Modifier.size(18.dp)
            )
        },
        modifier = modifier
            .focusProperties { canFocus = enabled }
            .semantics {
                if (!enabled) disabled()
                role = Role.Button
            }
    )
}

/** One of the answers inside a window that asks to choose. */
@Composable
private fun <T> PickerRow(option: SettingsPickerOption<T>, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    KaiOption(
        name = option.title,
        explanation = option.description,
        value = option.trailing,
        nameFont = option.titleFontFamily,
        lit = isSelected,
        explanationLines = 6,
        minHeight = 46.dp,
        onClick = onClick,
        modifier = modifier,
        trailing = if (isSelected) {
            {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = kaiInk(),
                    modifier = Modifier.size(19.dp)
                )
            }
        } else {
            null
        }
    )
}

/** Room for the ring and the growth of the row that has the focus. */
private val PickerPadding = PaddingValues(horizontal = 6.dp, vertical = 7.dp)

@Composable
internal fun <T> SettingsSingleChoiceDialog(
    title: String,
    options: List<SettingsPickerOption<T>>,
    selectedValue: T,
    onOptionSelected: (T) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    width: Dp = 440.dp,
    maxHeight: Dp = 330.dp
) {
    val focusRequester = remember { FocusRequester() }
    val focusedIndex = options.indexOfFirst { it.value == selectedValue }
        .let { if (it >= 0) it else 0 }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = focusedIndex)

    LaunchedEffect(focusedIndex) {
        focusRequester.requestFocusAfterFrames()
    }

    NuvioDialog(
        onDismiss = onDismiss,
        title = title,
        subtitle = subtitle,
        width = width,
        suppressFirstKeyUp = false
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().heightIn(max = maxHeight),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PickerPadding
        ) {
            itemsIndexed(
                items = options,
                key = { index, option -> "$index-${option.value}" }
            ) { index, option ->
                val isSelected = option.value == selectedValue
                PickerRow(
                    option = option,
                    isSelected = isSelected,
                    onClick = { onOptionSelected(option.value) },
                    modifier = Modifier
                        .then(if (index == focusedIndex) Modifier.focusRequester(focusRequester) else Modifier)
                        .semantics {
                            role = Role.RadioButton
                            this.selected = isSelected
                        }
                )
            }
        }
    }
}

@Composable
internal fun <T> SettingsMultiChoiceDialog(
    title: String,
    options: List<SettingsPickerOption<T>>,
    selectedValues: List<T>,
    onValuesSelected: (List<T>) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    width: Dp = 520.dp,
    maxHeight: Dp = 420.dp,
    maxSelections: Int? = null
) {
    val focusRequester = remember { FocusRequester() }
    val selected = remember(selectedValues) { mutableStateListOf<T>().also { it.addAll(selectedValues) } }
    val firstSelectedIndex = options.indexOfFirst { option -> selectedValues.contains(option.value) }
        .let { if (it >= 0) it else 0 }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = firstSelectedIndex)

    LaunchedEffect(firstSelectedIndex) {
        focusRequester.requestFocusAfterFrames()
    }

    NuvioDialog(
        onDismiss = onDismiss,
        title = title,
        subtitle = subtitle,
        width = width,
        suppressFirstKeyUp = false
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = maxHeight),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PickerPadding
            ) {
                itemsIndexed(
                    items = options,
                    key = { index, option -> "$index-${option.value}" }
                ) { index, option ->
                    val isSelected = selected.contains(option.value)
                    PickerRow(
                        option = option,
                        isSelected = isSelected,
                        onClick = {
                            if (isSelected) {
                                selected.remove(option.value)
                            } else if (maxSelections == null || selected.size < maxSelections) {
                                selected.add(option.value)
                            }
                        },
                        modifier = Modifier
                            .then(if (index == firstSelectedIndex) Modifier.focusRequester(focusRequester) else Modifier)
                            .semantics {
                                role = Role.Checkbox
                                toggleableState = if (isSelected) ToggleableState.On else ToggleableState.Off
                            }
                    )
                }
            }
            SettingsDialogActionRow {
                SettingsDialogActionButton(
                    text = stringResource(R.string.action_clear),
                    onClick = { selected.clear() }
                )
                SettingsDialogActionButton(
                    text = stringResource(R.string.action_save),
                    onClick = { onValuesSelected(options.map { it.value }.filter { selected.contains(it) }) },
                    primary = true
                )
            }
        }
    }
}

@Composable
internal fun SettingsDialogActionRow(
    horizontalAlignment: Alignment.Horizontal = Alignment.End,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp, horizontalAlignment),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
internal fun SettingsDialogActionButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    /** The window opens on this button instead of on its first one. */
    opensHere: Boolean = false
) {
    val here = remember { FocusRequester() }
    if (opensHere) LaunchedEffect(Unit) { here.requestFocusAfterFrames() }
    KaiPill(
        text = text,
        onClick = onClick,
        enabled = enabled,
        height = 38.dp,
        fontSize = 14.sp,
        modifier = if (opensHere) modifier.focusRequester(here) else modifier
    )
}

@Composable
internal fun SettingsChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    multiSelect: Boolean = false
) {
    KaiPill(
        text = label,
        selected = selected,
        solidOnFocus = false,
        onClick = onClick,
        height = 34.dp,
        fontSize = 13.sp,
        onFocus = { if (it) onFocused() },
        modifier = modifier.semantics {
            if (multiSelect) {
                role = Role.Checkbox
                toggleableState = if (selected) ToggleableState.On else ToggleableState.Off
            } else {
                role = Role.RadioButton
                this.selected = selected
            }
        }
    )
}

@Composable
internal fun SettingsTogglePill(
    checked: Boolean,
    enabled: Boolean
) {
    KaiSwitch(checked = checked, enabled = enabled)
}

/** The sheet of glass the list of pages is on. */
@Composable
internal fun Modifier.settingsPanel(): Modifier = kaiGlassPanel(RoundedCornerShape(SettingsContainerRadius))
