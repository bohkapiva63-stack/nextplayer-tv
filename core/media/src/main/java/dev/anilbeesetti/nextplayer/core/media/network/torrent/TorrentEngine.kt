package dev.anilbeesetti.nextplayer.core.media.network.torrent

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import dev.anilbeesetti.nextplayer.core.media.ContentType
import org.koin.core.annotation.Single
import org.libtorrent4j.FileStorage
import org.libtorrent4j.Priority
import org.libtorrent4j.SessionManager
import org.libtorrent4j.SessionParams
import org.libtorrent4j.SettingsPack
import org.libtorrent4j.TorrentHandle
import org.libtorrent4j.TorrentInfo
import org.libtorrent4j.swig.torrent_flags_t
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Owns the libtorrent session and exposes the largest file of the active torrent as a
 * blocking, seekable file. Data is written by libtorrent into the app cache; readers wait
 * for the piece they need instead of using libtorrent's buggy TorrentInputStream.
 */
@Single
class TorrentEngine(private val context: Context) {

    private val lock = Any()
    private var session: SessionManager? = null
    private var active: ActiveTorrent? = null

    @Synchronized
    internal fun open(uri: Uri): ActiveTorrent {
        val target = normalizeTarget(uri) ?: throw IOException("Unsupported torrent URI: $uri")
        synchronized(lock) {
            active?.takeIf { it.target == target }?.let { return it }
            stopActiveLocked()
            val dir = File(context.cacheDir, STREAM_DIR).apply { mkdirs() }
            try {
                val mgr = ensureSessionLocked()
                val info = loadTorrentInfo(mgr, target, uri, dir)
                val files = info.files()
                if (files.numFiles() <= 0) throw IOException("Torrent has no files")
                val fileIndex = largestFileIndex(files)
                val priorities = Priority.array(Priority.IGNORE, files.numFiles())
                priorities[fileIndex] = Priority.DEFAULT
                mgr.download(info, dir, null, priorities, null, torrent_flags_t())
                val handle = awaitHandle(mgr, info)
                val offset = files.fileOffset(fileIndex)
                val size = files.fileSize(fileIndex)
                val pieceLength = info.pieceLength()
                if (size <= 0L || pieceLength <= 0) throw IOException("Torrent video file is empty")
                val file = File(handle.savePath(), handle.torrentFile().files().filePath(fileIndex))
                val result = ActiveTorrent(
                    target = target,
                    handle = handle,
                    file = file,
                    fileSize = size,
                    fileOffset = offset,
                    pieceLength = pieceLength,
                    firstPiece = (offset / pieceLength).toInt(),
                    lastPiece = ((offset + size - 1) / pieceLength).toInt(),
                )
                result.boostInitial()
                active = result
                return result
            } catch (e: IOException) {
                cleanupFailedOpenLocked(dir)
                throw e
            } catch (e: Exception) {
                cleanupFailedOpenLocked(dir)
                throw IOException("Torrent error: ${e.message ?: e.javaClass.simpleName}", e)
            }
        }
    }

    @Synchronized
    internal fun stopActive() {
        synchronized(lock) {
            stopActiveLocked()
        }
    }

    @Synchronized
    internal fun release() {
        synchronized(lock) {
            stopActiveLocked()
            runCatching { session?.stop() }
            session = null
            runCatching { File(context.cacheDir, STREAM_DIR).deleteRecursively() }
        }
    }

    private fun cleanupFailedOpenLocked(dir: File) {
        active?.let { runCatching { session?.remove(it.handle) } }
        active = null
        runCatching { dir.deleteRecursively() }
    }

    private fun stopActiveLocked() {
        active?.let { runCatching { session?.remove(it.handle) } }
        active = null
        runCatching { File(context.cacheDir, STREAM_DIR).deleteRecursively() }
    }

    private fun ensureSessionLocked(): SessionManager {
        session?.takeIf { it.isRunning }?.let { return it }
        val settings = SettingsPack()
            .connectionsLimit(MAX_CONNECTIONS)
            .activeDhtLimit(MAX_DHT)
            .uploadRateLimit(UPLOAD_LIMIT_BYTES)
        settings.setEnableDht(true)
        val mgr = SessionManager()
        mgr.start(SessionParams(settings))
        if (!mgr.isDhtRunning()) runCatching { mgr.startDht() }
        session = mgr
        return mgr
    }

    private fun loadTorrentInfo(
        mgr: SessionManager,
        target: String,
        uri: Uri,
        dir: File,
    ): TorrentInfo {
        val bytes = when {
            target.startsWith("magnet:", ignoreCase = true) -> {
                mgr.fetchMagnet(target, MAGNET_TIMEOUT_SECONDS, dir)
                    ?: throw IOException(
                        "Torrent metadata timeout: magnet link did not return metadata " +
                            "within ${MAGNET_TIMEOUT_SECONDS}s",
                    )
            }

            target.startsWith("http://", ignoreCase = true) ||
                target.startsWith("https://", ignoreCase = true) -> readUrl(target)

            target.startsWith("file:", ignoreCase = true) -> readUri(Uri.parse(target))

            uri.scheme.equals("content", ignoreCase = true) -> readUri(uri)

            else -> throw IOException("Unsupported torrent source: $target")
        }
        val info = TorrentInfo.bdecode(bytes)
        if (info == null || !info.isValid()) {
            throw IOException("Torrent file is invalid or damaged")
        }
        return info
    }

    private fun readUrl(url: String): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "NextPlayerTV/0.21")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("Torrent download failed: HTTP $code")
            return connection.inputStream.use { readLimited(it) }
        } finally {
            connection.disconnect()
        }
    }

    private fun readUri(uri: Uri): ByteArray {
        val stream: InputStream = if (uri.scheme.equals("content", ignoreCase = true)) {
            context.contentResolver.openInputStream(uri)
        } else {
            val path = uri.path
            if (path != null) FileInputStream(path) else context.contentResolver.openInputStream(uri)
        } ?: throw IOException("Cannot open torrent file: $uri")
        return stream.use { readLimited(it) }
    }

    private fun readLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_TORRENT_FILE_BYTES) {
                throw IOException("Torrent file is too large")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun awaitHandle(mgr: SessionManager, info: TorrentInfo): TorrentHandle {
        val deadline = SystemClock.elapsedRealtime() + HANDLE_TIMEOUT_MS
        while (true) {
            val handle = mgr.find(info.infoHash())
            if (handle != null && handle.isValid) return handle
            if (SystemClock.elapsedRealtime() >= deadline) {
                throw IOException("Torrent session did not start")
            }
            sleepInterruptibly(25)
        }
    }

    private fun sleepInterruptibly(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw InterruptedIOException("Torrent operation interrupted")
        }
    }

    internal class ActiveTorrent(
        val target: String,
        val handle: TorrentHandle,
        val file: File,
        val fileSize: Long,
        val fileOffset: Long,
        val pieceLength: Int,
        val firstPiece: Int,
        val lastPiece: Int,
    ) {
        @Volatile
        private var lastBoostedPiece = -1

        fun boostRange(startPiece: Int, count: Int) {
            if (startPiece == lastBoostedPiece) return
            lastBoostedPiece = startPiece
            val end = minOf(lastPiece, startPiece + count - 1)
            for (piece in startPiece..end) boostPiece(piece)
        }

        fun boostInitial() {
            val total = lastPiece - firstPiece + 1
            val count = minOf(8, total)
            for (i in 0 until count) boostPiece(firstPiece + i)
            for (i in 0 until count) boostPiece(lastPiece - i)
            lastBoostedPiece = firstPiece
        }

        fun waitForPiece(piece: Int) {
            val started = SystemClock.elapsedRealtime()
            var nextStatusAt = started + STATUS_INTERVAL_MS
            while (true) {
                if (Thread.currentThread().isInterrupted) {
                    throw InterruptedIOException("Torrent read interrupted")
                }
                val ready = try {
                    handle.havePiece(piece)
                } catch (e: Exception) {
                    throw IOException("Torrent stream closed", e)
                }
                if (ready) return
                try {
                    if (!handle.isValid) throw IOException("Torrent stream is no longer active")
                    val now = SystemClock.elapsedRealtime()
                    if (now >= nextStatusAt) {
                        val status = handle.status()
                        val error = status.errorCode()
                        if (error.isError) {
                            throw IOException("Torrent error: ${error.message}")
                        }
                        if (now - started >= PIECE_TIMEOUT_MS) {
                            throw IOException(
                                "Torrent timeout: no data received for a piece " +
                                    "(peers ${status.numPeers()}, seeds ${status.numSeeds()})",
                            )
                        }
                        nextStatusAt = now + STATUS_INTERVAL_MS
                    }
                } catch (e: IOException) {
                    throw e
                } catch (e: Exception) {
                    throw IOException("Torrent status unavailable", e)
                }
                try {
                    Thread.sleep(POLL_INTERVAL_MS)
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw InterruptedIOException("Torrent read interrupted")
                }
            }
        }

        private fun boostPiece(piece: Int) {
            if (piece !in firstPiece..lastPiece) return
            runCatching {
                if (!handle.havePiece(piece)) {
                    handle.piecePriority(piece, Priority.TOP_PRIORITY)
                    handle.setPieceDeadline(piece, DEADLINE_MS)
                }
            }
        }
    }

    companion object {
        private const val STREAM_DIR = "torrent-stream"
        private const val MAX_CONNECTIONS = 200
        private const val MAX_DHT = 88
        private const val UPLOAD_LIMIT_BYTES = 50 * 1024
        private const val MAGNET_TIMEOUT_SECONDS = 30
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_TORRENT_FILE_BYTES = 10L * 1024 * 1024
        private const val HANDLE_TIMEOUT_MS = 5_000L
        private const val PIECE_TIMEOUT_MS = 60_000L
        private const val STATUS_INTERVAL_MS = 500L
        private const val POLL_INTERVAL_MS = 50L
        private const val DEADLINE_MS = 1_000

        private fun largestFileIndex(files: FileStorage): Int {
            var best = 0
            var bestSize = files.fileSize(0)
            for (i in 1 until files.numFiles()) {
                val size = files.fileSize(i)
                if (size > bestSize) {
                    best = i
                    bestSize = size
                }
            }
            return best
        }

        /** Normalizes magnet, torrent:, .torrent and ?magnet= URIs to a libtorrent source. */
        fun normalizeTarget(uri: Uri): String? {
            return when (uri.scheme?.lowercase()) {
                "magnet" -> uri.toString()

                "torrent" -> {
                    val raw = uri.toString().substringAfter("torrent:", "")
                    if (raw.isBlank()) return null
                    val decoded = runCatching { Uri.decode(raw) }.getOrDefault(raw)
                    when {
                        decoded.startsWith("magnet:", true) -> decoded
                        decoded.startsWith("http://", true) -> decoded
                        decoded.startsWith("https://", true) -> decoded
                        decoded.startsWith("file:", true) -> decoded
                        else -> null
                    }
                }

                "http", "https" -> {
                    if (ContentType.fromUri(uri) == ContentType.TORRENT) {
                        uri.getQueryParameter("magnet")?.takeIf { it.startsWith("magnet:") }
                            ?: uri.toString()
                    } else {
                        null
                    }
                }

                "file", "content" -> uri.toString()
                else -> null
            }
        }
    }
}
