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

    /** Text for a stored value: "Off" for 0, otherwise the number with an x, e.g. "0.5x". */
    fun label(value: Float): String =
        if (value == 0f) "Off" else value.toString().removeSuffix(".0") + "x"

    /** The preset all three settings share, or null when they differ or match no preset. */
    fun commonPreset(values: List<Float>): Float? {
        val first = values.firstOrNull() ?: return null
        return if (values.all { it == first } && first in PRESETS) first else null
    }
}
