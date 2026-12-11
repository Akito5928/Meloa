package app.meloa.player.playback.aiff

/** Pure-Kotlin AIFF / AIFF-C helpers (no Android dependency, JVM-testable). */
class AiffException(message: String) : Exception(message)

class AiffFormat(
    val channels: Int,
    val sampleRate: Int,
    val bitsPerSample: Int,
    val numFrames: Long,
    /** True for AIFF-C 'sowt' (little-endian PCM); plain AIFF / 'NONE' / 'twos' are big-endian. */
    val littleEndian: Boolean,
) {
    val bytesPerSample: Int get() = (bitsPerSample + 7) / 8
    val frameSize: Int get() = bytesPerSample * channels
}

object AiffParser {
    private fun u16(b: ByteArray, o: Int) = ((b[o].toInt() and 0xFF) shl 8) or (b[o + 1].toInt() and 0xFF)
    private fun u32(b: ByteArray, o: Int): Long =
        ((u16(b, o).toLong()) shl 16) or u16(b, o + 2).toLong()

    fun isForm(b: ByteArray): Boolean = b.size >= 12 &&
        String(b, 0, 4, Charsets.ISO_8859_1) == "FORM" &&
        String(b, 8, 4, Charsets.ISO_8859_1).let { it == "AIFF" || it == "AIFC" }

    fun isAifc(b: ByteArray): Boolean = String(b, 8, 4, Charsets.ISO_8859_1) == "AIFC"

    /** Converts an IEEE 754 80-bit extended precision big-endian number to a double. */
    fun extendedToDouble(b: ByteArray, o: Int): Double {
        val se = u16(b, o)
        val sign = if (se and 0x8000 != 0) -1.0 else 1.0
        val exp = se and 0x7FFF
        var mant = 0L
        for (i in 0 until 8) mant = (mant shl 8) or (b[o + 2 + i].toLong() and 0xFF)
        if (exp == 0 && mant == 0L) return 0.0
        if (exp == 0x7FFF) return Double.NaN
        // mantissa has an explicit integer bit: value = mant * 2^(exp - 16383 - 63); treat mant as unsigned
        val m = (mant ushr 1).toDouble() * 2.0 + (mant and 1L).toDouble()
        return sign * Math.scalb(m, exp - 16383 - 63)
    }

    /** [body] is the COMM chunk body. */
    fun parseComm(body: ByteArray, aifc: Boolean): AiffFormat {
        if (body.size < 18) throw AiffException("COMM chunk too short")
        val channels = u16(body, 0)
        val frames = u32(body, 2)
        val bits = u16(body, 6)
        val rate = extendedToDouble(body, 8)
        var little = false
        if (aifc) {
            if (body.size < 22) throw AiffException("AIFF-C COMM chunk too short")
            when (String(body, 18, 4, Charsets.ISO_8859_1)) {
                "NONE", "twos" -> {}
                "sowt" -> little = true
                else -> throw AiffException("Unsupported AIFF-C compression")
            }
        }
        if (channels !in 1..8) throw AiffException("Unsupported channel count $channels")
        if (bits !in listOf(8, 16, 24, 32)) throw AiffException("Unsupported sample size $bits")
        if (!(rate >= 1.0 && rate <= 768_000.0)) throw AiffException("Unsupported sample rate")
        return AiffFormat(channels, Math.round(rate).toInt(), bits, frames, little)
    }

    /**
     * Converts big-endian PCM in [buf] (length [len]) in place to the little-endian layout Android expects.
     * 8-bit AIFF is signed; Android's 8-bit PCM is unsigned, so the sign bit is flipped.
     */
    fun toAndroidPcm(buf: ByteArray, len: Int, bytesPerSample: Int, alreadyLittleEndian: Boolean) {
        when (bytesPerSample) {
            1 -> for (i in 0 until len) buf[i] = (buf[i].toInt() xor 0x80).toByte()
            2, 3, 4 -> if (!alreadyLittleEndian) {
                var i = 0
                while (i + bytesPerSample <= len) {
                    var a = i
                    var z = i + bytesPerSample - 1
                    while (a < z) {
                        val t = buf[a]; buf[a] = buf[z]; buf[z] = t
                        a++; z--
                    }
                    i += bytesPerSample
                }
            }
        }
    }
}

object AiffProbe {
    /** Scans chunks in [head] (the first bytes of the file) for COMM and returns the format, or null. */
    fun findFormat(head: ByteArray): AiffFormat? {
        if (!AiffParser.isForm(head)) return null
        val aifc = AiffParser.isAifc(head)
        var pos = 12
        while (pos + 8 <= head.size) {
            val id = String(head, pos, 4, Charsets.ISO_8859_1)
            val size = ((head[pos + 4].toLong() and 0xFF) shl 24) or ((head[pos + 5].toLong() and 0xFF) shl 16) or
                ((head[pos + 6].toLong() and 0xFF) shl 8) or (head[pos + 7].toLong() and 0xFF)
            val body = pos + 8
            if (id == "COMM") {
                if (size > 4096 || body + size > head.size) return null
                return try {
                    AiffParser.parseComm(head.copyOfRange(body, body + size.toInt()), aifc)
                } catch (_: AiffException) {
                    null
                }
            }
            val next = body + size + (size and 1L)
            if (next > head.size) return null
            pos = next.toInt()
        }
        return null
    }

    fun durationMs(f: AiffFormat): Long = f.numFrames * 1000L / f.sampleRate
}
