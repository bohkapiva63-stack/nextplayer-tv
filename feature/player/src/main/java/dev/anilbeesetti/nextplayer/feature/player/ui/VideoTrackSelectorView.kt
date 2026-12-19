package dev.anilbeesetti.nextplayer.feature.player.ui

import androidx.annotation.OptIn
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import dev.anilbeesetti.nextplayer.core.common.Utils
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.feature.player.extensions.selectVideoTrack
import dev.anilbeesetti.nextplayer.feature.player.extensions.useAutomaticVideoTrack
import dev.anilbeesetti.nextplayer.feature.player.state.rememberTracksState

@OptIn(UnstableApi::class)
@Composable
fun BoxScope.VideoTrackSelectorView(
    modifier: Modifier = Modifier,
    show: Boolean,
    player: Player,
    onDismiss: () -> Unit,
) {
    val videoTracksState = rememberTracksState(
        player = player,
        C.TRACK_TYPE_VIDEO,
    )
    val hasManualOverride = remember(
        player,
        videoTracksState.tracks,
    ) {
        player.trackSelectionParameters.overrides.values.any {
            it.type == C.TRACK_TYPE_VIDEO
        }
    }

    OverlayView(
        modifier = modifier,
        show = show,
        title = stringResource(R.string.select_video_track),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(state = rememberScrollState())
                .padding(bottom = 24.dp)
                .padding(horizontal = 24.dp)
                .selectableGroup(),
        ) {
            RadioButtonRow(
                selected = !hasManualOverride,
                text = stringResource(R.string.video_quality_auto),
                onClick = {
                    player.useAutomaticVideoTrack()
                    onDismiss()
                },
            )
            videoTracksState.tracks.forEach { group ->
                repeat(group.length) { trackIndex ->
                    val format = group.getTrackFormat(trackIndex)
                    RadioButtonRow(
                        selected = hasManualOverride && group.isTrackSelected(trackIndex),
                        text = format.qualityLabel(),
                        onClick = {
                            player.selectVideoTrack(
                                group = group.mediaTrackGroup,
                                trackIndex = trackIndex,
                            )
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

private fun Format.qualityLabel(): String {
    val resolution = when {
        height > 0 -> "${height}p"
        width > 0 -> "$width×$height"
        else -> null
    }
    return buildString {
        append(resolution ?: label ?: codecs ?: "Video")
        Utils.formatBitrate(bitrate = bitrate.toLong())?.let {
            append(" • ")
            append(it)
        }
    }
}
