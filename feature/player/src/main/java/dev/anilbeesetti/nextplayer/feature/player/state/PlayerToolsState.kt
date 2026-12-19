package dev.anilbeesetti.nextplayer.feature.player.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import kotlinx.coroutines.delay

/** Sleep timer and A-B repeat points for the tools overlay. */
class PlayerToolsState {
    var sleepTimerMinutes by mutableStateOf(0)
        private set
    var pointAMs by mutableStateOf<Long?>(null)
        private set
    var pointBMs by mutableStateOf<Long?>(null)
        private set

    fun setSleepTimer(minutes: Int) {
        sleepTimerMinutes = minutes.coerceAtLeast(0)
    }

    fun setPointA(positionMs: Long) {
        val position = positionMs.coerceAtLeast(0L)
        pointAMs = position
        pointBMs?.let { b ->
            if (b <= position) pointBMs = null
        }
    }

    fun setPointB(positionMs: Long) {
        val position = positionMs.coerceAtLeast(0L)
        val a = pointAMs
        pointBMs = if (a != null && position <= a) null else position
    }

    fun clearAB() {
        pointAMs = null
        pointBMs = null
    }
}

@Composable
fun rememberPlayerToolsState(player: Player?): PlayerToolsState {
    val state = remember(player) { PlayerToolsState() }
    val minutes = state.sleepTimerMinutes
    LaunchedEffect(
        key1 = minutes,
        key2 = player,
    ) {
        if (minutes <= 0) return@LaunchedEffect
        delay(minutes * 60_000L)
        player?.pause()
        state.setSleepTimer(0)
    }
    val pointA = state.pointAMs
    val pointB = state.pointBMs
    LaunchedEffect(
        key1 = player,
        key2 = pointA,
        key3 = pointB,
    ) {
        if (player == null || pointA == null || pointB == null || pointB <= pointA) {
            return@LaunchedEffect
        }
        while (true) {
            delay(50L)
            if (player.isPlaying && player.currentPosition >= pointB) {
                player.seekTo(pointA)
                delay(250L)
            }
        }
    }
    return state
}
