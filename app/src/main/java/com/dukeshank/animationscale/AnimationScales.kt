package com.dukeshank.animationscale

/** The three system animation settings and the values this app offers. */
object AnimationScales {

    /**
     * Names of the settings in Android's global settings table. They are the same three that
     * Developer options shows as window, transition and animator duration scale.
     */
    val KEYS = listOf(
        "window_animation_scale",
        "transition_animation_scale",
        "animator_duration_scale"
    )

    /** Offered values: 0 switches animations off, 1 is Android's default. */
    val PRESETS = listOf(0f, 0.5f, 1f)

    /** What happened when the app tried to write one value to all three settings. */
    enum class WriteResult {
        /** Android saved the value in all three settings. */
        WRITTEN,

        /** The value is not one of PRESETS, so nothing was written. */
        REFUSED_VALUE,

        /** Android reported that at least one of the three settings was not saved. */
        NOT_SAVED
    }

    /**
     * True only for the values in PRESETS. This is the second safety layer: the screen offers
     * only these values, and this check refuses anything else even if the screen code is wrong.
     * Keep it a fixed list; do not replace it with a range or a user-defined value.
     */
    fun isAllowed(value: Float): Boolean = value in PRESETS

    /**
     * Writes [value] to all three settings through [put], which returns false when Android did
     * not save a setting. Nothing is written when [value] is not allowed. After a failed setting
     * the remaining ones are still written, so the screen afterwards shows what Android holds.
     * [put] is a parameter so that unit tests can run this without a phone.
     */
    fun write(value: Float, put: (key: String, value: Float) -> Boolean): WriteResult {
        if (!isAllowed(value)) return WriteResult.REFUSED_VALUE
        var allSaved = true
        for (key in KEYS) {
            if (!put(key, value)) allSaved = false
        }
        return if (allSaved) WriteResult.WRITTEN else WriteResult.NOT_SAVED
    }

    /**
     * Text for a stored value: [offText] for 0, otherwise the number with an x, e.g. "0.5x".
     * The screen passes R.string.speed_off as [offText], so the word "Off" is written only in
     * strings.xml.
     */
    fun label(value: Float, offText: String): String =
        if (value == 0f) offText else value.toString().removeSuffix(".0") + "x"

    /** Android defaults an unset scale to 1x. Invalid stored values are unknown. */
    fun readValue(raw: String?): Float? {
        if (raw == null) return 1f
        return raw.toFloatOrNull()?.takeIf { it.isFinite() && it >= 0f }
    }

    /** The preset all three settings share, or null for incomplete or custom values. */
    fun commonPreset(values: List<Float?>): Float? {
        if (values.size != KEYS.size) return null
        val first = values.firstOrNull() ?: return null
        return if (values.all { it == first } && first in PRESETS) first else null
    }
}
