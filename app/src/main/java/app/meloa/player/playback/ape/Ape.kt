package app.meloa.player.playback.ape

/**
 * Pure-Kotlin Monkey's Audio (.ape) container parsing, ported from FFmpeg's libavformat/ape.c.
 * Only file versions 3.98 and newer (descriptor-based header) are supported; older files are rejected.
 * No Android dependency so it can be unit-tested on the JVM.
 */
class ApeException(message: String) : Exception(message)

class ApeFrame(
    /** Absolute file position of the first byte to read (already aligned back by [skip]). */
    val position: Long,
    /** Number of bytes to read from [position] (already includes [skip] and 4-byte rounding). */
    val size: Int,
    /** Bytes the decoder must skip at the start of the frame data. */
    val skip: Int,
    val blocks: Int,
)

class ApeHeader(
    val version: Int,
    val compressionType: Int,
    val formatFlags: Int,
    val bitsPerSample: Int,
    val channels: Int,
    val sampleRate: Int,
    val blocksPerFrame: Int,
    val totalSamples: Long,
    val frames: List<ApeFrame>,
) {
    val durationMs: Long get() = totalSamples * 1000L / sampleRate

    /** Extradata the FFmpeg APE decoder expects: version, compression level, flags (little-endian shorts). */
    fun extraData(): ByteArray = byteArrayOf(
        version.toByte(), (version shr 8).toByte(),
        compressionType.toByte(), (compressionType shr 8).toByte(),
        formatFlags.toByte(), (formatFlags shr 8).toByte(),
    )
}

object ApeParser {
    const val MIN_VERSION = 3980
    const val MAX_VERSION = 3990
    const val DESCRIPTOR_SIZE = 52
    private const val HEADER_SIZE = 24
    const val MAX_TABLE_BYTES = 16 * 1024 * 1024

    private fun u16(b: ByteArray, o: Int) = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)
    private fun u32(b: ByteArray, o: Int): Long = u16(b, o).toLong() or (u16(b, o + 2).toLong() shl 16)

    fun isApe(b: ByteArray): Boolean = b.size >= 4 && b[0] == 'M'.code.toByte() && b[1] == 'A'.code.toByte() &&
        b[2] == 'C'.code.toByte() && b[3] == ' '.code.toByte()

    /** Number of bytes needed after the 52-byte descriptor: remaining descriptor + header + seek table. */
    fun bytesAfterDescriptor(descriptor: ByteArray): Int {
        if (descriptor.size < DESCRIPTOR_SIZE || !isApe(descriptor)) throw ApeException("Not an APE file")
        val version = u16(descriptor, 4)
        if (version < MIN_VERSION || version > MAX_VERSION) throw ApeException("Unsupported APE version $version")
        val descriptorLength = u32(descriptor, 8)
        val headerLength = u32(descriptor, 12)
        val seekTableLength = u32(descriptor, 16)
        if (descriptorLength < DESCRIPTOR_SIZE || headerLength < HEADER_SIZE) throw ApeException("Invalid APE header")
        val total = (descriptorLength - DESCRIPTOR_SIZE) + headerLength + seekTableLength
        if (total > MAX_TABLE_BYTES) throw ApeException("APE header too large")
        return total.toInt()
    }

    /**
     * [head] = descriptor (52 bytes) followed by the bytes counted by [bytesAfterDescriptor].
     * [fileLength] is used to size the last frame (-1 if unknown).
     */
    fun parse(head: ByteArray, fileLength: Long): ApeHeader {
        val after = bytesAfterDescriptor(head)
        if (head.size < DESCRIPTOR_SIZE + after) throw ApeException("Truncated APE header")
        val version = u16(head, 4)
        val descriptorLength = u32(head, 8).toInt()
        val headerLength = u32(head, 12).toInt()
        val seekTableLength = u32(head, 16).toInt()
        val wavHeaderLength = u32(head, 20)
        val wavTailLength = u32(head, 32)

        val h = descriptorLength            // header starts here
        val compression = u16(head, h)
        val flags = u16(head, h + 2)
        val blocksPerFrame = u32(head, h + 4)
        val finalFrameBlocks = u32(head, h + 8)
        val totalFrames = u32(head, h + 12)
        val bps = u16(head, h + 16)
        val channels = u16(head, h + 18)
        val sampleRate = u32(head, h + 20)

        if (totalFrames <= 0 || totalFrames > 4_000_000) throw ApeException("Invalid frame count")
        if (channels !in 1..2) throw ApeException("Unsupported APE channel count $channels")
        if (bps != 8 && bps != 16 && bps != 24 && bps != 32) throw ApeException("Unsupported APE bit depth $bps")
        if (sampleRate !in 1..768_000) throw ApeException("Invalid sample rate")
        if (blocksPerFrame <= 0 || finalFrameBlocks < 0 || finalFrameBlocks > blocksPerFrame) throw ApeException("Invalid block counts")
        if (seekTableLength / 4 < totalFrames) throw ApeException("APE seek table shorter than frame count")

        val n = totalFrames.toInt()
        val tableOffset = descriptorLength + headerLength
        val firstFrame = descriptorLength.toLong() + headerLength + seekTableLength + wavHeaderLength
        val pos = LongArray(n)
        pos[0] = firstFrame
        for (i in 1 until n) pos[i] = u32(head, tableOffset + 4 * i)
        val rawSize = LongArray(n)
        val skip = IntArray(n)
        for (i in 1 until n) {
            rawSize[i - 1] = pos[i] - pos[i - 1]
            skip[i] = ((pos[i] - pos[0]) and 3L).toInt()
            if (rawSize[i - 1] <= 0) throw ApeException("APE seek table is not increasing")
        }
        var finalSize = if (fileLength > 0) fileLength - pos[n - 1] - wavTailLength else 0L
        if (fileLength > 0) finalSize -= finalSize and 3L
        if (fileLength <= 0 || finalSize <= 0) finalSize = finalFrameBlocks * 8
        rawSize[n - 1] = finalSize

        val frames = ArrayList<ApeFrame>(n)
        for (i in 0 until n) {
            var p = pos[i]
            var s = rawSize[i]
            if (skip[i] != 0) { p -= skip[i]; s += skip[i] }
            if (s > Int.MAX_VALUE - 8) throw ApeException("Invalid APE frame size")
            val rounded = ((s + 3) and 3L.inv()).toInt()
            frames += ApeFrame(p, rounded, skip[i], if (i == n - 1) finalFrameBlocks.toInt() else blocksPerFrame.toInt())
        }
        val totalSamples = (n - 1).toLong() * blocksPerFrame + finalFrameBlocks
        return ApeHeader(version, compression, flags, bps, channels, sampleRate.toInt(), blocksPerFrame.toInt(), totalSamples, frames)
    }

    /** Builds the packet the FFmpeg decoder expects: blocks(4, LE) + skip(4, LE) + frame data. */
    fun buildPacket(frame: ApeFrame, data: ByteArray, dataLength: Int): ByteArray {
        val out = ByteArray(8 + dataLength)
        fun le(o: Int, v: Int) { out[o] = v.toByte(); out[o + 1] = (v shr 8).toByte(); out[o + 2] = (v shr 16).toByte(); out[o + 3] = (v shr 24).toByte() }
        le(0, frame.blocks); le(4, frame.skip)
        System.arraycopy(data, 0, out, 8, dataLength)
        return out
    }
}
