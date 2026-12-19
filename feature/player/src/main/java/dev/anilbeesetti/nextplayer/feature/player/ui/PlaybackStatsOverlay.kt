package dev.anilbeesetti.nextplayer.feature.player.ui

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import dev.anilbeesetti.nextplayer.core.common.Utils
import dev.anilbeesetti.nextplayer.core.ui.R
import java.util.Locale
import kotlinx.coroutines.delay

private const val MILLIS_PER_SECOND = 1_000.0
private const val BYTES_PER_MEGABYTE = 1_000_000.0

@OptIn(UnstableApi::class)
@Composable
fun PlaybackStatsOverlay(player: Player?, visible: Boolean, modifier: Modifier = Modifier) {
    if (!visible || player == null) return

    val context = LocalContext.current
    var stats by remember(player) {
        mutableStateOf(
            readPlaybackStats(
                player = player,
                context = context,
            ),
        )
    }
    LaunchedEffect(key1 = player) {
        while (true) {
            stats = readPlaybackStats(
                player = player,
                context = context,
            )
            delay(500L)
        }
    }

    val textStyle = TextStyle(
        color = Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        fontFamily = FontFamily.Monospace,
        shadow = Shadow(
            color = Color.Black.copy(alpha = 0.85f),
            offset = Offset(
                1f,
                1f,
            ),
            blurRadius = 3f,
        ),
    )

    Column(
        modifier = modifier.padding(start = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        TextStat(
            label = stringResource(R.string.stats_buffer),
            value = stats.bufferText(),
            style = textStyle,
        )
        TextStat(
            label = stringResource(R.string.stats_resolution),
            value = stats.resolution ?: "—",
            style = textStyle,
        )
        TextStat(
            label = stringResource(R.string.stats_hdr),
            value = stats.hdr,
            style = textStyle,
        )
        TextStat(
            label = stringResource(R.string.stats_bitrate),
            value = stats.bitrate?.let { Utils.formatBitrate(bitrate = it) } ?: "—",
            style = textStyle,
        )
        stats.codec?.let {
            TextStat(
                label = stringResource(R.string.stats_codec),
                value = it,
                style = textStyle,
            )
        }
        stats.frameRate?.let {
            TextStat(
                label = stringResource(R.string.stats_fps),
                value = String.format(
                    Locale.US,
                    "%.3f",
                    it,
                ),
                style = textStyle,
            )
        }
        stats.audio?.let {
            TextStat(
                label = stringResource(R.string.stats_audio),
                value = it,
                style = textStyle,
            )
        }
        stats.display?.let {
            TextStat(
                label = stringResource(R.string.stats_display),
                value = it,
                style = textStyle,
            )
        }
        TextStat(
            label = stringResource(R.string.stats_speed),
            value = String.format(
                Locale.US,
                "%.2fx",
                stats.speed,
            ),
            style = textStyle,
        )
        TextStat(
            label = stringResource(R.string.stats_status),
            value = stringResource(stats.status.textRes),
            style = textStyle,
        )
    }
}

@Composable
private fun TextStat(label: String, value: String, style: TextStyle) {
    Text(
        text = "$label: $value",
        style = style,
    )
}

@UnstableApi
private fun readPlaybackStats(player: Player, context: android.content.Context): PlaybackStats {
    val format = player.selectedVideoFormat()
    val audioFormat = player.selectedAudioFormat()
    val videoSize = player.videoSize
    val bufferMs = (player.bufferedPosition - player.currentPosition).coerceAtLeast(0L)
    val bitrate = format?.bitrate?.takeIf { it > 0 }?.toLong()
    return PlaybackStats(
        resolution = when {
            videoSize.width > 0 && videoSize.height > 0 ->
                "${videoSize.width}×${videoSize.height}"

            format != null && format.width > 0 && format.height > 0 ->
                "${format.width}×${format.height}"

            else -> null
        },
        hdr = format.hdrLabel(),
        audio = audioFormat?.audioLabel(),
        display = context.displayModeText(),
        bitrate = bitrate,
        codec = format?.codecs,
        frameRate = format?.frameRate?.takeIf { it > 0f },
        bufferMs = bufferMs,
        bufferBytes = bitrate
            ?.let { (bufferMs / MILLIS_PER_SECOND) * it / 8.0 }
            ?.toLong(),
        speed = player.playbackParameters.speed,
        status = when {
            player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
            player.isPlaying -> PlaybackStatus.PLAYING
            else -> PlaybackStatus.PAUSED
        },
    )
}

@UnstableApi
private fun Player.selectedAudioFormat(): Format? {
    currentTracks.groups.forEach { group ->
        if (group.type != C.TRACK_TYPE_AUDIO) return@forEach
        for (index in 0 until group.length) {
            if (group.isTrackSelected(index)) return group.getTrackFormat(index)
        }
    }
    return null
}

private fun Format?.hdrLabel(): String = when {
    this == null -> "SDR"

    sampleMimeType == MimeTypes.VIDEO_DOLBY_VISION || codecs?.startsWith("dv") == true ->
        "Dolby Vision"

    colorInfo?.colorTransfer == C.COLOR_TRANSFER_ST2084 -> "HDR10"

    colorInfo?.colorTransfer == C.COLOR_TRANSFER_HLG -> "HLG"

    else -> "SDR"
}

private fun Format.audioLabel(): String {
    val codec = codecs ?: sampleMimeType?.substringAfterLast('/')?.uppercase(Locale.US) ?: "Audio"
    val channels = channelCount.takeIf { it > 0 }?.let {
        when (it) {
            6 -> "5.1"
            8 -> "7.1"
            2 -> "stereo"
            1 -> "mono"
            else -> "$it ch"
        }
    }
    return buildString {
        append(codec)
        channels?.let {
            append(" · ")
            append(it)
        }
    }
}

private fun android.content.Context.displayModeText(): String? {
    @Suppress("DEPRECATION")
    val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        this.display
    } else {
        (getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager)
            .defaultDisplay
    } ?: return null
    val mode = display.mode ?: return null
    return String.format(
        Locale.US,
        "%d×%d @ %.0f Hz",
        mode.physicalWidth,
        mode.physicalHeight,
        mode.refreshRate,
    )
}

@UnstableApi
private fun Player.selectedVideoFormat(): Format? {
    currentTracks.groups.forEach { group ->
        if (group.type != C.TRACK_TYPE_VIDEO) return@forEach
        for (index in 0 until group.length) {
            if (group.isTrackSelected(index)) return group.getTrackFormat(index)
        }
    }
    return null
}

private data class PlaybackStats(
    val resolution: String?,
    val hdr: String,
    val audio: String?,
    val display: String?,
    val bitrate: Long?,
    val codec: String?,
    val frameRate: Float?,
    val bufferMs: Long,
    val bufferBytes: Long?,
    val speed: Float,
    val status: PlaybackStatus,
) {
    fun bufferText(): String {
        val seconds = String.format(
            Locale.US,
            "%.1f",
            bufferMs / MILLIS_PER_SECOND,
        )
        val megabytes = bufferBytes?.let {
            String.format(
                Locale.US,
                "%.1f MB",
                it / BYTES_PER_MEGABYTE,
            )
        }
        return if (megabytes != null) "$seconds s · $megabytes" else "$seconds s"
    }
}

private enum class PlaybackStatus(val textRes: Int) {
    PLAYING(R.string.stats_status_playing),
    BUFFERING(R.string.stats_status_buffering),
    PAUSED(R.string.stats_status_paused),
}
