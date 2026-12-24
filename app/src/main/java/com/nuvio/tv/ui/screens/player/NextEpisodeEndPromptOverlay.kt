@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusRequester.Companion.Cancel
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.isRtlLayout

@Composable
fun NextEpisodeEndPromptOverlay(
    nextEpisode: NextEpisodeInfo,
    onContinue: () -> Unit,
    onReturnToDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val continueFocusRequester = remember { FocusRequester() }
    val returnFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val nextEpisodeText = nextEpisodeEndPromptLabel(nextEpisode)

    LaunchedEffect(nextEpisode.videoId) {
        focusManager.clearFocus(force = true)
        repeat(3) { withFrameNanos { } }
        runCatching { continueFocusRequester.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .kaiPlayerShade(rememberKaiPlayerColors())
            .zIndex(3f),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(600.dp)
                .focusGroup()
                .kaiGlass(rememberKaiPlayerColors().panel, KaiPanelShape)
                .padding(horizontal = 30.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.player_next_episode_prompt_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.player_next_episode_prompt_message),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                color = Color.White.copy(alpha = 0.76f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(NuvioTheme.spacing.xxs))

            Text(
                text = stringResource(R.string.next_episode_label),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )

            Text(
                text = nextEpisodeText,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isRtl = isRtlLayout()
                PlayerOverlayButton(
                    text = stringResource(R.string.player_next_episode_prompt_yes),
                    onClick = onContinue,
                    primary = true,
                    modifier = Modifier
                        .focusRequester(continueFocusRequester)
                        .focusProperties {
                            if (isRtl) left = returnFocusRequester else right = returnFocusRequester
                            if (isRtl) right = Cancel else left = Cancel
                        }
                )

                PlayerOverlayButton(
                    text = stringResource(R.string.player_next_episode_prompt_no),
                    onClick = onReturnToDetails,
                    primary = false,
                    modifier = Modifier
                        .focusRequester(returnFocusRequester)
                        .focusProperties {
                            if (isRtl) right = continueFocusRequester else left = continueFocusRequester
                            if (isRtl) left = Cancel else right = Cancel
                        }
                )
            }
        }
    }
}

@Composable
private fun nextEpisodeEndPromptLabel(nextEpisode: NextEpisodeInfo): String {
    if (nextEpisode.isOtherType) return nextEpisode.title
    val episodeCode = stringResource(
        R.string.season_episode_format,
        nextEpisode.season,
        nextEpisode.episode
    )
    return "$episodeCode - ${nextEpisode.title}"
}
