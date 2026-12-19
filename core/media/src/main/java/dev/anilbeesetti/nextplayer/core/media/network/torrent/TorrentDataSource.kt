package dev.anilbeesetti.nextplayer.core.media.network.torrent

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Exposes the active torrent's largest file to ExoPlayer. Reads block until the required
 * pieces are verified by libtorrent; opening a different torrent replaces the previous one.
 */
@UnstableApi
internal class TorrentDataSource(private val engine: TorrentEngine) : BaseDataSource(true) {

    private var torrent: TorrentEngine.ActiveTorrent? = null
    private var uri: Uri? = null
    private var file: RandomAccessFile? = null
    private var readPosition = 0L
    private var remaining = 0L
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        uri = dataSpec.uri
        val active = engine.open(dataSpec.uri)
        val position = dataSpec.position
        if (position < 0L || position > active.fileSize) {
            throw IOException("Torrent position $position is outside file size ${active.fileSize}")
        }
        val available = active.fileSize - position
        val requested = if (dataSpec.length == C.LENGTH_UNSET.toLong()) {
            available
        } else {
            minOf(dataSpec.length, available).coerceAtLeast(0L)
        }
        torrent = active
        readPosition = position
        remaining = requested
        opened = true
        transferStarted(dataSpec)
        return requested
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remaining <= 0L) return C.RESULT_END_OF_INPUT
        val active = checkNotNull(torrent) { "read() before open()" }
        val toRead = minOf(length.toLong(), remaining).toInt()
        val startPiece = ((active.fileOffset + readPosition) / active.pieceLength).toInt()
        val endPiece =
            ((active.fileOffset + readPosition + toRead - 1) / active.pieceLength).toInt()
        active.boostRange(startPiece, PREFETCH_PIECES)
        for (piece in startPiece..endPiece) active.waitForPiece(piece)

        val raf = file ?: try {
            RandomAccessFile(active.file, "r").also { file = it }
        } catch (e: IOException) {
            throw IOException("Torrent file is not available yet: ${active.file.name}", e)
        }
        return try {
            raf.seek(readPosition)
            val count = raf.read(buffer, offset, toRead)
            if (count < 0) {
                C.RESULT_END_OF_INPUT
            } else {
                readPosition += count
                remaining -= count
                bytesTransferred(count)
                count
            }
        } catch (e: IOException) {
            throw IOException("Failed to read torrent file: ${e.message}", e)
        }
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        try {
            file?.close()
        } catch (_: IOException) {
            // Closing is best-effort; the torrent itself stays alive for seeks.
        } finally {
            file = null
            torrent = null
            uri = null
            if (opened) {
                opened = false
                transferEnded()
            }
        }
    }

    override fun getResponseHeaders(): Map<String, List<String>> = emptyMap()

    private companion object {
        const val PREFETCH_PIECES = 5
    }
}
