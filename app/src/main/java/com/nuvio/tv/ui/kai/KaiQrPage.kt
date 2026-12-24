package com.nuvio.tv.ui.kai

import com.nuvio.tv.core.util.tr
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.qr.QrCodeGenerator
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.screens.ambient.AmbientDialogEffect
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Whole page to continue on the phone: the code big at the left, and at the right what to do, one
 * numbered step after the other.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun KaiQrPage(
    title: String,
    steps: List<String>,
    qr: Bitmap?,
    address: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** The short code that some pages ask for on the phone. */
    code: String? = null,
    status: String? = null,
    closeText: String = tr("Cerrar", "Close"),
    /** False while another window over this page has the focus. */
    takeFocus: Boolean = true,
    /** True when a missing code is still being drawn, and not that there is no Wi-Fi. */
    waiting: Boolean = false,
    /** A second button, for the pages that let the person go another way. */
    moreText: String? = null,
    onMore: () -> Unit = {}
) {
    val closeRequester = remember { FocusRequester() }
    LaunchedEffect(takeFocus) { if (takeFocus) closeRequester.requestFocusAfterFrames() }
    KaiFullPage(modifier) {
        val ink = kaiInk()
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(52.dp, Alignment.CenterHorizontally)
        ) {
            Box(
                modifier = Modifier
                    .size(300.dp)
                    .background(Color.White, RoundedCornerShape(30.dp))
                    .padding(22.dp),
                contentAlignment = Alignment.Center
            ) {
                if (qr != null) {
                    Image(
                        bitmap = remember(qr) { qr.asImageBitmap() },
                        contentDescription = stringResource(R.string.cd_qr_code),
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (waiting) {
                    LoadingIndicator(color = Color(0xFF3A3645))
                } else {
                    Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = Color(0xFF3A3645), modifier = Modifier.size(64.dp))
                }
            }
            Column(
                modifier = Modifier.widthIn(max = 430.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, lineHeight = 33.sp, fontWeight = FontWeight.SemiBold),
                    color = ink
                )
                steps.forEachIndexed { index, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (steps.size > 1) {
                            Box(
                                modifier = Modifier.size(24.dp).kaiGlass(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (index + 1).toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                    color = ink
                                )
                            }
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                            color = ink.copy(alpha = 0.86f),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                if (code != null) {
                    Text(
                        text = code,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp),
                        color = ink
                    )
                }
                if (address != null) {
                    Text(
                        text = address,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = ink.copy(alpha = 0.7f)
                    )
                }
                if (!status.isNullOrBlank()) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = ink
                    )
                }
                Row(modifier = Modifier.padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KaiPill(
                        text = closeText,
                        icon = Icons.Rounded.Close,
                        onClick = onClose,
                        height = 40.dp,
                        fontSize = 14.sp,
                        modifier = Modifier.focusRequester(closeRequester)
                    )
                    if (moreText != null) {
                        KaiPill(text = moreText, onClick = onMore, height = 40.dp, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

/**
 * [KaiQrPage] over the window that is open, for the code of [link]. A code inside a small window gets
 * cut as soon as its text needs more room, and half a code cannot be read by any phone.
 */
@Composable
fun KaiQrWindow(
    title: String,
    steps: List<String>,
    link: String,
    address: String?,
    onClose: () -> Unit,
    code: String? = null,
    status: String? = null,
    closeText: String = tr("Cancelar", "Cancel"),
    moreText: String? = null,
    onMore: () -> Unit = {}
) {
    val qr by produceState<Bitmap?>(null, link) {
        value = withContext(Dispatchers.Default) { runCatching { QrCodeGenerator.generate(link, 640, margin = 1) }.getOrNull() }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        AmbientDialogEffect(onClose)
        KaiQrPage(
            title = title,
            steps = steps,
            qr = qr,
            address = address,
            onClose = onClose,
            code = code,
            status = status,
            closeText = closeText,
            waiting = true,
            moreText = moreText,
            onMore = onMore
        )
    }
}
