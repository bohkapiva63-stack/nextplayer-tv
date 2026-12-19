package dev.anilbeesetti.nextplayer.feature.player

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.state.ProgressStateWithTickInterval
import dev.anilbeesetti.nextplayer.core.model.PlayerPreferences
import dev.anilbeesetti.nextplayer.core.ui.components.requestFocusUntilLanded
import dev.anilbeesetti.nextplayer.feature.player.extensions.nameRes
import dev.anilbeesetti.nextplayer.feature.player.state.ChaptersState
import dev.anilbeesetti.nextplayer.feature.player.state.ControlsVisibilityState
import dev.anilbeesetti.nextplayer.feature.player.state.SeekGestureState
import dev.anilbeesetti.nextplayer.feature.player.state.VideoZoomAndContentScaleState
import dev.anilbeesetti.nextplayer.feature.player.state.seekAmountFormatted
import dev.anilbeesetti.nextplayer.feature.player.state.seekToPositionFormated
import dev.anilbeesetti.nextplayer.feature.player.ui.InfoView
import dev.anilbeesetti.nextplayer.feature.player.ui.OverlayView
import dev.anilbeesetti.nextplayer.feature.player.ui.PlaybackStatsOverlay
import dev.anilbeesetti.nextplayer.feature.player.ui.PlayerFocusRequesters
import dev.anilbeesetti.nextplayer.feature.player.ui.controls.ControlsBottomView
import dev.anilbeesetti.nextplayer.feature.player.ui.controls.ControlsMiddleView
import dev.anilbeesetti.nextplayer.feature.player.ui.controls.ControlsTopView

@OptIn(UnstableApi::class)
@Composable
fun PlayerControls(
    player: Player?,
    title: String,
    playerPreferences: PlayerPreferences,
    controlsVisibilityState: ControlsVisibilityState,
    seekGestureState: SeekGestureState,
    videoZoomAndContentScaleState: VideoZoomAndContentScaleState,
    progressState: ProgressStateWithTickInterval,
    chaptersState: ChaptersState,
    onShowOverlay: (OverlayView) -> Unit,
    onBackClick: () -> Unit,
    onToggleTimeDisplay: () -> Unit,
    modifier: Modifier = Modifier,
    middleControlsModifier: Modifier = Modifier,
    restoreFocusTarget: OverlayView? = null,
    onRestoreFocusHandled: () -> Unit = {},
) {
    var showStats by remember { mutableStateOf(value = false) }
    val focusRequesters = remember { PlayerFocusRequesters() }
    LaunchedEffect(restoreFocusTarget, controlsVisibilityState.controlsVisible) {
        val target = restoreFocusTarget ?: return@LaunchedEffect
        if (!controlsVisibilityState.controlsVisible) return@LaunchedEffect
        val requester = when (target) {
            OverlayView.CHAPTERS -> focusRequesters.chapters
            OverlayView.PLAYLIST -> focusRequesters.bottom
            OverlayView.AUDIO_SELECTOR -> focusRequesters.audio
            OverlayView.SUBTITLE_SELECTOR -> focusRequesters.subtitle
            OverlayView.PLAYBACK_SPEED -> focusRequesters.playbackSpeed
            OverlayView.VIDEO_SELECTOR -> focusRequesters.quality
            OverlayView.MORE -> focusRequesters.more
            OverlayView.VIDEO_CONTENT_SCALE -> focusRequesters.contentScale
            else -> focusRequesters.bottom
        }
        requester.requestFocusUntilLanded(attempts = 20)
        onRestoreFocusHandled()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column {
            AnimatedVisibility(
                visible = controlsVisibilityState.controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                ControlsTopView(
                    title = title,
                    onBackClick = onBackClick,
                    backFocus = focusRequesters.back,
                    downFocus = focusRequesters.middle,
                )
            }
            Spacer(modifier = Modifier.weight(weight = 1f))
            AnimatedVisibility(
                visible =
                    controlsVisibilityState.controlsVisible &&
                        !controlsVisibilityState.controlsLocked,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                ControlsBottomView(
                    player = player,
                    progressState = progressState,
                    chaptersState = chaptersState,
                    videoContentScale = videoZoomAndContentScaleState.videoContentScale,
                    showRemainingTime = playerPreferences.showRemainingTime,
                    statsEnabled = showStats,
                    onToggleTimeDisplay = onToggleTimeDisplay,
                    onChaptersClick = { onShowOverlay(OverlayView.CHAPTERS) },
                    onPlaylistClick = { onShowOverlay(OverlayView.PLAYLIST) },
                    onAudioClick = { onShowOverlay(OverlayView.AUDIO_SELECTOR) },
                    onSubtitleClick = { onShowOverlay(OverlayView.SUBTITLE_SELECTOR) },
                    onSeek = seekGestureState::onSeek,
                    onSeekEnd = seekGestureState::onSeekEnd,
                    onPlaybackSpeedClick = { onShowOverlay(OverlayView.PLAYBACK_SPEED) },
                    onQualityClick = { onShowOverlay(OverlayView.VIDEO_SELECTOR) },
                    onStatsClick = { showStats = !showStats },
                    onMoreClick = { onShowOverlay(OverlayView.MORE) },
                    onVideoContentScaleClick = {
                        controlsVisibilityState.showControls()
                        videoZoomAndContentScaleState.switchToNextVideoContentScale()
                    },
                    onVideoContentScaleLongClick = {
                        onShowOverlay(OverlayView.VIDEO_CONTENT_SCALE)
                    },
                    timeFocus = focusRequesters.time,
                    seekbarFocus = focusRequesters.seekbar,
                    bottomFocus = focusRequesters.bottom,
                    middleFocus = focusRequesters.middle,
                    chaptersFocus = focusRequesters.chapters,
                    audioFocus = focusRequesters.audio,
                    subtitleFocus = focusRequesters.subtitle,
                    playbackSpeedFocus = focusRequesters.playbackSpeed,
                    contentScaleFocus = focusRequesters.contentScale,
                    qualityFocus = focusRequesters.quality,
                    moreFocus = focusRequesters.more,
                )
            }
        }
        when {
            seekGestureState.seekAmount != null -> InfoView(
                info =
                    "${seekGestureState.seekAmountFormatted}\n" +
                        "[${seekGestureState.seekToPositionFormated}]",
            )

            videoZoomAndContentScaleState.isZooming -> InfoView(
                info = "${(videoZoomAndContentScaleState.zoom * 100).toInt()}%",
            )

            videoZoomAndContentScaleState.showContentScaleIndicator -> InfoView(
                info = stringResource(videoZoomAndContentScaleState.videoContentScale.nameRes()),
            )

            controlsVisibilityState.controlsVisible -> ControlsMiddleView(
                player = player,
                modifier = middleControlsModifier,
                upFocus = focusRequesters.back,
                downFocus = focusRequesters.time,
                playPauseFocus = focusRequesters.middle,
            )
        }

        PlaybackStatsOverlay(
            player = player,
            visible = showStats,
            modifier = Modifier.align(Alignment.CenterStart),
        )
    }
}
