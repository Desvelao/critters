package app.critters.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EmojiTest {
    @Test fun `single emoji of every common shape are accepted`() {
        listOf(
            "💊", "🐕", "☕", "✏️", "✏", "❤️", "🌱",
            "👍🏽", // skin tone
            "👨‍👩‍👧", // joined family
            "🏳️‍🌈", // flag joined with a rainbow
            "🇪🇸", "🇯🇵", // flags
            "🏴󠁧󠁢󠁥󠁮󠁧󠁿", // subdivision flag (tag characters)
            "1️⃣", "#️⃣", // keycaps
        ).forEach { assertTrue(isSingleEmoji(it), "should accept $it") }
    }

    @Test fun `text, numbers, punctuation and empty input are refused`() {
        listOf("", " ", "a", "ab", "A", "1", "12", "#", "*", "!", "é", "ñ", "日", "-", "\n", "\t").forEach {
            assertFalse(isSingleEmoji(it), "should refuse '$it'")
        }
    }

    @Test fun `more than one emoji, or emoji mixed with text, is refused`() {
        listOf("💊💊", "💊🐕", "💊a", "a💊", "💊 💊", "💊!", "🇪🇸🇯🇵", "🇪", "👍🏽👍🏽").forEach {
            assertFalse(isSingleEmoji(it), "should refuse '$it'")
        }
    }

    @Test fun `joiners and modifiers cannot stand alone or dangle`() {
        listOf("‍", "️", "⃣", "🏽", "💊‍", "‍💊", "️💊").forEach {
            assertFalse(isSingleEmoji(it), "should refuse the odd sequence")
        }
    }

    @Test fun `very long text is refused even if it is all emoji`() {
        assertFalse(isSingleEmoji("💊".repeat(9)))
        assertFalse(isSingleEmoji("x".repeat(17)))
    }

    @Test fun `normalizing trims whitespace`() {
        assertEquals("💊", normalizedEmoji("  💊 \n"))
        assertTrue(isSingleEmoji(normalizedEmoji(" 🐕 ")))
    }
}
