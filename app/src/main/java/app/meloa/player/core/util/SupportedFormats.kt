package app.meloa.player.core.util

import java.util.Locale

/**
 * Which audio files Meloa tries to handle, by extension. This is only a hint for scanning and for
 * reading container details: an extension never proves that a file is playable.
 */
object SupportedFormats {
    /** Formats Media3 / Android decode on their own. */
    val platformExtensions = setOf("mp3", "flac", "wav", "aac", "m4a", "mp4", "ogg", "oga", "opus", "mka", "amr", "mid")

    /** WMA/ASF audio: needs Meloa's ASF extractor and the FFmpeg decoders. */
    val asfExtensions = setOf("wma")

    /** AIFF: Meloa's own extractor converts PCM; no FFmpeg needed. */
    val aiffExtensions = setOf("aif", "aiff", "aifc")

    /** Monkey's Audio (version 3.98+): Meloa's extractor + FFmpeg "ape" decoder. */
    val apeExtensions = setOf("ape")

    /** Extensions whose duration/tags Android's scanner usually cannot read, so Meloa reads them itself. */
    val probedExtensions = asfExtensions + aiffExtensions + apeExtensions

    fun extensionOf(fileName: String): String =
        fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)

    fun needsContainerProbe(fileName: String): Boolean = extensionOf(fileName) in probedExtensions

    fun isAsf(fileName: String) = extensionOf(fileName) in asfExtensions
    fun isAiff(fileName: String) = extensionOf(fileName) in aiffExtensions
    fun isApe(fileName: String) = extensionOf(fileName) in apeExtensions

    /** SQL fragment (for MediaStore selection) matching the probed extensions by display name. */
    fun probedExtensionsSqlClause(column: String): String =
        probedExtensions.sorted().joinToString(" OR ") { "$column LIKE '%.$it'" }
}
