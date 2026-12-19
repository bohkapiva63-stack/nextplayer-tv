package dev.anilbeesetti.nextplayer.core.media.network.datasource

import android.content.Context
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.TransferListener
import dev.anilbeesetti.nextplayer.core.media.ContentType
import dev.anilbeesetti.nextplayer.core.media.network.NetworkUri
import dev.anilbeesetti.nextplayer.core.media.network.torrent.TorrentDataSource
import dev.anilbeesetti.nextplayer.core.media.network.torrent.TorrentEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single

/**
 * The player's data source factory: Media3's own [DefaultDataSource] for local and http(s) media,
 * [NetworkDataSource] for `smb`/`ftp`/`sftp`/`webdav`, and [TorrentDataSource] for torrent URIs.
 */
@UnstableApi
@Single
class NextDataSourceFactory(
    private val context: Context,
    private val sessions: NetworkSessions,
    private val torrentEngine: TorrentEngine = TorrentEngine(context),
) : DataSource.Factory {

    override fun createDataSource(): DataSource = SchemeDispatchingDataSource(
        default = DefaultDataSource.Factory(context).createDataSource(),
        network = NetworkDataSource(sessions = sessions),
        torrent = TorrentDataSource(torrentEngine),
        torrentEngine = torrentEngine,
    )

    /** Disconnects network and torrent sessions held for playback. Call when player is released. */
    suspend fun release() {
        sessions.release()
        withContext(Dispatchers.IO) {
            torrentEngine.release()
        }
    }
}

/**
 * Picks the delegate on the first [open], since the scheme is only known then. Media3 asks the
 * factory for a source before it knows which item it will play.
 */
@UnstableApi
private class SchemeDispatchingDataSource(
    private val default: DataSource,
    private val network: DataSource,
    private val torrent: DataSource,
    private val torrentEngine: TorrentEngine,
) : DataSource {

    private var delegate: DataSource? = null

    override fun open(dataSpec: DataSpec): Long {
        val target = when {
            ContentType.fromUri(dataSpec.uri) == ContentType.TORRENT -> torrent

            NetworkUri.isNetworkUri(dataSpec.uri) -> {
                torrentEngine.stopActive()
                network
            }

            else -> {
                torrentEngine.stopActive()
                default
            }
        }
        delegate = target
        return target.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        checkNotNull(value = delegate) { "read() before open()" }.read(
            buffer,
            offset,
            length,
        )

    override fun getUri(): Uri? = delegate?.uri

    override fun close() {
        delegate?.close()
        delegate = null
    }

    override fun addTransferListener(transferListener: TransferListener) {
        default.addTransferListener(transferListener)
        network.addTransferListener(transferListener)
        torrent.addTransferListener(transferListener)
    }

    override fun getResponseHeaders(): Map<String, List<String>> =
        delegate?.responseHeaders ?: emptyMap()
}
