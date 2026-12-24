package com.nuvio.tv.ui.screens.calendar

import com.nuvio.tv.core.util.speaksSpanish
import com.nuvio.tv.core.util.tr
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.domain.model.CalendarViewMode
import com.nuvio.tv.ui.kai.leavesForTheMenu
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.screens.home.NextUpInfo
import com.nuvio.tv.ui.theme.NuvioMotion

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel(),
    showBuiltInHeader: Boolean = true,
    onEpisodeClick: (NextUpInfo) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    var autoFocusPending by remember { mutableStateOf(true) }
    val switcherRequester = remember { FocusRequester() }
    var contentHasFocus by remember { mutableStateOf(false) }

    BackHandler(enabled = contentHasFocus) { runCatching { switcherRequester.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 30.dp)
    ) {
        CalendarHeader(
            today = uiState.today,
            showUpdating = uiState.isRefreshing && uiState.isLoaded,
            viewMode = viewMode,
            switcherRequester = switcherRequester,
            onViewModeSelected = { mode ->
                autoFocusPending = false
                viewModel.setViewMode(mode)
            }
        )
        Spacer(modifier = Modifier.height(14.dp))
        val mode = viewMode ?: return@Column
        Crossfade(
            targetState = mode,
            animationSpec = NuvioMotion.focusTween(),
            label = "calendarViewMode",
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { contentHasFocus = it.hasFocus }
        ) { target ->
            when (target) {
                CalendarViewMode.WEEK -> CalendarWeekView(
                    state = uiState,
                    autoFocus = autoFocusPending,
                    onAutoFocused = { autoFocusPending = false },
                    onEpisodeClick = onEpisodeClick
                )
                CalendarViewMode.MONTH -> CalendarMonthView(
                    state = uiState,
                    autoFocus = autoFocusPending,
                    onAutoFocused = { autoFocusPending = false },
                    onEpisodeClick = onEpisodeClick
                )
                CalendarViewMode.AGENDA -> CalendarAgendaView(
                    state = uiState,
                    autoFocus = autoFocusPending,
                    onAutoFocused = { autoFocusPending = false },
                    onEpisodeClick = onEpisodeClick
                )
            }
        }
    }
}

@Composable
private fun CalendarHeader(
    today: java.time.LocalDate,
    showUpdating: Boolean,
    viewMode: CalendarViewMode?,
    switcherRequester: FocusRequester,
    onViewModeSelected: (CalendarViewMode) -> Unit
) {
    val ink = kaiInk()
    Row(
        modifier = Modifier.fillMaxWidth().leavesForTheMenu().padding(horizontal = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = tr("Estrenos", "Releases"),
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 27.sp, fontWeight = FontWeight.SemiBold),
            color = ink
        )
        Text(
            text = if (showUpdating) tr("Buscando novedades", "Looking for news") else monthName().format(today).replaceFirstChar(Char::uppercase),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
            color = ink.copy(alpha = 0.82f),
            modifier = Modifier.weight(1f).padding(start = 8.dp, top = 6.dp)
        )
        if (viewMode != null) {
            CalendarViewMode.entries.forEach { mode ->
                val isSelected = mode == viewMode
                KaiPill(
                    text = when (mode) {
                        CalendarViewMode.WEEK -> tr("Semana", "Week")
                        CalendarViewMode.MONTH -> tr("Mes completo", "Full month")
                        CalendarViewMode.AGENDA -> tr("Lista", "List")
                    },
                    selected = isSelected,
                    onClick = { if (!isSelected) onViewModeSelected(mode) },
                    modifier = Modifier
                        .then(if (isSelected) Modifier.focusRequester(switcherRequester) else Modifier)
                        .semantics {
                            role = Role.Tab
                            this.selected = isSelected
                        }
                )
            }
        }
    }
}

private fun monthName(): java.time.format.DateTimeFormatter =
    java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", if (speaksSpanish()) java.util.Locale("es", "PE") else java.util.Locale.US)
