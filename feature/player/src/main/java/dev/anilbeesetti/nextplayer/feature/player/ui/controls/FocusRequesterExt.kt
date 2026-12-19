package dev.anilbeesetti.nextplayer.feature.player.ui.controls

import androidx.compose.ui.focus.FocusRequester

/** Requests focus only when the target is wired up, so previews and tests keep default behavior. */
internal fun FocusRequester.tryRequestFocus(): Boolean {
    if (this === FocusRequester.Default) return false
    return runCatching { requestFocus() }.isSuccess
}
