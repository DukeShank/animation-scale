package com.dukeshank.animationscale

import android.Manifest
import android.content.ClipData
import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.database.ContentObserver
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.color.DynamicColors
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

/** The app's only screen. The layout is in res/layout/activity_main.xml. */
class MainActivity : AppCompatActivity() {

    private lateinit var root: View
    private lateinit var setupCard: View
    private lateinit var speedGroup: MaterialButtonToggleGroup
    private lateinit var speedValue: TextView
    private lateinit var speedHint: TextView
    private lateinit var writeError: TextView
    private lateinit var valueViews: List<TextView>

    /** Button id for each preset, in the same order as AnimationScales.PRESETS. */
    private val presetButtons = listOf(R.id.speed_off, R.id.speed_half, R.id.speed_default)

    private val scaleObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            if (window.decorView.isShown) refresh()
        }
    }

    private val grantCommand: String
        get() = "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"

    override fun onCreate(savedInstanceState: Bundle?) {
        // Use the colour palette taken from the wallpaper, where the phone offers one.
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        root = findViewById(R.id.root)
        val lightTheme = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK !=
            Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, root).apply {
            isAppearanceLightStatusBars = lightTheme
            isAppearanceLightNavigationBars = lightTheme
        }
        setupCard = findViewById(R.id.setup_card)
        speedGroup = findViewById(R.id.speed_group)
        speedValue = findViewById(R.id.speed_value)
        speedHint = findViewById(R.id.speed_hint)
        writeError = findViewById(R.id.write_error)
        valueViews = listOf(
            findViewById(R.id.value_window),
            findViewById(R.id.value_transition),
            findViewById(R.id.value_animator)
        )

        // Apps targeting Android 15 and later draw behind the status and navigation bars.
        // This keeps the content clear of them.
        // The (i) icon in the top bar opens the About dialog.
        findViewById<MaterialToolbar>(R.id.toolbar).apply {
            inflateMenu(R.menu.main_menu)
            setOnMenuItemClickListener { item ->
                if (item.itemId == R.id.action_about) {
                    showAbout()
                    true
                } else {
                    false
                }
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val config = resources.configuration
        val stackPresets = config.fontScale >= 1.3f || config.screenWidthDp < 360
        if (stackPresets) {
            speedGroup.orientation = LinearLayout.VERTICAL
            for (id in listOf(R.id.row_window, R.id.row_transition, R.id.row_animator)) {
                findViewById<LinearLayout>(id).apply {
                    orientation = LinearLayout.VERTICAL
                    getChildAt(0).useFullWidth()
                }
            }
        }
        presetButtons.zip(AnimationScales.PRESETS).forEach { (id, preset) ->
            findViewById<MaterialButton>(id).apply {
                if (stackPresets) useFullWidth()
                setOnClickListener { applyScale(preset) }
            }
        }

        findViewById<TextView>(R.id.adb_command).text = grantCommand
        findViewById<MaterialButton>(R.id.setup_button).setOnClickListener {
            openAddress(getString(R.string.repo_url))
        }

        findViewById<MaterialButton>(R.id.copy_button).setOnClickListener {
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText("ADB command", grantCommand))
            // Android 13 and later confirm a copy themselves; a second message would repeat it.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Snackbar.make(root, R.string.copied, Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun View.useFullWidth() {
        layoutParams = (layoutParams as LinearLayout.LayoutParams).apply {
            width = MATCH_PARENT
            weight = 0f
        }
    }

    override fun onStart() {
        super.onStart()
        AnimationScales.KEYS.forEach { key ->
            contentResolver.registerContentObserver(Settings.Global.getUriFor(key), false, scaleObserver)
        }
    }

    override fun onStop() {
        contentResolver.unregisterContentObserver(scaleObserver)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    /**
     * Shows version, purpose, privacy, disclaimer, source address and license. "Source code"
     * opens the repository in the browser (the app itself has no internet permission);
     * "Licenses" shows the full Apache License 2.0 text from res/raw.
     */
    private fun showAbout() {
        val repoUrl = getString(R.string.repo_url)
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.about_dialog_title)
            .setMessage(getString(R.string.about_text, BuildConfig.VERSION_NAME,
                repoUrl.removePrefix("https://")))
            .setPositiveButton(R.string.about_close, null)
            .setNegativeButton(R.string.about_source) { _, _ -> openAddress(repoUrl) }
            .setNeutralButton(R.string.about_licenses) { _, _ -> showLicense() }
            .show()
    }

    /** Shows the Apache License 2.0, which covers this app and the libraries it includes. */
    private fun showLicense() {
        val text = resources.openRawResource(R.raw.license_apache_2_0)
            .bufferedReader().use { it.readText() }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.licenses_title)
            // The file has a line break after about 80 characters; the dialog wraps by itself.
            .setMessage(TextReflow.reflow(text))
            .setPositiveButton(R.string.about_close, null)
            .show()
    }

    /** Opens [address] in the app the user chose for web addresses, usually the browser. */
    private fun openAddress(address: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, address.toUri()))
        } catch (e: ActivityNotFoundException) {
            Snackbar.make(root, R.string.no_browser, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun permissionGranted(): Boolean =
        checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    private fun applyScale(value: Float) {
        if (!permissionGranted()) {
            refresh()
            return
        }
        val result = try {
            AnimationScales.write(value) { key, v ->
                Settings.Global.putFloat(contentResolver, key, v)
            }
        } catch (e: SecurityException) {
            refresh()
            showWriteError(R.string.speed_refused)
            return
        }
        val confirmedPreset = refresh()
        when {
            result == AnimationScales.WriteResult.REFUSED_VALUE -> showWriteError(R.string.speed_value_refused)
            result != AnimationScales.WriteResult.WRITTEN || confirmedPreset != value ->
                showWriteError(R.string.speed_not_saved)
            else -> {
                writeError.visibility = View.GONE
                val label = AnimationScales.label(value, getString(R.string.speed_off))
                Snackbar.make(root, getString(R.string.speed_set, label), Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun showWriteError(message: Int) {
        writeError.setText(message)
        writeError.visibility = View.VISIBLE
    }

    private fun refresh(): Float? {
        val granted = permissionGranted()
        setupCard.visibility = if (granted) View.GONE else View.VISIBLE
        val values = AnimationScales.KEYS.map { key ->
            AnimationScales.readValue(Settings.Global.getString(contentResolver, key))
        }
        val offText = getString(R.string.speed_off)
        values.forEachIndexed { index, value ->
            valueViews[index].text = value?.let { AnimationScales.label(it, offText) }
                ?: getString(R.string.value_unavailable)
        }

        val preset = AnimationScales.commonPreset(values)
        val presetIndex = AnimationScales.PRESETS.indexOf(preset)
        if (presetIndex >= 0) speedGroup.check(presetButtons[presetIndex]) else speedGroup.clearChecked()
        speedValue.text = when {
            preset != null -> AnimationScales.label(preset, offText)
            null in values -> getString(R.string.value_unavailable)
            else -> getString(R.string.speed_custom)
        }
        speedHint.setText(if (granted) R.string.speed_subtitle else R.string.presets_disabled)
        for (id in presetButtons) findViewById<View>(id).isEnabled = granted
        return preset
    }
}
