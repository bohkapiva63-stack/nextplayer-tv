package dev.anilbeesetti.nextplayer.feature.player.ui

import androidx.media3.common.PlaybackException
import dev.anilbeesetti.nextplayer.core.ui.R as coreUiR

internal enum class PlaybackErrorKind(val reasonRes: Int) {
    NETWORK(coreUiR.string.playback_error_network),
    SOURCE(coreUiR.string.playback_error_source),
    DECODER(coreUiR.string.playback_error_decoder),
    DRM(coreUiR.string.playback_error_drm),
    UNSUPPORTED_FORMAT(coreUiR.string.playback_error_unsupported_format),
    RESOURCES(coreUiR.string.playback_error_resources),
    UNKNOWN(coreUiR.string.unknown_error),
}

internal val PlaybackException.errorKind: PlaybackErrorKind
    get() = when (errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_TIMEOUT,
        -> PlaybackErrorKind.NETWORK

        PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
        PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED,
        PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
        PlaybackException.ERROR_CODE_PERMISSION_DENIED,
        PlaybackException.ERROR_CODE_AUTHENTICATION_EXPIRED,
        PlaybackException.ERROR_CODE_PREMIUM_ACCOUNT_REQUIRED,
        PlaybackException.ERROR_CODE_CONCURRENT_STREAM_LIMIT,
        PlaybackException.ERROR_CODE_PARENTAL_CONTROL_RESTRICTED,
        PlaybackException.ERROR_CODE_NOT_AVAILABLE_IN_REGION,
        PlaybackException.ERROR_CODE_SKIP_LIMIT_REACHED,
        PlaybackException.ERROR_CODE_SETUP_REQUIRED,
        -> PlaybackErrorKind.SOURCE

        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
        PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED,
        PlaybackException.ERROR_CODE_AUDIO_TRACK_OFFLOAD_INIT_FAILED,
        PlaybackException.ERROR_CODE_AUDIO_TRACK_OFFLOAD_WRITE_FAILED,
        PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSOR_INIT_FAILED,
        PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED,
        -> PlaybackErrorKind.DECODER

        PlaybackException.ERROR_CODE_DRM_UNSPECIFIED,
        PlaybackException.ERROR_CODE_DRM_PROVISIONING_FAILED,
        PlaybackException.ERROR_CODE_DRM_CONTENT_ERROR,
        PlaybackException.ERROR_CODE_DRM_LICENSE_ACQUISITION_FAILED,
        PlaybackException.ERROR_CODE_DRM_DISALLOWED_OPERATION,
        PlaybackException.ERROR_CODE_DRM_SYSTEM_ERROR,
        PlaybackException.ERROR_CODE_DRM_DEVICE_REVOKED,
        PlaybackException.ERROR_CODE_DRM_LICENSE_EXPIRED,
        -> PlaybackErrorKind.DRM

        PlaybackException.ERROR_CODE_NOT_SUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DRM_SCHEME_UNSUPPORTED,
        -> PlaybackErrorKind.UNSUPPORTED_FORMAT

        PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED,
        -> PlaybackErrorKind.RESOURCES

        else -> PlaybackErrorKind.UNKNOWN
    }
