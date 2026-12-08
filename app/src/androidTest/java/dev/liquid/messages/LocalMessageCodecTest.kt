package dev.liquid.messages

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/**
 * Purpose: exercise the actual Android org.json save-state codec rather than a host substitute.
 * Invocation: Android instrumentation after separately authorized compilation.
 * Contract: test data uses the original saved string-array shape and the new ID records.
 * Verification: authored for legacy key migration, thread isolation and 50-message rollover;
 * execution on Android is pending and is distinct from the host-only internals test suite.
 */
class LocalMessageCodecTest {
    @Test fun legacyStatePreservesOldReactionAndDeletionKeys() {
        val legacy = """{"A":["first","second"],"B":["untouched"]}"""
        assertEquals(listOf("s0", "s1"), decodeLocalMessages(legacy, "A").map { it.key })
        val result = appendLocalMessageJson(legacy, "A", "third")
        assertEquals("s2", result.message.key)
        assertEquals(listOf("first", "second", "third"), decodeLocalMessages(result.encoded, "A").map { it.text })
        assertEquals("untouched", JSONObject(result.encoded).getJSONArray("B").getString(0))
    }

    @Test fun repeatedRolloverAndRestoreNeverRecycleIds() {
        var encoded = "{}"
        repeat(52) { encoded = appendLocalMessageJson(encoded, "A", "same").encoded }
        assertEquals((2L..51L).toList(), decodeLocalMessages(encoded, "A").map { it.id })
        val next = appendLocalMessageJson(encoded, "A", "after restore")
        assertEquals("s52", next.message.key)
        assertEquals("after restore", decodeLocalMessages(next.encoded, "A").last().text)
        assertTrue(decodeLocalMessages(next.encoded, "missing").isEmpty())
    }
}
