package com.nuvio.tv.ui.kai

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.LocalSidebarExpanded
import com.nuvio.tv.ui.components.ProfileAvatarCircle
import com.nuvio.tv.ui.theme.NuvioTheme

@Immutable
data class KaiMenuItem(
    val id: String,
    val label: String,
    val icon: ImageVector? = null
)

@Composable
fun KaiTopMenu(
    items: List<KaiMenuItem>,
    selectedId: String?,
    requesters: Map<String, FocusRequester>,
    onItem: (KaiMenuItem) -> Unit,
    onSettings: () -> Unit,
    settingsId: String,
    settingsLabel: String,
    profileName: String,
    profileColorHex: String,
    profileImageUrl: String?,
    onProfile: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val light = NuvioTheme.colors.isLight
    val shade = if (light) Color.White else Color.Black
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(118.dp)
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(shade.copy(alpha = if (light) 0.62f else 0.66f), Color.Transparent)
                    )
                )
            }
            .padding(start = 36.dp, end = 36.dp, top = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .height(42.dp)
                .kaiGlassPanel(PillShape)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                KaiMenuEntry(
                    item = item,
                    selected = item.id == selectedId,
                    onClick = { onItem(item) },
                    modifier = requesters[item.id]?.let { Modifier.focusRequester(it) } ?: Modifier
                )
            }
        }
        Row(
            modifier = Modifier.height(42.dp).align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KaiRound(
                icon = Icons.Rounded.Tune,
                name = settingsLabel,
                onClick = onSettings,
                size = 34.dp,
                selected = selectedId == settingsId,
                modifier = requesters[settingsId]?.let { Modifier.focusRequester(it) } ?: Modifier
            )
            if (onProfile != null) {
                KaiPressable(
                    onClick = onProfile,
                    shape = PillShape,
                    focusedScale = 1.05f,
                    contentAlignment = Alignment.Center
                ) {
                    ProfileAvatarCircle(
                        name = profileName,
                        colorHex = profileColorHex,
                        size = 34.dp,
                        avatarImageUrl = profileImageUrl,
                        imageCrossfade = false,
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun KaiMenuEntry(
    item: KaiMenuItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    KaiPressable(
        onClick = onClick,
        modifier = modifier,
        shape = PillShape,
        focusedScale = 1.03f,
        contentAlignment = Alignment.Center
    ) { focused ->
        val ink = NuvioTheme.colors.TextPrimary
        val fill = kaiSolid()
        val quiet = ink.copy(alpha = 0.14f)
        Row(
            modifier = Modifier
                .height(34.dp)
                .drawBehind {
                    if (focused || selected) {
                        drawRoundRect(
                            color = if (focused) fill else quiet,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f)
                        )
                    }
                }
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            val colour = if (focused) kaiOnSolid() else ink
            if (item.icon != null) {
                Icon(item.icon, contentDescription = null, tint = colour, modifier = Modifier.size(15.dp))
            }
            Text(
                text = item.label,
                color = colour,
                maxLines = 1,
                softWrap = false,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium
                )
            )
        }
    }
}

/** What a page has at the very top, where the menu opens: it leaves while the menu is there. */
@Composable
fun Modifier.leavesForTheMenu(): Modifier {
    val shown = animateFloatAsState(
        targetValue = if (LocalSidebarExpanded.current) 0f else 1f,
        animationSpec = CARD_GROW_SPEC,
        label = "kaiUnderMenu"
    )
    return graphicsLayer { alpha = shown.value }
}

/** The icon of the search entry, here so that the menu is described in one place. */
val KaiSearchIcon: ImageVector get() = Icons.Rounded.Search
