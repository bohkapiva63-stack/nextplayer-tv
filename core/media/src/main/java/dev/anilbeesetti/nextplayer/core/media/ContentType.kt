package dev.anilbeesetti.nextplayer.core.media

import android.net.Uri
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import dev.anilbeesetti.nextplayer.core.model.PlayerPreferences

/**
 * Detects content type from URI to apply optimal playback settings.
 * Torrent streams need much larger buffers because data arrives in random pieces from peers.
 */
enum class ContentType {
    /** Regular HTTP/HTTPS progressive download or HLS/DASH */
    STANDARD_STREAM,

    /** Local file playback */
    LOCAL_FILE,

    /** Network shares (SMB/FTP/SFTP/WebDAV) */
    NETWORK_SHARE,

    /** Torrent streams (magnet links, .torrent files, torrent: scheme) */
    TORRENT,

    /** Unknown/other */
    UNKNOWN,
    ;

    companion object {
        private const val TORRENT_SCHEME = "torrent"
        private const val MAGNET_SCHEME = "magnet"

        fun fromUri(uri: Uri?): ContentType {
            val scheme = uri?.scheme?.lowercase() ?: return UNKNOWN
            return when (scheme) {
                "file" -> LOCAL_FILE

                "http", "https" -> when {
                    uri.path?.endsWith(
                        ".torrent",
                        ignoreCase = true,
                    ) == true -> TORRENT

                    uri.getQueryParameter("magnet") != null -> TORRENT

                    else -> STANDARD_STREAM
                }

                MAGNET_SCHEME -> TORRENT

                TORRENT_SCHEME -> TORRENT

                "smb", "ftp", "sftp", "webdav", "webdavs" -> NETWORK_SHARE

                else -> UNKNOWN
            }
        }

        fun fromMediaItem(mediaItem: MediaItem?): ContentType {
            if (mediaItem == null) return UNKNOWN
            val uri = mediaItem.localConfiguration?.uri ?: mediaItem.mediaId.toUri()
            return fromUri(uri)
        }

        fun fromMediaItemWithPrefs(mediaItem: MediaItem?, prefs: PlayerPreferences): ContentType {
            val type = fromMediaItem(mediaItem)
            // If torrent mode is disabled, treat torrent as a standard stream.
            return if (type == TORRENT && !prefs.enableTorrentMode) STANDARD_STREAM else type
        }
    }
}

/**
 * Optimal buffer settings per content type.
 * These are applied dynamically based on detected content type.
 */
data class BufferProfile(
    val bufferForPlaybackSeconds: Int,
    val bufferForPlaybackAfterRebufferSeconds: Int,
    val maxBufferSeconds: Int,
    val prioritizeTimeOverSize: Boolean = true,
) {
    companion object {
        /** Standard HTTP/HTTPS/HLS/DASH streams */
        val STANDARD = BufferProfile(
            bufferForPlaybackSeconds = 10,
            bufferForPlaybackAfterRebufferSeconds = 5,
            maxBufferSeconds = 120,
        )

        /** Local files - minimal buffering needed */
        val LOCAL = BufferProfile(
            bufferForPlaybackSeconds = 2,
            bufferForPlaybackAfterRebufferSeconds = 2,
            maxBufferSeconds = 30,
        )

        /** Network shares (SMB/FTP/SFTP/WebDAV) - moderate latency */
        val NETWORK_SHARE = BufferProfile(
            bufferForPlaybackSeconds = 15,
            bufferForPlaybackAfterRebufferSeconds = 10,
            maxBufferSeconds = 180,
        )

        /**
         * Torrent streams - data arrives in random pieces, so large buffers are required.
         * No bitrate or quality restriction is applied: the user keeps full quality.
         */
        val TORRENT = BufferProfile(
            bufferForPlaybackSeconds = 30,
            bufferForPlaybackAfterRebufferSeconds = 15,
            maxBufferSeconds = 300,
        )

        /** Unknown - conservative defaults */
        val DEFAULT = STANDARD

        fun fromPreferences(prefs: PlayerPreferences): BufferProfile = BufferProfile(
            bufferForPlaybackSeconds = prefs.bufferForPlaybackSeconds,
            bufferForPlaybackAfterRebufferSeconds = prefs.bufferForPlaybackAfterRebufferSeconds,
            maxBufferSeconds = prefs.maxBufferSeconds,
            prioritizeTimeOverSize = true,
        )

        fun fromPreferences(
            prefs: PlayerPreferences,
            contentType: ContentType,
        ): BufferProfile {
            if (!prefs.autoBuffer) return fromPreferences(prefs)
            val ceiling = prefs.maxBufferSeconds.coerceAtLeast(1)
            val base = DEFAULT.forContentType(contentType)
            val maxBuffer = minOf(base.maxBufferSeconds, ceiling)
            return base.copy(
                bufferForPlaybackSeconds =
                    base.bufferForPlaybackSeconds.coerceAtMost(maxBuffer),
                bufferForPlaybackAfterRebufferSeconds =
                    base.bufferForPlaybackAfterRebufferSeconds.coerceAtMost(maxBuffer),
                maxBufferSeconds = maxBuffer,
            )
        }
    }

    fun forContentType(type: ContentType): BufferProfile = when (type) {
        ContentType.STANDARD_STREAM -> STANDARD
        ContentType.LOCAL_FILE -> LOCAL
        ContentType.NETWORK_SHARE -> NETWORK_SHARE
        ContentType.TORRENT -> TORRENT
        ContentType.UNKNOWN -> DEFAULT
    }
}
