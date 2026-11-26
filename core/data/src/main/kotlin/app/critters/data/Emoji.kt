package app.critters.data

/** Longest emoji text accepted: the longest flag or family sequences fit, pasted sentences do not. */
const val EMOJI_MAX_LENGTH = 16

private const val ZWJ = 0x200D
private const val KEYCAP = 0x20E3
private const val VARIATION_FE0F = 0xFE0F

private fun isVariationSelector(cp: Int) = cp == 0xFE0E || cp == VARIATION_FE0F
private fun isSkinTone(cp: Int) = cp in 0x1F3FB..0x1F3FF
private fun isTag(cp: Int) = cp in 0xE0020..0xE007F
private fun isRegionalIndicator(cp: Int) = cp in 0x1F1E6..0x1F1FF
private fun isSymbol(cp: Int) = Character.getType(cp) == Character.OTHER_SYMBOL.toInt()

/** Characters that attach to the emoji before them instead of being one of their own. */
private fun extendsCluster(cp: Int) = cp == ZWJ || cp == KEYCAP || isVariationSelector(cp) || isSkinTone(cp) || isTag(cp)

/** The text with surrounding whitespace removed, which keyboards and pasting often add. */
fun normalizedEmoji(text: String): String = text.trim()

/**
 * True when [text] is exactly one emoji: a symbol such as 💊 or ☕, optionally with a variation selector or skin tone,
 * a joined sequence such as 👨‍👩‍👧 or 🏳️‍🌈, a flag such as 🇪🇸, or a keycap such as 1️⃣. Letters, digits, punctuation,
 * spaces and several emoji at once are refused.
 *
 * This is a small scan over code points rather than `java.text.BreakIterator`, whose handling of joined sequences
 * differs between the JVM that runs the tests and Android's ICU.
 */
fun isSingleEmoji(text: String): Boolean {
    if (text.isEmpty() || text.length > EMOJI_MAX_LENGTH) return false
    val cps = text.codePoints().toArray()
    var clusters = 0
    var afterJoiner = false
    var openFlag = false // a lone regional indicator waiting for its partner
    var i = 0
    while (i < cps.size) {
        val cp = cps[i]
        when {
            extendsCluster(cp) -> {
                if (clusters == 0) return false
                afterJoiner = cp == ZWJ
            }
            afterJoiner -> {
                if (!isSymbol(cp)) return false
                afterJoiner = false
            }
            openFlag && isRegionalIndicator(cp) -> openFlag = false
            cp in '0'.code..'9'.code || cp == '#'.code || cp == '*'.code -> {
                // Only valid as the base of a keycap such as 1️⃣.
                val next = cps.getOrNull(i + 1)
                val keycap = next == KEYCAP || (next == VARIATION_FE0F && cps.getOrNull(i + 2) == KEYCAP)
                if (!keycap) return false
                clusters++
                openFlag = false
            }
            isSymbol(cp) -> {
                clusters++
                openFlag = isRegionalIndicator(cp)
            }
            else -> return false
        }
        i++
    }
    // A lone regional indicator is a boxed letter, not a flag, so it needs its partner.
    return clusters == 1 && !afterJoiner && !openFlag
}
