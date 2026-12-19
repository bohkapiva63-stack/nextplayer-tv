package dev.anilbeesetti.nextplayer.feature.player.service

import androidx.media3.common.C
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.analytics.PlayerId
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.TrackGroupArray
import androidx.media3.exoplayer.trackselection.ExoTrackSelection
import androidx.media3.exoplayer.upstream.Allocator
import androidx.media3.exoplayer.upstream.DefaultAllocator
import dev.anilbeesetti.nextplayer.core.media.BufferProfile

/**
 * A [LoadControl] whose buffer thresholds can change while playback is running.
 *
 * Media3 has no runtime setter for a player's load control, so this wrapper delegates every
 * interface call to a [DefaultLoadControl] and swaps that delegate when the content profile
 * changes (torrent, network share, local). All delegates share one [DefaultAllocator]: the
 * player keeps handing back segments it allocated before the swap, so the allocator must
 * survive it. Every interface method is forwarded, because the interface defaults throw
 * [IllegalStateException].
 */
@UnstableApi
class MutableLoadControl(
    bufferForPlaybackSeconds: Int,
    bufferForPlaybackAfterRebufferSeconds: Int,
    maxBufferSeconds: Int,
    prioritizeTimeOverSize: Boolean = true,
) : LoadControl {

    private val sharedAllocator = DefaultAllocator(
        true,
        C.DEFAULT_BUFFER_SEGMENT_SIZE,
    )

    @Volatile
    private var currentProfile: BufferProfile = normalize(
        BufferProfile(
            bufferForPlaybackSeconds = bufferForPlaybackSeconds,
            bufferForPlaybackAfterRebufferSeconds = bufferForPlaybackAfterRebufferSeconds,
            maxBufferSeconds = maxBufferSeconds,
            prioritizeTimeOverSize = prioritizeTimeOverSize,
        ),
    )

    @Volatile
    private var delegate: DefaultLoadControl = build(profile = currentProfile)

    /** Applies new thresholds without dropping what is already buffered. */
    @Synchronized
    fun applyProfile(profile: BufferProfile) {
        val normalized = normalize(profile)
        if (normalized == currentProfile) return
        currentProfile = normalized
        delegate = build(profile = normalized)
    }

    private fun normalize(profile: BufferProfile): BufferProfile {
        val maxBuffer = profile.maxBufferSeconds.coerceAtLeast(1)
        return profile.copy(
            bufferForPlaybackSeconds = profile.bufferForPlaybackSeconds.coerceIn(
                1,
                maxBuffer,
            ),
            bufferForPlaybackAfterRebufferSeconds =
                profile.bufferForPlaybackAfterRebufferSeconds.coerceIn(
                    1,
                    maxBuffer,
                ),
            maxBufferSeconds = maxBuffer,
        )
    }

    private fun build(profile: BufferProfile): DefaultLoadControl {
        val maxMs = profile.maxBufferSeconds * 1000
        return DefaultLoadControl.Builder()
            .setAllocator(sharedAllocator)
            .setBufferDurationsMs(
                maxOf(
                    maxMs / 2,
                    profile.bufferForPlaybackSeconds * 1000,
                    profile.bufferForPlaybackAfterRebufferSeconds * 1000,
                ),
                maxMs,
                profile.bufferForPlaybackSeconds * 1000,
                profile.bufferForPlaybackAfterRebufferSeconds * 1000,
            )
            .setPrioritizeTimeOverSizeThresholds(profile.prioritizeTimeOverSize)
            .build()
    }

    override fun getAllocator(playerId: PlayerId): Allocator = delegate.getAllocator(playerId)

    override fun getBackBufferDurationUs(playerId: PlayerId): Long =
        delegate.getBackBufferDurationUs(playerId)

    override fun getBackBufferDurationUs(): Long = delegate.getBackBufferDurationUs()

    override fun retainBackBufferFromKeyframe(playerId: PlayerId): Boolean =
        delegate.retainBackBufferFromKeyframe(playerId)

    override fun retainBackBufferFromKeyframe(): Boolean = delegate.retainBackBufferFromKeyframe()

    override fun shouldStartPlayback(parameters: LoadControl.Parameters): Boolean =
        delegate.shouldStartPlayback(parameters)

    override fun shouldStartPlayback(
        timeline: Timeline,
        mediaPeriodId: MediaSource.MediaPeriodId,
        bufferedDurationUs: Long,
        playbackSpeed: Float,
        rebuffered: Boolean,
        targetLiveOffsetUs: Long,
    ): Boolean = delegate.shouldStartPlayback(
        timeline,
        mediaPeriodId,
        bufferedDurationUs,
        playbackSpeed,
        rebuffered,
        targetLiveOffsetUs,
    )

    override fun shouldStartPlayback(
        bufferedDurationUs: Long,
        playbackSpeed: Float,
        rebuffered: Boolean,
        targetLiveOffsetUs: Long,
    ): Boolean = delegate.shouldStartPlayback(
        bufferedDurationUs,
        playbackSpeed,
        rebuffered,
        targetLiveOffsetUs,
    )

    override fun shouldContinueLoading(parameters: LoadControl.Parameters): Boolean =
        delegate.shouldContinueLoading(parameters)

    override fun shouldContinueLoading(
        bufferedDurationUs: Long,
        targetLiveOffsetUs: Long,
        playbackSpeed: Float,
    ): Boolean = delegate.shouldContinueLoading(
        bufferedDurationUs,
        targetLiveOffsetUs,
        playbackSpeed,
    )

    override fun shouldContinuePreloading(
        playerId: PlayerId,
        timeline: Timeline,
        mediaPeriodId: MediaSource.MediaPeriodId,
        bufferedDurationUs: Long,
    ): Boolean = delegate.shouldContinuePreloading(
        playerId,
        timeline,
        mediaPeriodId,
        bufferedDurationUs,
    )

    override fun onPrepared(playerId: PlayerId) = delegate.onPrepared(playerId)

    override fun onPrepared() = delegate.onPrepared()

    override fun onStopped(playerId: PlayerId) = delegate.onStopped(playerId)

    override fun onStopped() = delegate.onStopped()

    override fun onReleased(playerId: PlayerId) = delegate.onReleased(playerId)

    override fun onReleased() = delegate.onReleased()

    override fun onTracksSelected(
        parameters: LoadControl.Parameters,
        trackGroups: TrackGroupArray,
        trackSelections: Array<out ExoTrackSelection>,
    ) = delegate.onTracksSelected(
        parameters,
        trackGroups,
        trackSelections,
    )

    override fun onTracksSelected(
        playerId: PlayerId,
        timeline: Timeline,
        mediaPeriodId: MediaSource.MediaPeriodId,
        renderers: Array<out Renderer>,
        trackGroups: TrackGroupArray,
        trackSelections: Array<out ExoTrackSelection>,
    ) = delegate.onTracksSelected(
        playerId,
        timeline,
        mediaPeriodId,
        renderers,
        trackGroups,
        trackSelections,
    )

    override fun onTracksSelected(
        timeline: Timeline,
        mediaPeriodId: MediaSource.MediaPeriodId,
        renderers: Array<out Renderer>,
        trackGroups: TrackGroupArray,
        trackSelections: Array<out ExoTrackSelection>,
    ) = delegate.onTracksSelected(
        timeline,
        mediaPeriodId,
        renderers,
        trackGroups,
        trackSelections,
    )

    override fun onTracksSelected(
        renderers: Array<out Renderer>,
        trackGroups: TrackGroupArray,
        trackSelections: Array<out ExoTrackSelection>,
    ) = delegate.onTracksSelected(
        renderers,
        trackGroups,
        trackSelections,
    )
}
