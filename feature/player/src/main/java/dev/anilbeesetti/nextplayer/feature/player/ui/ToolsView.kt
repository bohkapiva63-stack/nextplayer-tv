package dev.anilbeesetti.nextplayer.feature.player.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.components.ListSectionTitle
import dev.anilbeesetti.nextplayer.core.ui.components.tvFocusRing
import dev.anilbeesetti.nextplayer.feature.player.state.PlayerToolsState
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SLEEP_TIMER_OPTIONS = listOf(
    0,
    15,
    30,
    45,
    60,
    90,
)

@Composable
fun BoxScope.ToolsView(
    modifier: Modifier = Modifier,
    show: Boolean,
    player: Player,
    toolsState: PlayerToolsState,
    bookmarks: List<Long>,
    onAddBookmark: (Long) -> Unit,
    onClearBookmarks: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    OverlayView(
        modifier = modifier,
        show = show,
        title = stringResource(R.string.tools),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(state = rememberScrollState())
                .padding(bottom = 24.dp)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ListSectionTitle(text = stringResource(R.string.sleep_timer))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SLEEP_TIMER_OPTIONS.chunked(3).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowOptions.forEach { minutes ->
                            FilledTonalButton(
                                modifier = Modifier.tvFocusRing(),
                                onClick = { toolsState.setSleepTimer(minutes) },
                                contentPadding = ButtonDefaults.ContentPadding,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (toolsState.sleepTimerMinutes == minutes) {
                                        ButtonDefaults.filledTonalButtonColors().containerColor
                                    } else {
                                        ButtonDefaults.filledTonalButtonColors().disabledContainerColor
                                    },
                                ),
                            ) {
                                Text(
                                    text = if (minutes == 0) {
                                        stringResource(R.string.sleep_timer_off)
                                    } else {
                                        stringResource(
                                            R.string.sleep_timer_minutes,
                                            minutes,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            ListSectionTitle(text = stringResource(R.string.ab_repeat))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    modifier = Modifier.tvFocusRing(),
                    onClick = { toolsState.setPointA(positionMs = player.currentPosition) },
                ) {
                    Text(text = stringResource(R.string.ab_set_a))
                }
                FilledTonalButton(
                    modifier = Modifier.tvFocusRing(),
                    onClick = { toolsState.setPointB(positionMs = player.currentPosition) },
                ) {
                    Text(text = stringResource(R.string.ab_set_b))
                }
                FilledTonalButton(
                    modifier = Modifier.tvFocusRing(),
                    onClick = toolsState::clearAB,
                ) {
                    Text(text = stringResource(R.string.ab_clear))
                }
            }
            Text(
                text = buildString {
                    append("A: ")
                    append(toolsState.pointAMs?.let(::formatTime) ?: "—")
                    append("   B: ")
                    append(toolsState.pointBMs?.let(::formatTime) ?: "—")
                },
            )

            ListSectionTitle(text = stringResource(R.string.bookmarks))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    modifier = Modifier.tvFocusRing(),
                    onClick = { onAddBookmark(player.currentPosition) },
                ) {
                    Text(text = stringResource(R.string.bookmark_add))
                }
                FilledTonalButton(
                    modifier = Modifier.tvFocusRing(),
                    onClick = onClearBookmarks,
                ) {
                    Text(text = stringResource(R.string.bookmark_clear))
                }
            }
            bookmarks.forEach { bookmark ->
                RadioButtonRow(
                    selected = false,
                    text = formatTime(bookmark),
                    onClick = {
                        player.seekTo(bookmark)
                        onDismiss()
                    },
                )
            }

            FilledTonalButton(
                modifier = Modifier.fillMaxWidth().tvFocusRing(),
                onClick = {
                    onDismiss()
                    scope.launch {
                        delay(350L)
                        context.findActivity()?.capturePlayerScreenshot { success ->
                            Toast.makeText(
                                context,
                                context.getString(
                                    if (success) {
                                        R.string.screenshot_saved
                                    } else {
                                        R.string.screenshot_failed
                                    },
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
            ) {
                Text(text = stringResource(R.string.screenshot))
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000).coerceAtLeast(0)
    return String.format(
        Locale.US,
        "%02d:%02d",
        totalSeconds / 60,
        totalSeconds % 60,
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
