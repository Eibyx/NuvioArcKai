@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.util.tr
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.kai.KaiQrWindow
import com.nuvio.tv.ui.screens.account.InputField
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme

/** A sign-in code approved on another device: the instructions, a QR code for [link], the code and the page to type it on. */
@Composable
internal fun ServerSignInCode(
    server: String,
    instructions: String,
    link: String,
    code: String,
    page: String,
    waiting: String,
    onCancel: () -> Unit,
    moreText: String? = null,
    onMore: () -> Unit = {}
) {
    ServerSignInStatus(waiting, loading = true)
    KaiQrWindow(
        title = tr("Conectar $server", "Connect $server"),
        steps = listOf(instructions),
        link = link,
        address = page,
        code = code,
        status = waiting,
        moreText = moreText,
        onMore = onMore,
        onClose = onCancel
    )
}

/** A list to pick one entry from (servers, users, profiles) that scrolls when long; focus starts on [focusIndex], none when negative. */
@Composable
internal fun <T> ColumnScope.ServerSignInPicker(
    items: List<T>,
    focusIndex: Int = 0,
    footer: @Composable () -> Unit = {},
    row: @Composable (item: T, modifier: Modifier) -> Unit
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(focusIndex) { if (focusIndex >= 0) focus.requestFocusAfterFrames() }
    Column(
        modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
    ) {
        items.forEachIndexed { index, item ->
            row(item, if (index == focusIndex) Modifier.focusRequester(focus) else Modifier)
        }
        footer()
    }
}

/** A PIN entry with the back (or cancel) and connect buttons; the field empties after a wrong PIN or a new [key]. */
@Composable
internal fun ServerSignInPin(
    key: Any?,
    hint: String,
    maxLength: Int,
    wrongText: String?,
    busy: Boolean,
    backText: String,
    onBack: () -> Unit,
    onSubmit: (String) -> Unit,
    error: @Composable () -> Unit
) {
    var pin by remember(key) { mutableStateOf("") }
    val submit = { if (!busy && pin.isNotBlank()) onSubmit(pin) }
    LaunchedEffect(wrongText) { if (wrongText != null) pin = "" }
    InputField(
        value = pin,
        onValueChange = { value -> pin = value.filter(Char::isDigit).take(maxLength) },
        placeholder = hint,
        keyboardType = KeyboardType.NumberPassword,
        isPassword = true,
        imeAction = ImeAction.Done,
        onImeAction = submit,
        modifier = Modifier.fillMaxWidth()
    )
    if (wrongText != null) ServerSignInStatus(wrongText, error = true)
    error()
    SettingsDialogActionRow {
        SettingsDialogActionButton(text = backText, onClick = onBack, enabled = !busy)
        SettingsDialogActionButton(
            text = stringResource(if (busy) R.string.servers_connecting else R.string.servers_connect),
            onClick = submit,
            primary = true,
            enabled = !busy && pin.isNotBlank()
        )
    }
}

@Composable
internal fun ServerSignInStatus(text: String, loading: Boolean = false, error: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) LoadingIndicator(modifier = Modifier.size(NuvioTheme.spacing.lg))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (error) NuvioTheme.colors.Error else NuvioTheme.colors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
