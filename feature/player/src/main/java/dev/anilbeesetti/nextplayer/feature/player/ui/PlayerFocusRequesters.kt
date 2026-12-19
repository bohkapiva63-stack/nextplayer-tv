package dev.anilbeesetti.nextplayer.feature.player.ui

import androidx.compose.runtime.Stable
import androidx.compose.ui.focus.FocusRequester

/** Shared D-pad focus targets used to keep every player control reachable with a TV remote. */
@Stable
class PlayerFocusRequesters {
    val back = FocusRequester()
    val middle = FocusRequester()
    val time = FocusRequester()
    val seekbar = FocusRequester()
    val bottom = FocusRequester()
    val chapters = FocusRequester()
    val audio = FocusRequester()
    val subtitle = FocusRequester()
    val playbackSpeed = FocusRequester()
    val contentScale = FocusRequester()
    val quality = FocusRequester()
    val more = FocusRequester()
}
