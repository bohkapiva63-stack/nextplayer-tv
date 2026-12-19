package dev.anilbeesetti.nextplayer.core.media

import android.net.Uri
import androidx.media3.common.MediaItem
import dev.anilbeesetti.nextplayer.core.model.PlayerPreferences
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ContentTypeTest {

    private val defaultPrefs = PlayerPreferences()
    private val torrentModeOffPrefs = PlayerPreferences(enableTorrentMode = false)

    @Test
    fun `detect magnet uri as torrent`() {
        val uri = Uri.parse("magnet:?xt=urn:btih:12345")
        assertEquals(
            ContentType.TORRENT,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect torrent scheme as torrent`() {
        val uri = Uri.parse("torrent:?magnet=...")
        assertEquals(
            ContentType.TORRENT,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect torrent file extension as torrent`() {
        val uri = Uri.parse("https://example.com/video.torrent")
        assertEquals(
            ContentType.TORRENT,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect magnet query param as torrent`() {
        val uri = Uri.parse("https://example.com/stream?magnet=1")
        assertEquals(
            ContentType.TORRENT,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect http as standard stream`() {
        val uri = Uri.parse("https://example.com/video.mp4")
        assertEquals(
            ContentType.STANDARD_STREAM,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect hls as standard stream`() {
        val uri = Uri.parse("https://example.com/video.m3u8")
        assertEquals(
            ContentType.STANDARD_STREAM,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect dash as standard stream`() {
        val uri = Uri.parse("https://example.com/video.mpd")
        assertEquals(
            ContentType.STANDARD_STREAM,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect local file as local`() {
        val uri = Uri.parse("file:///storage/emulated/0/Movies/video.mp4")
        assertEquals(
            ContentType.LOCAL_FILE,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect smb as network share`() {
        val uri = Uri.parse("smb://192.168.1.100/share/video.mp4")
        assertEquals(
            ContentType.NETWORK_SHARE,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect ftp as network share`() {
        val uri = Uri.parse("ftp://user:pass@server/video.mp4")
        assertEquals(
            ContentType.NETWORK_SHARE,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect sftp as network share`() {
        val uri = Uri.parse("sftp://user@server/video.mp4")
        assertEquals(
            ContentType.NETWORK_SHARE,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `detect webdav as network share`() {
        val uri = Uri.parse("webdav://server/path/video.mp4")
        assertEquals(
            ContentType.NETWORK_SHARE,
            ContentType.fromUri(uri),
        )
    }

    @Test
    fun `torrent mode disabled treats torrent as standard`() {
        val uri = Uri.parse("magnet:?xt=urn:btih:12345")
        val mediaItem = MediaItem.fromUri(uri)
        assertEquals(
            ContentType.STANDARD_STREAM,
            ContentType.fromMediaItemWithPrefs(
                mediaItem,
                torrentModeOffPrefs,
            ),
        )
    }

    @Test
    fun `torrent mode enabled treats torrent as torrent`() {
        val uri = Uri.parse("magnet:?xt=urn:btih:12345")
        val mediaItem = MediaItem.fromUri(uri)
        assertEquals(
            ContentType.TORRENT,
            ContentType.fromMediaItemWithPrefs(
                mediaItem,
                defaultPrefs,
            ),
        )
    }

    @Test
    fun `buffer profile torrent has large buffers`() {
        val profile = BufferProfile.TORRENT
        assertEquals(
            30,
            profile.bufferForPlaybackSeconds,
        )
        assertEquals(
            15,
            profile.bufferForPlaybackAfterRebufferSeconds,
        )
        assertEquals(
            300,
            profile.maxBufferSeconds,
        )
        assertEquals(
            true,
            profile.prioritizeTimeOverSize,
        )
    }

    @Test
    fun `buffer profile local has small buffers`() {
        val profile = BufferProfile.LOCAL
        assertEquals(
            2,
            profile.bufferForPlaybackSeconds,
        )
        assertEquals(
            2,
            profile.bufferForPlaybackAfterRebufferSeconds,
        )
        assertEquals(
            30,
            profile.maxBufferSeconds,
        )
    }

    @Test
    fun `buffer profile standard has moderate buffers`() {
        val profile = BufferProfile.STANDARD
        assertEquals(
            10,
            profile.bufferForPlaybackSeconds,
        )
        assertEquals(
            5,
            profile.bufferForPlaybackAfterRebufferSeconds,
        )
        assertEquals(
            120,
            profile.maxBufferSeconds,
        )
    }

    @Test
    fun `smart buffer picks per source profile under max ceiling`() {
        assertEquals(
            BufferProfile(2, 2, 30),
            BufferProfile.fromPreferences(defaultPrefs, ContentType.LOCAL_FILE),
        )
        assertEquals(
            BufferProfile(10, 5, 120),
            BufferProfile.fromPreferences(defaultPrefs, ContentType.STANDARD_STREAM),
        )
        assertEquals(
            BufferProfile(15, 10, 120),
            BufferProfile.fromPreferences(defaultPrefs, ContentType.NETWORK_SHARE),
        )
        assertEquals(
            BufferProfile(30, 15, 120),
            BufferProfile.fromPreferences(defaultPrefs, ContentType.TORRENT),
        )
    }

    @Test
    fun `smart buffer clamps thresholds to max ceiling`() {
        val prefs = PlayerPreferences(autoBuffer = true, maxBufferSeconds = 10)

        assertEquals(
            BufferProfile(10, 10, 10),
            BufferProfile.fromPreferences(prefs, ContentType.TORRENT),
        )
    }

    @Test
    fun `manual buffer uses user values regardless of source`() {
        val prefs = PlayerPreferences(
            autoBuffer = false,
            bufferForPlaybackSeconds = 7,
            bufferForPlaybackAfterRebufferSeconds = 4,
            maxBufferSeconds = 90,
        )

        assertEquals(
            BufferProfile(7, 4, 90),
            BufferProfile.fromPreferences(prefs, ContentType.TORRENT),
        )
    }
}
