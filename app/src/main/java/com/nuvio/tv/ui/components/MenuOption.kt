package com.nuvio.tv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nuvio.tv.ui.kai.KaiOption

internal val MENU_GAP = 9.dp

/** One line of the menu that opens on holding OK over a title. */
@Composable
internal fun MenuOption(
    name: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    KaiOption(
        name = name,
        explanation = null,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        enabled = enabled,
        minHeight = 48.dp
    )
}
