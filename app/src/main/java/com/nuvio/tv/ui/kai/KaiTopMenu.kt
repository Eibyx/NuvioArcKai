package com.nuvio.tv.ui.kai

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.components.ProfileAvatarCircle
import com.nuvio.tv.ui.theme.NuvioTheme

@Immutable
data class KaiMenuItem(
    val id: String,
    val label: String,
    val icon: ImageVector? = null
)

/** What the hidden menu leaves in sight: a short line at the top, where it comes from. */
@Composable
fun KaiMenuHandle(modifier: Modifier = Modifier) {
    Box(
        modifier
            .padding(top = 9.dp)
            .size(width = 48.dp, height = 3.dp)
            .background(kaiInk().copy(alpha = 0.5f), CircleShape)
    )
}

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
            modifier = Modifier.height(42.dp).align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KaiBrand()
        }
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
                    focusedScale = 1.08f,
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
        focusedScale = 1.04f,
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

/** The mark of the app and its name, in the ink of the theme. */
@Composable
fun KaiBrand(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        KaiMark(Modifier.size(30.dp))
        Text(
            text = "nuvio",
            color = NuvioTheme.colors.TextPrimary,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
        )
    }
}

/** A play triangle inside a rounded triangle, in the gradient of the theme. */
@Composable
fun KaiMark(modifier: Modifier = Modifier) {
    val brush = NuvioTheme.focusRing.brush()
    val hole = if (NuvioTheme.colors.isLight) Color.White else Color(0xFF14101F)
    Box(
        modifier.drawBehind {
            val outer = roundedTriangle(size.width * 0.06f, 0f, size.width * 0.98f, size.height, size.width * 0.26f)
            drawPath(outer, brush)
            val inner = roundedTriangle(
                size.width * 0.26f, size.height * 0.24f, size.width * 0.74f, size.height * 0.76f, size.width * 0.12f
            )
            drawPath(inner, hole)
        }
    )
}

private fun roundedTriangle(left: Float, top: Float, right: Float, bottom: Float, radius: Float) =
    androidx.compose.ui.graphics.Path().apply {
        val middle = (top + bottom) / 2f
        val points = listOf(
            androidx.compose.ui.geometry.Offset(left, top),
            androidx.compose.ui.geometry.Offset(right, middle),
            androidx.compose.ui.geometry.Offset(left, bottom)
        )
        points.forEachIndexed { index, corner ->
            val before = points[(index + 2) % 3]
            val after = points[(index + 1) % 3]
            val enter = corner + (before - corner).let { it / it.getDistance() * radius }
            val leave = corner + (after - corner).let { it / it.getDistance() * radius }
            if (index == 0) moveTo(enter.x, enter.y) else lineTo(enter.x, enter.y)
            quadraticTo(corner.x, corner.y, leave.x, leave.y)
        }
        close()
    }

/** The icon of the search entry, here so that the menu is described in one place. */
val KaiSearchIcon: ImageVector get() = Icons.Rounded.Search
