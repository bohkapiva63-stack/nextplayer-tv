package dev.anilbeesetti.nextplayer.feature.player.ui.controls

import androidx.annotation.OptIn
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util.getStringForTime
import androidx.media3.ui.compose.state.ProgressStateWithTickInterval
import androidx.media3.ui.compose.state.rememberProgressStateWithTickInterval
import dev.anilbeesetti.nextplayer.core.model.VideoContentScale
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.extensions.copy
import dev.anilbeesetti.nextplayer.core.ui.theme.NextPlayerTheme
import dev.anilbeesetti.nextplayer.feature.player.buttons.LoopButton
import dev.anilbeesetti.nextplayer.feature.player.buttons.PlaybackSpeedButton
import dev.anilbeesetti.nextplayer.feature.player.buttons.PlayerButton
import dev.anilbeesetti.nextplayer.feature.player.buttons.PlayerButtonBlackAlpha
import dev.anilbeesetti.nextplayer.feature.player.extensions.drawableRes
import dev.anilbeesetti.nextplayer.feature.player.state.ChaptersState
import dev.anilbeesetti.nextplayer.feature.player.state.rememberChaptersState
import dev.anilbeesetti.nextplayer.feature.player.ui.preview.rememberPreviewPlayer
import dev.anilbeesetti.nextplayer.feature.player.ui.titleOrDefault

private const val MILLISECONDS_PER_SECOND = 1_000L

@OptIn(UnstableApi::class)
@Composable
fun ControlsBottomView(
    modifier: Modifier = Modifier,
    player: Player?,
    progressState: ProgressStateWithTickInterval,
    chaptersState: ChaptersState,
    videoContentScale: VideoContentScale,
    showRemainingTime: Boolean,
    statsEnabled: Boolean,
    onToggleTimeDisplay: () -> Unit,
    onChaptersClick: () -> Unit,
    onPlaylistClick: () -> Unit,
    onAudioClick: () -> Unit,
    onSubtitleClick: () -> Unit,
    onVideoContentScaleClick: () -> Unit,
    onVideoContentScaleLongClick: () -> Unit,
    onPlaybackSpeedClick: () -> Unit,
    onQualityClick: () -> Unit,
    onStatsClick: () -> Unit,
    onMoreClick: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekEnd: () -> Unit,
    timeFocus: FocusRequester = FocusRequester.Default,
    seekbarFocus: FocusRequester = FocusRequester.Default,
    bottomFocus: FocusRequester = FocusRequester.Default,
    middleFocus: FocusRequester = FocusRequester.Default,
    chaptersFocus: FocusRequester = FocusRequester.Default,
    audioFocus: FocusRequester = FocusRequester.Default,
    subtitleFocus: FocusRequester = FocusRequester.Default,
    playbackSpeedFocus: FocusRequester = FocusRequester.Default,
    contentScaleFocus: FocusRequester = FocusRequester.Default,
    qualityFocus: FocusRequester = FocusRequester.Default,
    moreFocus: FocusRequester = FocusRequester.Default,
) {
    val systemBarsPadding = WindowInsets.systemBars.union(
        WindowInsets.displayCutout,
    ).asPaddingValues()
    val localTimeFocus = remember { FocusRequester() }
    val localSeekbarFocus = remember { FocusRequester() }
    val localBottomFocus = remember { FocusRequester() }
    val localChaptersFocus = remember { FocusRequester() }
    val localAudioFocus = remember { FocusRequester() }
    val localSubtitleFocus = remember { FocusRequester() }
    val localPlaybackSpeedFocus = remember { FocusRequester() }
    val localContentScaleFocus = remember { FocusRequester() }
    val localQualityFocus = remember { FocusRequester() }
    val localMoreFocus = remember { FocusRequester() }
    val timeRequester = if (timeFocus !== FocusRequester.Default) timeFocus else localTimeFocus
    val seekbarRequester = if (seekbarFocus !== FocusRequester.Default) {
        seekbarFocus
    } else {
        localSeekbarFocus
    }
    val bottomRequester = if (bottomFocus !== FocusRequester.Default) {
        bottomFocus
    } else {
        localBottomFocus
    }
    val chaptersRequester = if (chaptersFocus !== FocusRequester.Default) {
        chaptersFocus
    } else {
        localChaptersFocus
    }
    val audioRequester = if (audioFocus !== FocusRequester.Default) {
        audioFocus
    } else {
        localAudioFocus
    }
    val subtitleRequester = if (subtitleFocus !== FocusRequester.Default) {
        subtitleFocus
    } else {
        localSubtitleFocus
    }
    val playbackSpeedRequester = if (playbackSpeedFocus !== FocusRequester.Default) {
        playbackSpeedFocus
    } else {
        localPlaybackSpeedFocus
    }
    val contentScaleRequester = if (contentScaleFocus !== FocusRequester.Default) {
        contentScaleFocus
    } else {
        localContentScaleFocus
    }
    val qualityRequester = if (qualityFocus !== FocusRequester.Default) {
        qualityFocus
    } else {
        localQualityFocus
    }
    val moreRequester = if (moreFocus !== FocusRequester.Default) {
        moreFocus
    } else {
        localMoreFocus
    }
    Column(
        modifier = modifier
            .padding(systemBarsPadding.copy(top = 0.dp))
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp)
            .padding(
                bottom =
                    16.dp.takeIf { systemBarsPadding.calculateBottomPadding() == 0.dp } ?: 0.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .focusProperties { onEnter = { timeRequester.tryRequestFocus() } }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                        Key.DirectionUp -> middleFocus.tryRequestFocus()
                        else -> false
                    }
                }
                .focusGroup(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlayerButton(
                modifier = Modifier.focusRequester(focusRequester = timeRequester)
                    .focusProperties { down = seekbarRequester },
                onClick = onToggleTimeDisplay,
                containerColor = PlayerButtonBlackAlpha,
                contentPadding = PaddingValues(
                    horizontal = 8.dp,
                    vertical = 1.dp,
                ),
            ) {
                val timeTextPositionMs by remember(progressState) {
                    derivedStateOf {
                        val wholeSeconds = progressState.currentPositionMs / MILLISECONDS_PER_SECOND
                        wholeSeconds * MILLISECONDS_PER_SECOND
                    }
                }
                Text(
                    text = buildString {
                        val positionText = when (showRemainingTime) {
                            true -> if (progressState.durationMs != C.TIME_UNSET) {
                                val remainingMs = timeTextPositionMs - progressState.durationMs
                                getStringForTime(remainingMs)
                            } else {
                                getStringForTime(C.TIME_UNSET)
                            }

                            false -> getStringForTime(timeTextPositionMs)
                        }
                        append(positionText)
                        append(" / ")
                        append(getStringForTime(progressState.durationMs))
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (chaptersState.chapters.isNotEmpty()) {
                PlayerButton(
                    modifier = Modifier
                        .focusRequester(focusRequester = chaptersRequester)
                        .focusProperties { down = bottomRequester },
                    onClick = onChaptersClick,
                    containerColor = PlayerButtonBlackAlpha,
                    contentPadding = PaddingValues(
                        vertical = 1.dp,
                        horizontal = 8.dp,
                    ).copy(end = 2.dp),
                ) {
                    Row(
                        modifier = Modifier,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text =
                                chaptersState.chapters.getOrNull(chaptersState.currentChapterIndex)
                                    ?.titleOrDefault(chaptersState.currentChapterIndex)
                                    ?: stringResource(R.string.chapters),
                            modifier = Modifier.weight(
                                weight = 1f,
                                fill = false,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(weight = 1f))
        }
        PlayerSeekbar(
            modifier = Modifier
                .focusRequester(seekbarRequester)
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                        Key.DirectionUp -> timeRequester.tryRequestFocus()
                        Key.DirectionDown -> bottomRequester.tryRequestFocus()
                        else -> false
                    }
                },
            position = progressState.currentPositionMs.toFloat(),
            duration = progressState.durationMs.toFloat(),
            chapters = chaptersState.chapters,
            onSeek = { onSeek(it.toLong()) },
            onSeekFinished = { onSeekEnd() },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(state = rememberScrollState())
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        keyEvent.key == Key.DirectionUp
                    ) {
                        seekbarRequester.tryRequestFocus()
                    } else {
                        false
                    }
                }
                .focusGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                8.dp,
                alignment = Alignment.CenterHorizontally,
            ),
        ) {
            PlayerButton(
                modifier = Modifier
                    .focusRequester(bottomRequester)
                    .focusProperties { up = seekbarRequester },
                onClick = onPlaylistClick,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_playlist),
                    contentDescription = stringResource(R.string.playlists),
                )
            }
            PlayerButton(
                modifier = Modifier
                    .focusRequester(focusRequester = audioRequester)
                    .focusProperties { up = seekbarRequester },
                onClick = onAudioClick,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_audio_track),
                    contentDescription = stringResource(R.string.audio),
                )
            }
            PlayerButton(
                modifier = Modifier
                    .focusRequester(focusRequester = subtitleRequester)
                    .focusProperties { up = seekbarRequester },
                onClick = onSubtitleClick,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_subtitle_track),
                    contentDescription = stringResource(R.string.subtitle),
                )
            }
            PlaybackSpeedButton(
                player = player,
                onClick = onPlaybackSpeedClick,
                modifier = Modifier
                    .focusRequester(focusRequester = playbackSpeedRequester)
                    .focusProperties { up = seekbarRequester },
            )
            PlayerButton(
                modifier = Modifier
                    .focusRequester(focusRequester = contentScaleRequester)
                    .focusProperties { up = seekbarRequester },
                onClick = onVideoContentScaleClick,
                onLongClick = onVideoContentScaleLongClick,
            ) {
                Icon(
                    painter = painterResource(videoContentScale.drawableRes()),
                    contentDescription = null,
                )
            }
            LoopButton(
                modifier = Modifier.focusProperties { up = seekbarRequester },
                player = player,
            )
            PlayerButton(
                modifier = Modifier
                    .focusRequester(focusRequester = qualityRequester)
                    .focusProperties { up = seekbarRequester },
                onClick = onQualityClick,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_quality),
                    contentDescription = stringResource(R.string.select_video_track),
                )
            }
            PlayerButton(
                modifier = Modifier.focusProperties { up = seekbarRequester },
                onClick = onStatsClick,
                containerColor = if (statsEnabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    PlayerButtonBlackAlpha
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_stats),
                    contentDescription = stringResource(R.string.playback_stats),
                )
            }
            PlayerButton(
                modifier = Modifier
                    .focusRequester(focusRequester = moreRequester)
                    .focusProperties { up = seekbarRequester },
                onClick = onMoreClick,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more),
                    contentDescription = stringResource(R.string.more),
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Preview
@Composable
private fun ControlsBottomViewPreview() {
    val player = rememberPreviewPlayer()
    val progressState = rememberProgressStateWithTickInterval(player = player)
    NextPlayerTheme(darkTheme = true) {
        Surface {
            ControlsBottomView(
                player = player,
                progressState = progressState,
                chaptersState = rememberChaptersState(
                    player = player,
                    progressState = progressState,
                ),
                videoContentScale = VideoContentScale.BEST_FIT,
                showRemainingTime = false,
                statsEnabled = false,
                onToggleTimeDisplay = {},
                onChaptersClick = {},
                onPlaylistClick = {},
                onAudioClick = {},
                onSubtitleClick = {},
                onVideoContentScaleClick = {},
                onVideoContentScaleLongClick = {},
                onPlaybackSpeedClick = {},
                onQualityClick = {},
                onStatsClick = {},
                onMoreClick = {},
                onSeek = {},
                onSeekEnd = {},
            )
        }
    }
}
