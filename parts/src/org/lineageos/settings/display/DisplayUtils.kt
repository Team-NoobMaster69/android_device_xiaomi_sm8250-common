/* SPDX-License-Identifier: Apache-2.0 */
package org.lineageos.settings.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.util.Log
import android.view.Display
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import org.lineageos.settings.utils.FileUtils

object DisplayUtils {
    private const val PREVIOUS = "hbm_previous_brightness"

    @JvmStatic fun isHbmSupported() = FileUtils.isFileWritable(DisplayNodes.getHbmNode())

    @JvmStatic fun isHbmEnabled() = FileUtils.readOneLine(DisplayNodes.getHbmNode()) == "1"

    private fun writeHbm(enabled: Boolean) =
        FileUtils.writeLine(DisplayNodes.getHbmNode(), if (enabled) "1" else "0")

    /**
     * The kernel uses HBM only while the brightness is at the top of its range. Automatic
     * brightness gets there by itself in the sun; otherwise raise the brightness to use it now.
     */
    @JvmStatic
    fun setHbm(context: Context, enabled: Boolean): Boolean {
        if (!isHbmSupported() || !writeHbm(enabled)) return false
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val resolver = context.contentResolver
        val automatic =
            Settings.System.getInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        if (enabled) {
            if (!automatic) {
                val current =
                    Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 255)
                prefs.edit { putInt(PREVIOUS, current) }
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 255)
            }
        } else if (prefs.contains(PREVIOUS)) {
            // Keep a level that was chosen after HBM had raised it.
            if (!automatic && isAtMaximum(context))
                Settings.System.putInt(
                    resolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    prefs.getInt(PREVIOUS, 255),
                )
            prefs.edit { remove(PREVIOUS) }
        }
        prefs.edit { putBoolean(DisplayNodes.getHbmEnableKey(), enabled) }
        return true
    }

    private fun isAtMaximum(context: Context): Boolean {
        val info =
            context
                .getSystemService(DisplayManager::class.java)
                ?.getDisplay(Display.DEFAULT_DISPLAY)
                ?.brightnessInfo ?: return false
        return info.brightness >= info.brightnessMaximum - 0.01f
    }

    @JvmStatic
    fun restore(context: Context) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        if (
            prefs.getBoolean(DisplayNodes.getHbmEnableKey(), false) &&
                (!isHbmSupported() || !writeHbm(true))
        )
            Log.w("DisplayUtils", "Cannot restore HBM")
    }
}
