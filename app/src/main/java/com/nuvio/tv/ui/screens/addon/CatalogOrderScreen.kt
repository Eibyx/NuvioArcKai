package com.nuvio.tv.ui.screens.addon

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.TvReorderList
import com.nuvio.tv.ui.kai.KaiGlass
import com.nuvio.tv.ui.kai.KaiOption
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiRound
import com.nuvio.tv.ui.kai.KaiSwitch
import com.nuvio.tv.ui.kai.PillShape
import com.nuvio.tv.ui.kai.kaiDialog
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiRing
import com.nuvio.tv.ui.kai.lit
import com.nuvio.tv.ui.screens.settings.SettingsVerticalScrollIndicators
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

/** Which rows the home screen has, and in which order. */
@Composable
fun CatalogOrderScreen(
    viewModel: CatalogOrderViewModel = hiltViewModel(),
    onBackPress: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var pinnedNotice by remember { mutableStateOf(false) }
    var pinnedNoticeNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(pinnedNoticeNonce) {
        if (pinnedNotice) {
            delay(3_000)
            pinnedNotice = false
        }
    }

    BackHandler(enabled = uiState.movingKey == null) { onBackPress() }

    Box(Modifier.fillMaxSize()) {
        if (uiState.isLoading || uiState.items.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 30.dp)) {
                CatalogOrderHeader(uiState.followAddonsOrder, uiState.movingKey, viewModel::toggleFollowAddonsOrder)
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    if (uiState.isLoading) {
                        LoadingIndicator()
                    } else {
                        Text(
                            text = "Todavía no hay filas. Instala un complemento que tenga catálogos y aparecerán aquí.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = kaiInk().copy(alpha = 0.8f)
                        )
                    }
                }
            }
        } else {
            val reorderScrollState = rememberScrollState()
            val movingItem = uiState.movingKey?.let { movingKey -> uiState.items.firstOrNull { it.key == movingKey } }
            TvReorderList(
                items = uiState.items,
                key = { it.key },
                canMove = { it.canMove && uiState.movingKey == null },
                movingKey = uiState.movingKey,
                onStartMove = viewModel::enterMoveMode,
                onMoveBy = viewModel::moveDuringDrag,
                onConfirmMove = { viewModel.confirmMove() },
                onCancelMove = { viewModel.cancelMove() },
                modifier = Modifier.fillMaxSize(),
                scrollState = reorderScrollState,
                rowSpacing = 8.dp,
                contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 30.dp, bottom = 48.dp),
                header = {
                    CatalogOrderHeader(uiState.followAddonsOrder, uiState.movingKey, viewModel::toggleFollowAddonsOrder)
                },
                useHeaderAwareBringIntoView = true,
                scrollToTopOnEdgeItem = true
            ) { item, isMoving, onStartMove, onConfirmMove ->
                CatalogOrderCard(
                    item = item,
                    isMoving = isMoving,
                    onStartMove = onStartMove,
                    onConfirmMove = onConfirmMove,
                    onPinnedMoveAttempt = {
                        pinnedNotice = true
                        pinnedNoticeNonce++
                    },
                    onToggleEnabled = { viewModel.toggleCatalogEnabled(item.disableKey) },
                    actionsEnabled = uiState.movingKey == null || isMoving
                )
            }
            SettingsVerticalScrollIndicators(
                state = reorderScrollState,
                suppressBackward = movingItem != null && !movingItem.canMoveUp,
                suppressForward = movingItem != null && !movingItem.canMoveDown,
                forceBackward = movingItem?.canMoveUp == true,
                forceForward = movingItem?.canMoveDown == true
            )
        }

        AnimatedVisibility(
            visible = pinnedNotice,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.kaiDialog(PillShape).padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = kaiInk(), modifier = Modifier.size(18.dp))
                Text(
                    text = "Esta fila va siempre arriba. Para moverla, quítale lo de fijarla en sus opciones.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = kaiInk()
                )
            }
        }
    }
}

@Composable
private fun CatalogOrderHeader(
    followAddonsOrder: Boolean,
    movingKey: String?,
    onToggleFollowAddons: (Boolean) -> Unit
) {
    val ink = kaiInk()
    Column(Modifier.fillMaxWidth().padding(bottom = 13.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Column {
            Text(
                text = "Filas del inicio",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, fontWeight = FontWeight.SemiBold),
                color = ink
            )
            Text(
                text = "Presiona el botón de mover, sube o baja la fila con el control y presiona OK para dejarla. Mientras menos filas, más rápido abre el inicio.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = ink.copy(alpha = 0.78f),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        KaiOption(
            name = "Ordenar como mis complementos",
            explanation = "Las filas salen en el orden en que están tus complementos. Así solo puedes mover las colecciones.",
            checked = followAddonsOrder,
            dimmed = movingKey != null,
            onClick = { if (movingKey == null) onToggleFollowAddons(!followAddonsOrder) },
            modifier = Modifier.semantics {
                role = Role.Switch
                toggleableState = if (followAddonsOrder) ToggleableState.On else ToggleableState.Off
            }
        )
    }
}

@Composable
private fun CatalogOrderCard(
    item: CatalogOrderItem,
    isMoving: Boolean,
    onStartMove: () -> Unit,
    onConfirmMove: () -> Unit,
    onPinnedMoveAttempt: () -> Unit,
    onToggleEnabled: () -> Unit,
    actionsEnabled: Boolean
) {
    val shape = RoundedCornerShape(18.dp)
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    val ink = kaiInk().copy(alpha = if (item.isDisabled) 0.55f else 1f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kaiGlass(if (isMoving) glass.lit() else glass, shape)
            .kaiRing(NuvioTheme.focusRing.brush(), shape, visible = { if (isMoving) 1f else 0f })
            .padding(start = 18.dp, end = 13.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = item.catalogName,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    item.typeLabel.inSpanish(),
                    item.addonName.takeIf { it.isNotBlank() },
                    "fija arriba".takeIf { item.isPinnedToTop },
                    "no se ve en el inicio".takeIf { item.isDisabled }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = ink.copy(alpha = ink.alpha * 0.76f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        KaiPressable(
            onClick = { if (actionsEnabled && !isMoving) onToggleEnabled() },
            shape = PillShape,
            contentAlignment = Alignment.Center,
            modifier = Modifier.semantics {
                role = Role.Switch
                contentDescription = if (item.isDisabled) "Mostrar en el inicio" else "Quitar del inicio"
                toggleableState = if (item.isDisabled) ToggleableState.Off else ToggleableState.On
            }
        ) {
            Box(Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) { KaiSwitch(!item.isDisabled) }
        }
        KaiRound(
            icon = when {
                item.isPinnedToTop -> Icons.Rounded.Lock
                isMoving -> Icons.Rounded.Check
                else -> Icons.Rounded.SwapVert
            },
            name = when {
                item.isPinnedToTop -> "Fija arriba"
                isMoving -> "Dejar aquí"
                else -> "Mover"
            },
            selected = isMoving,
            enabled = if (item.isPinnedToTop) actionsEnabled else isMoving || (item.canMove && actionsEnabled),
            onClick = when {
                item.isPinnedToTop -> onPinnedMoveAttempt
                isMoving -> onConfirmMove
                else -> onStartMove
            }
        )
    }
}

private fun String.inSpanish(): String = when (lowercase()) {
    "movie", "movies" -> "Películas"
    "series" -> "Series"
    "anime" -> "Anime"
    "tv", "channel" -> "Canales"
    "collection" -> "Colección"
    else -> replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}
