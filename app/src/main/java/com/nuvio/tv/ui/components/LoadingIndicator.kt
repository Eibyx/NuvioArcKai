package com.nuvio.tv.ui.components

import android.graphics.drawable.Animatable
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioTheme

/** Something is loading: a light goes round the triangle of Nuvio, in the colour of the theme. */
@Composable
fun LoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        MovingDrawable(
            drawable = R.drawable.loading_mark,
            color = if (color == Color.Unspecified) NuvioTheme.colors.Secondary else color,
            modifier = Modifier.size(NuvioTheme.spacing.xxxl)
        )
    }
}

/**
 * An animated drawing in [color]. Android moves it on its render thread, so it does not stop when the
 * app is busy, which is exactly when these are on screen; an animation of Compose waits for the app.
 */
@Composable
internal fun MovingDrawable(@DrawableRes drawable: Int, color: Color, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            ImageView(context).apply {
                isFocusable = false
                importantForAccessibility = ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageDrawable(context.getDrawable(drawable)?.mutate())
            }
        },
        update = { view ->
            view.drawable?.setTint(color.toArgb())
            (view.drawable as? Animatable)?.let { if (!it.isRunning) it.start() }
        },
        onRelease = { view -> (view.drawable as? Animatable)?.stop() }
    )
}
