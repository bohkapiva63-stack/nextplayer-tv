package dev.anilbeesetti.nextplayer.feature.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.components.tvFocusRing

@Composable
fun BoxScope.MoreView(
    modifier: Modifier = Modifier,
    show: Boolean,
    onDecoderClick: () -> Unit,
    onPictureClick: () -> Unit,
    onToolsClick: () -> Unit,
) {
    val decoderFocus = remember { FocusRequester() }
    val pictureFocus = remember { FocusRequester() }
    val toolsFocus = remember { FocusRequester() }
    var lastFocusedIndex by rememberSaveable { mutableIntStateOf(0) }
    val focusTarget = when (lastFocusedIndex) {
        1 -> pictureFocus
        2 -> toolsFocus
        else -> decoderFocus
    }
    OverlayView(
        modifier = modifier,
        show = show,
        title = stringResource(R.string.more),
        focusTarget = focusTarget,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(state = rememberScrollState())
                .padding(bottom = 24.dp)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledTonalButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusRing()
                    .focusRequester(decoderFocus)
                    .onFocusChanged { if (it.isFocused) lastFocusedIndex = 0 },
                onClick = {
                    lastFocusedIndex = 0
                    onDecoderClick()
                },
            ) {
                Text(text = stringResource(R.string.decoder))
            }
            FilledTonalButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusRing()
                    .focusRequester(pictureFocus)
                    .onFocusChanged { if (it.isFocused) lastFocusedIndex = 1 },
                onClick = {
                    lastFocusedIndex = 1
                    onPictureClick()
                },
            ) {
                Text(text = stringResource(R.string.picture_section))
            }
            FilledTonalButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusRing()
                    .focusRequester(toolsFocus)
                    .onFocusChanged { if (it.isFocused) lastFocusedIndex = 2 },
                onClick = {
                    lastFocusedIndex = 2
                    onToolsClick()
                },
            ) {
                Text(text = stringResource(R.string.tools))
            }
        }
    }
}
