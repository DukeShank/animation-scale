package com.dukeshank.animationscale

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.ColorStateList
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.MaterialColors
import com.google.android.material.snackbar.Snackbar

/** The app's only screen. The layout is in res/layout/activity_main.xml. */
class MainActivity : AppCompatActivity() {

    private lateinit var root: View
    private lateinit var statusIcon: ImageView
    private lateinit var statusTitle: TextView
    private lateinit var statusText: TextView
    private lateinit var copyButton: MaterialButton
    private lateinit var speedGroup: MaterialButtonToggleGroup
    private lateinit var speedCustom: TextView
    private lateinit var valueViews: List<TextView>

    /** Button id for each preset, in the same order as AnimationScales.PRESETS. */
    private val presetButtons = listOf(R.id.speed_off, R.id.speed_half, R.id.speed_default)

    /** True while the screen itself checks a button, so that this does not count as a tap. */
    private var updatingUi = false

    private val grantCommand: String
        get() = "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"

    override fun onCreate(savedInstanceState: Bundle?) {
        // Use the colour palette taken from the wallpaper, where the phone offers one.
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        root = findViewById(R.id.root)
        statusIcon = findViewById(R.id.status_icon)
        statusTitle = findViewById(R.id.status_title)
        statusText = findViewById(R.id.status_text)
        copyButton = findViewById(R.id.copy_button)
        speedGroup = findViewById(R.id.speed_group)
        speedCustom = findViewById(R.id.speed_custom)
        valueViews = listOf(
            findViewById(R.id.value_window),
            findViewById(R.id.value_transition),
            findViewById(R.id.value_animator)
        )

        // Apps targeting Android 15 and later draw behind the status and navigation bars.
        // This keeps the content clear of them.
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        speedGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (updatingUi || !isChecked) return@addOnButtonCheckedListener
            val index = presetButtons.indexOf(checkedId)
            if (index >= 0) applyScale(AnimationScales.PRESETS[index])
        }

        copyButton.setOnClickListener {
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText("ADB command", grantCommand))
            // Android 13 and later confirm a copy themselves; a second message would repeat it.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Snackbar.make(root, R.string.copied, Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    /** True once the permission has been granted with ADB. */
    private fun permissionGranted(): Boolean =
        checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Writes one value to all three settings, shows the result, then updates the screen.
     * AnimationScales.write decides whether the value may be written and reports whether
     * Android saved it; this function only carries out the write and shows the answer.
     */
    private fun applyScale(value: Float) {
        val label = AnimationScales.label(value, getString(R.string.speed_off))
        try {
            val result = AnimationScales.write(value) { key, v ->
                Settings.Global.putFloat(contentResolver, key, v)
            }
            when (result) {
                AnimationScales.WriteResult.WRITTEN ->
                    Snackbar.make(root, getString(R.string.speed_set, label),
                        Snackbar.LENGTH_SHORT).show()
                AnimationScales.WriteResult.REFUSED_VALUE ->
                    Snackbar.make(root, getString(R.string.speed_value_refused, label),
                        Snackbar.LENGTH_LONG).show()
                AnimationScales.WriteResult.NOT_SAVED ->
                    Snackbar.make(root, R.string.speed_not_saved, Snackbar.LENGTH_LONG).show()
            }
        } catch (e: SecurityException) {
            Snackbar.make(root, getString(R.string.speed_refused, e.message ?: ""),
                Snackbar.LENGTH_LONG).show()
        }
        refresh()
    }

    /** Reads the permission state and the three settings, and shows them. */
    private fun refresh() {
        val granted = permissionGranted()
        val iconColor = MaterialColors.getColor(statusIcon,
            if (granted) androidx.appcompat.R.attr.colorPrimary else androidx.appcompat.R.attr.colorError)
        statusIcon.setImageResource(if (granted) R.drawable.ic_check_circle else R.drawable.ic_warning)
        statusIcon.imageTintList = ColorStateList.valueOf(iconColor)
        statusTitle.setText(if (granted) R.string.status_granted_title else R.string.status_missing_title)
        statusText.text = if (granted) getString(R.string.status_granted_text)
            else getString(R.string.status_missing_text, grantCommand)
        copyButton.visibility = if (granted) View.GONE else View.VISIBLE

        val values = AnimationScales.KEYS.map { Settings.Global.getFloat(contentResolver, it, 1f) }
        val offText = getString(R.string.speed_off)
        values.forEachIndexed { i, v -> valueViews[i].text = AnimationScales.label(v, offText) }

        val preset = AnimationScales.commonPreset(values)
        updatingUi = true
        if (preset != null) {
            speedGroup.check(presetButtons[AnimationScales.PRESETS.indexOf(preset)])
        } else {
            speedGroup.clearChecked()
        }
        updatingUi = false
        speedCustom.visibility = if (preset == null) View.VISIBLE else View.GONE
        for (id in presetButtons) findViewById<View>(id).isEnabled = granted
    }
}
