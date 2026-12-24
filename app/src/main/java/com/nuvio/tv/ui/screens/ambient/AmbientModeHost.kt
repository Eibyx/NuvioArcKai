package com.nuvio.tv.ui.screens.ambient

import android.content.Context
import android.os.SystemClock
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

private const val AMBIENT_PRELOAD_LEAD_MS = 30_000L
private const val FIRST_PICTURE_RETRY_MS = 60_000L

@Composable
fun AmbientModeHost(
    controller: AmbientIdleController,
    allowed: Boolean,
    onShown: () -> Unit,
    viewModel: AmbientModeViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isShowing by controller.isShowing.collectAsStateWithLifecycle()
    val slides by viewModel.slides.collectAsStateWithLifecycle()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val active = settings.enabled && allowed && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val timeoutMs = settings.timeoutMinutes * 60_000L
    val context = LocalContext.current
    val window = LocalWindowInfo.current.containerSize
    var first by remember { mutableStateOf<LoadedSlide?>(null) }

    LaunchedEffect(active, timeoutMs) {
        if (!active) {
            if (controller.isShowing.value) controller.dismiss()
            return@LaunchedEffect
        }
        controller.lastInteractionAt.collectLatest { interactedAt ->
            delay(interactedAt + timeoutMs - AMBIENT_PRELOAD_LEAD_MS - SystemClock.uptimeMillis())
            viewModel.preload()
            // It opens with its first picture in the hand: without one (a slow TV, no internet) the page stays,
            // because a black screen looks like a TV that has turned itself off.
            var ready: LoadedSlide? = null
            while (ready == null) {
                val available = viewModel.slides.first { it.isNotEmpty() }
                ready = firstSlideReady(context, available, window.width, window.height)
                if (ready == null) delay(FIRST_PICTURE_RETRY_MS)
            }
            delay(interactedAt + timeoutMs - SystemClock.uptimeMillis())
            first = ready
            controller.show()
        }
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    val localView = LocalView.current
    LaunchedEffect(isShowing) {
        if (isShowing) {
            keyboardController?.hide()
            (localView.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)
                ?.hideSoftInputFromWindow(localView.windowToken, 0)
            onShown()
            viewModel.onShown()
        } else {
            first = null // a picture of the size of the screen, not needed any more
        }
    }

    if (isShowing) {
        val view = LocalView.current
        DisposableEffect(view) {
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = false }
        }
    }

    AnimatedVisibility(
        visible = isShowing,
        enter = fadeIn(tween(900)),
        exit = fadeOut(tween(400))
    ) {
        AmbientSlideshow(
            slides = slides,
            first = first,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { controller.dismiss() } }
        )
    }
}
