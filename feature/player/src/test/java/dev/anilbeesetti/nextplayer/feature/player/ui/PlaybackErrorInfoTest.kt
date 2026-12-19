package dev.anilbeesetti.nextplayer.feature.player.ui

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlaybackErrorInfoTest {
    @Test
    fun mapsPlaybackErrorCodesToReadableKinds() {
        assertEquals(
            PlaybackErrorKind.NETWORK,
            PlaybackException("network", null, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED).errorKind,
        )
        assertEquals(
            PlaybackErrorKind.SOURCE,
            PlaybackException("http", null, PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS).errorKind,
        )
        assertEquals(
            PlaybackErrorKind.DECODER,
            PlaybackException("decoder", null, PlaybackException.ERROR_CODE_DECODER_INIT_FAILED).errorKind,
        )
        assertEquals(
            PlaybackErrorKind.DRM,
            PlaybackException("drm", null, PlaybackException.ERROR_CODE_DRM_LICENSE_EXPIRED).errorKind,
        )
        assertEquals(
            PlaybackErrorKind.UNSUPPORTED_FORMAT,
            PlaybackException("format", null, PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED).errorKind,
        )
        assertEquals(
            PlaybackErrorKind.RESOURCES,
            PlaybackException("memory", null, PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED).errorKind,
        )
        assertEquals(
            PlaybackErrorKind.UNKNOWN,
            PlaybackException("unknown", null, PlaybackException.ERROR_CODE_UNSPECIFIED).errorKind,
        )
    }
}
