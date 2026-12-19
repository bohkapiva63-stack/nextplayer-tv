package dev.anilbeesetti.nextplayer.feature.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Display
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import dev.anilbeesetti.nextplayer.core.common.extensions.isTelevision
import kotlin.math.abs

private const val REFRESH_RATE_TOLERANCE = 0.75f

/**
 * Matches the TV's display refresh rate to the frame rate of the selected video track so 24p
 * content does not judder on a 60 Hz panel. No-op on phones and when disabled.
 */
@OptIn(UnstableApi::class)
@Composable
fun FrameRateMatchingEffect(player: Player?, enabled: Boolean) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() } ?: return
    val isTv = remember(context) { context.isTelevision }
    val controller = remember(activity) { DisplayModeController(activity = activity) }
    var frameRate by remember(player) { mutableStateOf<Float?>(value = null) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                frameRate = tracks.selectedVideoFrameRate()
            }

            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                frameRate = player?.currentTracks?.selectedVideoFrameRate() ?: frameRate
            }
        }
        player?.addListener(listener)
        frameRate = player?.currentTracks?.selectedVideoFrameRate()
        onDispose {
            player?.removeListener(listener)
            controller.restore()
        }
    }

    LaunchedEffect(
        enabled,
        isTv,
        frameRate,
    ) {
        if (!enabled || !isTv) {
            controller.restore()
            return@LaunchedEffect
        }
        val rate = frameRate?.takeIf { it > 0f }
        if (rate == null) {
            controller.restore()
        } else {
            controller.apply(frameRate = rate)
        }
    }
}

@OptIn(UnstableApi::class)
private fun androidx.media3.common.Tracks.selectedVideoFrameRate(): Float? {
    groups.forEach { group ->
        if (group.type != C.TRACK_TYPE_VIDEO) return@forEach
        for (index in 0 until group.length) {
            if (group.isTrackSelected(index)) {
                return group.getTrackFormat(index).frameRate.takeIf { it > 0f }
            }
        }
    }
    return null
}

@OptIn(UnstableApi::class)
private class DisplayModeController(private val activity: Activity) {
    private val windowManager = activity.windowManager
    private val originalModeId = activity.window.attributes.preferredDisplayModeId
    private var appliedModeId = originalModeId

    fun apply(frameRate: Float) {
        val display = currentDisplay() ?: return
        val currentMode = display.mode ?: return
        val modes = display.supportedModes
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .ifEmpty { display.supportedModes.toList() }
        if (modes.isEmpty()) return

        val targets = preferredRefreshTargets(frameRate = frameRate)
        val best = modes.minByOrNull { mode ->
            targets.minOf { target -> abs(mode.refreshRate - target) }
        } ?: return

        val matchesFrameRate = targets.any { target ->
            abs(best.refreshRate - target) <= REFRESH_RATE_TOLERANCE
        }
        if (!matchesFrameRate) {
            restore()
            return
        }
        if (abs(currentMode.refreshRate - best.refreshRate) <= REFRESH_RATE_TOLERANCE) return
        if (best.modeId == appliedModeId) return

        appliedModeId = best.modeId
        activity.window.attributes = activity.window.attributes.apply {
            preferredDisplayModeId = best.modeId
        }
    }

    fun restore() {
        if (appliedModeId == originalModeId) return
        appliedModeId = originalModeId
        activity.window.attributes = activity.window.attributes.apply {
            preferredDisplayModeId = originalModeId
        }
    }

    @Suppress("DEPRECATION")
    private fun currentDisplay(): Display? = windowManager.defaultDisplay
}

private fun preferredRefreshTargets(frameRate: Float): List<Float> = when {
    abs(frameRate - 23.976f) <= 0.2f || abs(frameRate - 24f) <= 0.2f ->
        listOf(
            23.976f,
            24f,
        )

    abs(frameRate - 25f) <= 0.2f -> listOf(
        50f,
        25f,
    )

    abs(frameRate - 29.97f) <= 0.2f -> listOf(
        59.94f,
        60f,
    )

    abs(frameRate - 30f) <= 0.2f -> listOf(60f)

    abs(frameRate - 50f) <= 0.2f -> listOf(50f)

    abs(frameRate - 59.94f) <= 0.3f || abs(frameRate - 60f) <= 0.3f ->
        listOf(
            59.94f,
            60f,
        )

    else -> listOf(
        frameRate,
        frameRate * 2f,
    )
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
