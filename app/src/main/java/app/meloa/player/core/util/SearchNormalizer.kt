package app.meloa.player.core.util

import java.text.Normalizer
import java.util.Locale

/**
 * Normalization for search: NFKC (full/half width, composed dakuten), lower case,
 * and katakana folded to hiragana so that the same word matches in either script.
 */
object SearchNormalizer {
    fun normalize(input: String): String {
        val n = Normalizer.normalize(input, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
        val sb = StringBuilder(n.length)
        for (ch in n) {
            sb.append(if (ch in '\u30A1'..'\u30F6') (ch.code - 0x60).toChar() else ch)
        }
        return sb.toString()
    }

    fun tokens(query: String): List<String> =
        normalize(query).split(' ', '\t').filter { it.isNotBlank() }

    fun matches(normalizedText: String, tokens: List<String>): Boolean =
        tokens.isNotEmpty() && tokens.all { normalizedText.contains(it) }
}
