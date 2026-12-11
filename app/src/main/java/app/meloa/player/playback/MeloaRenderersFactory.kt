package app.meloa.player.playback

import android.content.Context
import android.os.Handler
import androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import app.meloa.player.core.util.AppLog

/**
 * Platform (MediaCodec) decoders first, then Meloa's FFmpeg software decoders for formats Android cannot
 * decode (WMA, and as a fallback ALAC / APE / AC-3 ...). The FFmpeg renderer is only added when the native
 * library actually loaded, so a missing or incompatible library degrades gracefully instead of crashing.
 */
class MeloaRenderersFactory(context: Context) : DefaultRenderersFactory(context) {
    override fun buildAudioRenderers(
        context: Context,
        extensionRendererMode: Int,
        mediaCodecSelector: MediaCodecSelector,
        enableDecoderFallback: Boolean,
        audioSink: AudioSink,
        eventHandler: Handler,
        eventListener: AudioRendererEventListener,
        out: ArrayList<Renderer>,
    ) {
        super.buildAudioRenderers(
            context, extensionRendererMode, mediaCodecSelector, enableDecoderFallback,
            audioSink, eventHandler, eventListener, out,
        )
        if (FfmpegSupport.isAvailable) {
            out.add(FfmpegAudioRenderer(eventHandler, eventListener, audioSink))
        } else {
            AppLog.w("FFmpeg native library is unavailable; WMA and other FFmpeg-only formats cannot be played.")
        }
    }
}

/** Single place to ask whether the FFmpeg decoders loaded (loading is attempted once). */
object FfmpegSupport {
    val isAvailable: Boolean by lazy {
        try {
            FfmpegLibrary.isAvailable()
        } catch (t: Throwable) {
            AppLog.e("FFmpeg availability check failed", t)
            false
        }
    }

    /** FFmpeg version string, or null when unavailable. */
    val version: String? by lazy {
        if (!isAvailable) null else try { FfmpegLibrary.getVersion() } catch (_: Throwable) { null }
    }
}
