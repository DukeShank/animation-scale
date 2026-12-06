package com.dukeshank.animationscale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for AnimationScales. They run on the PC without a phone:
 * .\gradlew.bat :app:testDebugUnitTest
 */
class AnimationScalesTest {

    /** Values that must never be written: other numbers, edge cases and invalid floats. */
    private val notOffered: List<Float> =
        // -10.0 to 10.0 in steps of 0.05, without the three presets.
        (-200..200).map { it * 0.05f }.filter { it !in AnimationScales.PRESETS } +
            listOf(
                -0f, 0.25f, 0.75f, 1.5f, 2f, 5f, 10f, 100f,
                Float.MIN_VALUE, -Float.MIN_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE,
                Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NaN
            )

    /** Runs write() with a fake that records every call and returns [saved] for each key. */
    private fun recordWrite(
        value: Float,
        saved: (String) -> Boolean = { true }
    ): Pair<AnimationScales.WriteResult, List<Pair<String, Float>>> {
        val calls = mutableListOf<Pair<String, Float>>()
        val result = AnimationScales.write(value) { key, v ->
            calls += key to v
            saved(key)
        }
        return result to calls
    }

    @Test
    fun `presets are exactly off, half and default`() {
        assertEquals(listOf(0f, 0.5f, 1f), AnimationScales.PRESETS)
    }

    @Test
    fun `every preset offered on screen passes the check`() {
        // The screen and the check must agree, or a button would fail without a clear reason.
        for (value in AnimationScales.PRESETS) {
            assertTrue("$value should be allowed", AnimationScales.isAllowed(value))
        }
    }

    @Test
    fun `no value outside the presets passes the check`() {
        for (value in notOffered) {
            assertFalse("$value must be refused", AnimationScales.isAllowed(value))
        }
    }

    @Test
    fun `a preset is written to all three settings and nothing else`() {
        for (value in AnimationScales.PRESETS) {
            val (result, calls) = recordWrite(value)
            assertEquals(AnimationScales.WriteResult.WRITTEN, result)
            assertEquals(AnimationScales.KEYS.map { it to value }, calls)
        }
    }

    @Test
    fun `a value outside the presets writes nothing`() {
        for (value in notOffered) {
            val (result, calls) = recordWrite(value)
            assertEquals("result for $value", AnimationScales.WriteResult.REFUSED_VALUE, result)
            assertEquals("calls for $value", emptyList<Pair<String, Float>>(), calls)
        }
    }

    @Test
    fun `a setting Android does not save is reported, and the others are still written`() {
        for (failing in AnimationScales.KEYS) {
            val (result, calls) = recordWrite(0.5f) { key -> key != failing }
            assertEquals("result when $failing fails",
                AnimationScales.WriteResult.NOT_SAVED, result)
            assertEquals("calls when $failing fails",
                AnimationScales.KEYS.map { it to 0.5f }, calls)
        }
    }

    @Test
    fun `label uses the given off text for 0 and the number with x otherwise`() {
        // A text other than "Off" proves that the label comes from the parameter.
        assertEquals("Aus", AnimationScales.label(0f, "Aus"))
        assertEquals("0.5x", AnimationScales.label(0.5f, "Aus"))
        assertEquals("1x", AnimationScales.label(1f, "Aus"))
        assertEquals("1.5x", AnimationScales.label(1.5f, "Aus"))
    }

    @Test
    fun `an unset scale defaults to one but an invalid stored value is unavailable`() {
        assertEquals(1f, AnimationScales.readValue(null))
        assertEquals(0f, AnimationScales.readValue("0.0"))
        assertEquals(0.5f, AnimationScales.readValue("0.5"))
        assertEquals(2f, AnimationScales.readValue("2"))
        for (raw in listOf("", "bogus", "-1", "NaN", "Infinity", "1e100")) {
            assertNull(raw, AnimationScales.readValue(raw))
        }
    }

    @Test
    fun `partial or unreadable settings never confirm a preset`() {
        assertNull(AnimationScales.commonPreset(listOf(1f, 1f)))
        assertNull(AnimationScales.commonPreset(listOf(1f, 1f, 1f, 1f)))
        assertNull(AnimationScales.commonPreset(listOf(1f, null, 1f)))
    }

    @Test
    fun `common preset is found only when all three values match a preset`() {
        for (value in AnimationScales.PRESETS) {
            assertEquals(value, AnimationScales.commonPreset(listOf(value, value, value)))
        }
        assertNull(AnimationScales.commonPreset(listOf(0f, 0.5f, 1f)))
        assertNull(AnimationScales.commonPreset(listOf(1f, 1f, 0.5f)))
        assertNull(AnimationScales.commonPreset(listOf(2f, 2f, 2f)))
        assertNull(AnimationScales.commonPreset(emptyList()))
    }
}
