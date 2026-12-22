/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.refreshrate;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.provider.Settings;
import android.util.Log;
import android.view.Display;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public final class RefreshRateUtils {

    private static final String TAG = "RefreshRateUtils";
    private static final int DEFAULT_REFRESH_RATE = 60;

    private RefreshRateUtils() {}

    /** Returns the refresh rates supported at the current resolution, in ascending order. */
    public static List<Integer> getSupportedRefreshRates(Context context) {
        final TreeSet<Integer> refreshRates = new TreeSet<>();
        final Display display = context.getSystemService(DisplayManager.class)
                .getDisplay(Display.DEFAULT_DISPLAY);
        if (display != null) {
            final Display.Mode currentMode = display.getMode();
            for (Display.Mode mode : display.getSupportedModes()) {
                if (mode.getPhysicalWidth() == currentMode.getPhysicalWidth()
                        && mode.getPhysicalHeight() == currentMode.getPhysicalHeight()) {
                    refreshRates.add(Math.round(mode.getRefreshRate()));
                }
            }
        }
        if (refreshRates.isEmpty()) {
            refreshRates.add(DEFAULT_REFRESH_RATE);
        }
        return new ArrayList<>(refreshRates);
    }

    private static int getDefaultPeakRefreshRate(Context context) {
        return context.getResources().getInteger(
                com.android.internal.R.integer.config_defaultPeakRefreshRate);
    }

    /** Maps a setting value to the closest supported refresh rate. */
    private static int toSupportedRefreshRate(List<Integer> refreshRates, float value) {
        int closest = refreshRates.get(0);
        if (Float.isInfinite(value)) {
            return refreshRates.get(refreshRates.size() - 1);
        }
        for (int refreshRate : refreshRates) {
            if (Math.abs(refreshRate - value) < Math.abs(closest - value)) {
                closest = refreshRate;
            }
        }
        return closest;
    }

    public static int getMinRefreshRate(Context context) {
        return toSupportedRefreshRate(getSupportedRefreshRates(context),
                Settings.System.getFloat(context.getContentResolver(),
                        Settings.System.MIN_REFRESH_RATE, 0f));
    }

    public static int getPeakRefreshRate(Context context) {
        final float value = Settings.System.getFloat(context.getContentResolver(),
                Settings.System.PEAK_REFRESH_RATE, getDefaultPeakRefreshRate(context));
        // 0 means that there is no limit
        return toSupportedRefreshRate(getSupportedRefreshRates(context),
                value == 0f ? Float.POSITIVE_INFINITY : value);
    }

    /** Sets the minimum refresh rate, raising the peak one if needed. */
    public static void setMinRefreshRate(Context context, int refreshRate) {
        if (getPeakRefreshRate(context) < refreshRate) {
            putRefreshRate(context, Settings.System.PEAK_REFRESH_RATE, refreshRate);
        }
        putRefreshRate(context, Settings.System.MIN_REFRESH_RATE, refreshRate);
    }

    /** Sets the peak refresh rate, lowering the minimum one if needed. */
    public static void setPeakRefreshRate(Context context, int refreshRate) {
        if (getMinRefreshRate(context) > refreshRate) {
            putRefreshRate(context, Settings.System.MIN_REFRESH_RATE, refreshRate);
        }
        putRefreshRate(context, Settings.System.PEAK_REFRESH_RATE, refreshRate);
    }

    private static void putRefreshRate(Context context, String key, int refreshRate) {
        Settings.System.putFloat(context.getContentResolver(), key, refreshRate);
    }

    /**
     * Keeps the display at its default peak refresh rate unless the user already chose
     * something else.
     */
    public static void initDefaults(Context context) {
        if (Settings.System.getString(context.getContentResolver(),
                Settings.System.MIN_REFRESH_RATE) != null) {
            return;
        }
        final int refreshRate = getDefaultPeakRefreshRate(context);
        if (refreshRate > DEFAULT_REFRESH_RATE
                && getSupportedRefreshRates(context).contains(refreshRate)) {
            Log.i(TAG, "Setting default minimum refresh rate to " + refreshRate);
            putRefreshRate(context, Settings.System.MIN_REFRESH_RATE, refreshRate);
        }
    }
}
