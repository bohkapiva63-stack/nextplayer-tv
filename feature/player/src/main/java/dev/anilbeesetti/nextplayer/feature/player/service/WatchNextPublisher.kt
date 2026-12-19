package dev.anilbeesetti.nextplayer.feature.player.service

import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.tvprovider.media.tv.TvContractCompat
import androidx.tvprovider.media.tv.WatchNextProgram
import dev.anilbeesetti.nextplayer.core.common.Logger
import java.util.concurrent.TimeUnit

/**
 * Publishes the current item to the system Watch Next ("Play Next") row on Android TV.
 * The deep link is handled by PlayerActivity via the nextplayer:// scheme.
 */
class WatchNextPublisher(private val context: Context) {

    fun canPublish(): Boolean = context.checkSelfPermission(WRITE_EPG_DATA_PERMISSION) ==
        PackageManager.PERMISSION_GRANTED

    fun publish(mediaId: String, title: String, durationMs: Long, positionMs: Long) {
        if (mediaId.isEmpty() || !canPublish()) return
        try {
            val intentUri = Uri.parse(
                "nextplayer://play?uri=${Uri.encode(mediaId)}",
            )
            val finished = durationMs > 0L && positionMs >= durationMs * 95 / 100
            if (finished) {
                deleteProgram(mediaId = mediaId)
                return
            }
            val watchNextType = if (positionMs <= 0L) {
                TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_NEW
            } else {
                TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE
            }
            val program = WatchNextProgram.Builder()
                .setType(TvContractCompat.PreviewPrograms.TYPE_MOVIE)
                .setWatchNextType(watchNextType)
                .setTitle(title)
                .setDescription(title)
                .setPosterArtUri(
                    Uri.parse("android.resource://${context.packageName}/drawable/tv_banner"),
                )
                .setIntentUri(intentUri)
                .setInternalProviderId(mediaId)
                .setDurationMillis(
                    durationMs.coerceIn(
                        0L,
                        Int.MAX_VALUE.toLong(),
                    ).toInt(),
                )
                .setLastPlaybackPositionMillis(
                    positionMs.coerceIn(
                        0L,
                        Int.MAX_VALUE.toLong(),
                    ).toInt(),
                )
                .setLastEngagementTimeUtcMillis(System.currentTimeMillis())
                .build()
            val values = program.toContentValues()
            val existingId = findProgramId(mediaId = mediaId)
            if (existingId != null) {
                context.contentResolver.update(
                    ContentUris.withAppendedId(
                        TvContractCompat.WatchNextPrograms.CONTENT_URI,
                        existingId,
                    ),
                    values,
                    null,
                    null,
                )
            } else {
                context.contentResolver.insert(
                    TvContractCompat.WatchNextPrograms.CONTENT_URI,
                    values,
                )
            }
        } catch (e: Exception) {
            Logger.logError(
                tag = TAG,
                message = "Failed to publish Watch Next: $e",
            )
        }
    }

    private fun deleteProgram(mediaId: String) {
        val id = findProgramId(mediaId = mediaId) ?: return
        context.contentResolver.delete(
            ContentUris.withAppendedId(
                TvContractCompat.WatchNextPrograms.CONTENT_URI,
                id,
            ),
            null,
            null,
        )
    }

    private fun findProgramId(mediaId: String): Long? {
        // Watch Next does not support SQL selection, so filter the rows locally.
        val projection = arrayOf(
            TvContractCompat.WatchNextPrograms._ID,
            TvContractCompat.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID,
        )
        context.contentResolver.query(
            TvContractCompat.WatchNextPrograms.CONTENT_URI,
            projection,
            null,
            null,
            null,
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms._ID)
            val providerIdIndex = cursor.getColumnIndex(
                TvContractCompat.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID,
            )
            while (cursor.moveToNext()) {
                if (providerIdIndex >= 0 && cursor.getString(providerIdIndex) == mediaId) {
                    return cursor.getLong(idIndex)
                }
            }
        }
        return null
    }

    companion object {
        private const val TAG = "WatchNextPublisher"
        private const val WRITE_EPG_DATA_PERMISSION =
            "com.android.providers.tv.permission.WRITE_EPG_DATA"

        @Suppress("unused")
        private val MIN_UPDATE_INTERVAL = TimeUnit.SECONDS.toMillis(10)
    }
}
