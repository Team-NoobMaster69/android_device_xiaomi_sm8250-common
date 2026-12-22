/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.charging;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.util.Log;

import androidx.preference.PreferenceManager;

import org.lineageos.settings.utils.FileUtils;

/**
 * Pauses battery charging once the selected level is reached. The pause is lifted when the
 * charger is unplugged or the level drops below the limit.
 */
public final class ChargeLimitUtils {

    private static final String TAG = "ChargeLimitUtils";

    public static final String KEY_LIMIT = "charge_limit";

    /** Set while the pause was requested by the limit, and not by anything else. */
    private static final String KEY_HOLDING = "charge_limit_holding";

    private static final String NODE_SUSPEND =
            "/sys/class/power_supply/battery/battery_input_suspend";

    private static final int LIMIT_DISABLED = 0;
    private static final int RESUME_MARGIN = 3;

    private ChargeLimitUtils() {}

    public static boolean isSupported() {
        return FileUtils.isFileReadable(NODE_SUSPEND) && FileUtils.isFileWritable(NODE_SUSPEND);
    }

    /** Starts or stops the service to match the stored limit. */
    public static void updateService(Context context) {
        final Intent service = new Intent(context, ChargeLimitService.class);
        if (isSupported() && getLimit(context) != LIMIT_DISABLED) {
            context.startService(service);
        } else {
            context.stopService(service);
            release(context);
        }
    }

    /** Applies the limit to the battery status of an ACTION_BATTERY_CHANGED intent. */
    static void update(Context context, Intent battery) {
        final int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        final int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (level < 0 || scale <= 0) {
            return;
        }

        final boolean plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        final boolean suspended = isSuspended();
        final boolean holding = suspended && getPrefs(context).getBoolean(KEY_HOLDING, false);
        final boolean hold =
                shouldHold(getLimit(context), plugged, level * 100 / scale, holding);

        if (hold && !suspended) {
            // Stored first, so that a pause can always be lifted if the process dies.
            setHolding(context, true);
            if (!setSuspended(true)) {
                setHolding(context, false);
            }
        } else if (!hold) {
            release(context);
        }
    }

    static boolean shouldHold(int limit, boolean plugged, int percentage, boolean holding) {
        if (limit == LIMIT_DISABLED || !plugged) {
            return false;
        }
        return holding ? percentage > limit - RESUME_MARGIN : percentage >= limit;
    }

    /** Resumes charging, unless something else paused it. */
    private static void release(Context context) {
        if (!getPrefs(context).getBoolean(KEY_HOLDING, false)) {
            return;
        }
        if (!isSuspended() || setSuspended(false)) {
            setHolding(context, false);
        }
    }

    private static int getLimit(Context context) {
        try {
            return Integer.parseInt(getPrefs(context).getString(KEY_LIMIT, "0"));
        } catch (NumberFormatException e) {
            return LIMIT_DISABLED;
        }
    }

    private static void setHolding(Context context, boolean holding) {
        getPrefs(context).edit().putBoolean(KEY_HOLDING, holding).commit();
    }

    private static boolean isSuspended() {
        return "1".equals(FileUtils.readOneLine(NODE_SUSPEND));
    }

    private static boolean setSuspended(boolean suspend) {
        FileUtils.writeLine(NODE_SUSPEND, suspend ? "1" : "0");
        final boolean applied = isSuspended() == suspend;
        if (!applied) {
            Log.e(TAG, "Failed to " + (suspend ? "pause" : "resume") + " charging");
        }
        return applied;
    }

    private static SharedPreferences getPrefs(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }
}
