package app.meloa.player.lyrics

data class LrcLine(val timeMs: Long, val text: String)

sealed interface Lyrics {
    data object None : Lyrics
    data class Plain(val text: String) : Lyrics
    data class Synced(val lines: List<LrcLine>) : Lyrics
}

/** Lenient LRC parser: malformed lines are ignored instead of throwing. */
object LrcParser {
    private val timeTag = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val offsetTag = Regex("""\[offset:\s*(-?\d+)\s*]""", RegexOption.IGNORE_CASE)

    fun parse(raw: String): List<LrcLine> {
        val text = raw.removePrefix("\uFEFF")
        val offset = offsetTag.find(text)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val out = ArrayList<LrcLine>()
        for (line in text.lineSequence()) {
            var rest = line.trim()
            val times = ArrayList<Long>()
            while (true) {
                val m = timeTag.find(rest)
                if (m == null || m.range.first != 0) break
                val min = m.groupValues[1].toLongOrNull()
                val sec = m.groupValues[2].toLongOrNull()
                if (min == null || sec == null) break
                val frac = m.groupValues[3]
                val fracMs = when (frac.length) {
                    0 -> 0L
                    1 -> (frac.toLongOrNull() ?: 0L) * 100
                    2 -> (frac.toLongOrNull() ?: 0L) * 10
                    else -> frac.take(3).toLongOrNull() ?: 0L
                }
                times += (min * 60 + sec) * 1000 + fracMs
                rest = rest.substring(m.range.last + 1)
            }
            if (times.isEmpty()) continue
            val body = rest.trim()
            times.forEach { out += LrcLine((it - offset).coerceAtLeast(0L), body) }
        }
        return out.sortedBy { it.timeMs }
    }

    /** Index of the line that should be highlighted at [positionMs], or -1 before the first line. */
    fun currentIndex(lines: List<LrcLine>, positionMs: Long): Int {
        var lo = 0
        var hi = lines.lastIndex
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                ans = mid
                lo = mid + 1
            } else hi = mid - 1
        }
        return ans
    }
}
