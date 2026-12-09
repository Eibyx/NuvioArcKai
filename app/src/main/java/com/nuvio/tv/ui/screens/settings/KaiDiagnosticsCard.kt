package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R

/**
 * NuvioLiteKai: the "Diagnóstico" group at the top of Advanced: the app log with the player's
 * decisions (filters, phone view) and a file to export and send. Everything shown or written is
 * redacted (no links, tokens, cookies or account ids).
 */
@Composable
internal fun KaiDiagnosticsCard(initialFocusRequester: FocusRequester? = null) {
    val context = LocalContext.current
    var showLogs by remember { mutableStateOf(false) }
    SettingsGroupCard(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.kai_diag_section_title)
    ) {
        SettingsActionRow(
            title = stringResource(R.string.kai_logs_title),
            subtitle = stringResource(R.string.kai_logs_desc),
            onClick = { showLogs = true },
            modifier = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier
        )
        SettingsActionRow(
            title = stringResource(R.string.kai_diag_export),
            subtitle = stringResource(R.string.kai_diag_export_desc),
            onClick = { exportDiagnosticsWithToast(context) }
        )
    }
    if (showLogs) AppLogsDialog(onDismiss = { showLogs = false })
}
