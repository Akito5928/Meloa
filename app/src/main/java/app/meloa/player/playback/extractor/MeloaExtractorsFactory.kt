package app.meloa.player.playback.extractor

import android.net.Uri
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorsFactory

/**
 * Media3's default extractors plus the containers Meloa adds (ASF/WMA, AIFF). The additions come first
 * because their signature checks are cheap and unambiguous (they never claim other containers).
 */
class MeloaExtractorsFactory : ExtractorsFactory {
    private val default = DefaultExtractorsFactory()

    override fun createExtractors(): Array<Extractor> = extras() + default.createExtractors()

    override fun createExtractors(uri: Uri, responseHeaders: Map<String, List<String>>): Array<Extractor> =
        extras() + default.createExtractors(uri, responseHeaders)

    private fun extras(): Array<Extractor> = arrayOf(AsfExtractor(), AiffExtractor(), ApeExtractor())
}
