/*
 * Copyright (C) 2020 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.lineageos.settings.thermal;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.UserHandle;
import android.provider.MediaStore;
import android.telecom.TelecomManager;

import androidx.preference.PreferenceManager;

import com.android.settingslib.applications.AppUtils;

import org.lineageos.settings.R;
import org.lineageos.settings.utils.FileUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ThermalUtils {

    protected static final int STATE_AUTO = -1;
    protected static final int STATE_DEFAULT = 0;
    protected static final int STATE_BENCHMARK = 1;
    protected static final int STATE_BROWSER = 2;
    protected static final int STATE_CAMERA = 3;
    protected static final int STATE_DIALER = 4;
    protected static final int STATE_GAMING = 5;
    protected static final int STATE_NAVIGATION = 6;
    protected static final int STATE_STREAMING = 7;
    protected static final int STATE_VIDEO = 8;

    private static final int[] PROFILE_NAME_RES = {
            R.string.thermal_default,
            R.string.thermal_benchmark,
            R.string.thermal_browser,
            R.string.thermal_camera,
            R.string.thermal_dialer,
            R.string.thermal_gaming,
            R.string.thermal_navigation,
            R.string.thermal_streaming,
            R.string.thermal_video
    };
    private static final int[] PROFILE_DESC_RES = {
            R.string.thermal_default_desc,
            R.string.thermal_benchmark_desc,
            R.string.thermal_browser_desc,
            R.string.thermal_camera_desc,
            R.string.thermal_dialer_desc,
            R.string.thermal_gaming_desc,
            R.string.thermal_navigation_desc,
            R.string.thermal_streaming_desc,
            R.string.thermal_video_desc
    };

    protected static final int PROFILE_COUNT = PROFILE_NAME_RES.length;

    private static final String THERMAL_CONTROL = "thermal_control_v2";

    private static final Map<Integer, String> THERMAL_STATE_MAP = Map.of(
        STATE_DEFAULT, "0",
        STATE_BENCHMARK, "10",
        STATE_BROWSER, "11",
        STATE_CAMERA, "12",
        STATE_DIALER, "8",
        STATE_GAMING, "13",
        STATE_NAVIGATION, "19",
        // thermal-videochat.conf (4) is not shipped by most devices, and mi_thermald keeps
        // the previous config when the file is missing, so use thermal-video.conf instead
        STATE_STREAMING, "21",
        STATE_VIDEO, "21"
    );

    private static final String THERMAL_BENCHMARK = "thermal.benchmark=";
    private static final String THERMAL_BROWSER = "thermal.browser=";
    private static final String THERMAL_CAMERA = "thermal.camera=";
    private static final String THERMAL_DIALER = "thermal.dialer=";
    private static final String THERMAL_GAMING = "thermal.gaming=";
    private static final String THERMAL_NAVIGATION = "thermal.navigation=";
    private static final String THERMAL_STREAMING = "thermal.streaming=";
    private static final String THERMAL_VIDEO = "thermal.video=";
    private static final String THERMAL_DEFAULT = "thermal.default=";

    private static final String THERMAL_SCONFIG = "/sys/class/thermal/thermal_message/sconfig";

    private static final Set<String> BENCHMARK_PACKAGES = Set.of(
        "com.antutu.ABenchMark",
        "com.futuremark.dmandroid.application",
        "com.futuremark.pcmark.android.benchmark",
        "com.glbenchmark.glbenchmark27",
        "com.primatelabs.geekbench5",
        "com.primatelabs.geekbench6",
        "com.texts.throttlebench",
        "skynet.cputhrottlingtest"
    );
    private static final Set<String> NAVIGATION_PACKAGES = Set.of(
        "com.google.android.apps.maps",
        "com.google.android.apps.mapslite",
        "com.waze"
    );
    private static final Set<String> VIDEO_CALL_PACKAGES = Set.of(
        "com.google.android.apps.tachyon",
        "com.microsoft.teams",
        "com.skype.raider",
        "us.zoom.videomeetings"
    );

    private Context mContext;
    private SharedPreferences mSharedPrefs;

    protected ThermalUtils(Context context) {
        mContext = context;
        mSharedPrefs = PreferenceManager.getDefaultSharedPreferences(context);
    }

    protected static int getProfileNameRes(int state) {
        return PROFILE_NAME_RES[state];
    }

    protected static int getProfileDescRes(int state) {
        return PROFILE_DESC_RES[state];
    }

    public static void startService(Context context) {
        if (FileUtils.fileExists(THERMAL_SCONFIG)) {
            context.startServiceAsUser(new Intent(context, ThermalService.class),
                    UserHandle.CURRENT);
        }
    }

    private void writeValue(String profiles) {
        mSharedPrefs.edit().putString(THERMAL_CONTROL, profiles).apply();
    }

    private String getValue() {
        String value = mSharedPrefs.getString(THERMAL_CONTROL, null);

        if (value != null) {
             String[] modes = value.split(":");
             if (modes.length < 8) value = null;
         }

        if (value == null || value.isEmpty()) {
            value = THERMAL_BENCHMARK + ":" + THERMAL_BROWSER + ":" + THERMAL_CAMERA + ":" +
                    THERMAL_DIALER + ":" + THERMAL_GAMING + ":" + THERMAL_NAVIGATION + ":" +
                    THERMAL_STREAMING + ":" + THERMAL_VIDEO + ":" + THERMAL_DEFAULT;
            writeValue(value);
        }
        return value;
    }

    protected void writePackage(String packageName, int mode) {
        String value = getValue();
        value = value.replace(packageName + ",", "");
        String[] modes = value.split(":");
        String finalString;

        switch (mode) {
            case STATE_BENCHMARK:
                modes[0] = modes[0] + packageName + ",";
                break;
            case STATE_BROWSER:
                modes[1] = modes[1] + packageName + ",";
                break;
            case STATE_CAMERA:
                modes[2] = modes[2] + packageName + ",";
                break;
            case STATE_DIALER:
                modes[3] = modes[3] + packageName + ",";
                break;
            case STATE_GAMING:
                modes[4] = modes[4] + packageName + ",";
                break;
            case STATE_NAVIGATION:
                modes[5] = modes[5] + packageName + ",";
                break;
            case STATE_STREAMING:
                modes[6] = modes[6] + packageName + ",";
                break;
            case STATE_VIDEO:
                modes[7] = modes[7] + packageName + ",";
                break;
            case STATE_DEFAULT:
                modes[8] = modes[8] + packageName + ",";
                break;
        }

        finalString = modes[0] + ":" + modes[1] + ":" + modes[2] + ":" + modes[3] + ":" +
                modes[4] + ":" + modes[5] + ":" + modes[6] + ":" + modes[7] + ":" + modes[8];

        writeValue(finalString);
    }

    protected int getStateForPackage(String packageName) {
        final int state = getSelectedStateForPackage(packageName);
        return state == STATE_AUTO ? getDefaultStateForPackage(packageName) : state;
    }

    /** Returns the state chosen by the user, or STATE_AUTO if there is none. */
    protected int getSelectedStateForPackage(String packageName) {
        String value = getValue();
        String[] modes = value.split(":");
        int state = STATE_AUTO;
        if (modes[0].contains(packageName + ",")) {
            state = STATE_BENCHMARK;
        } else if (modes[1].contains(packageName + ",")) {
            state = STATE_BROWSER;
        } else if (modes[2].contains(packageName + ",")) {
            state = STATE_CAMERA;
        } else if (modes[3].contains(packageName + ",")) {
            state = STATE_DIALER;
        } else if (modes[4].contains(packageName + ",")) {
            state = STATE_GAMING;
        } else if (modes[5].contains(packageName + ",")) {
            state = STATE_NAVIGATION;
        } else if (modes[6].contains(packageName + ",")) {
            state = STATE_STREAMING;
        } else if (modes[7].contains(packageName + ",")) {
            state = STATE_VIDEO;
        } else if (modes[8].contains(packageName + ",")) {
            state = STATE_DEFAULT;
        }

        return state;
    }

    protected void setDefaultThermalProfile() {
        FileUtils.writeLine(THERMAL_SCONFIG, THERMAL_STATE_MAP.get(STATE_DEFAULT));
    }

    protected void setThermalProfile(String packageName) {
        // No app has been focused yet
        if (packageName.isEmpty()) {
            setDefaultThermalProfile();
            return;
        }
        final int state = getStateForPackage(packageName);
        FileUtils.writeLine(THERMAL_SCONFIG, THERMAL_STATE_MAP.get(state));
    }

    /** Derives a state based on package information. */
    protected int getDefaultStateForPackage(String packageName) {
        if (BENCHMARK_PACKAGES.contains(packageName)) {
            return STATE_BENCHMARK;
        } else if (NAVIGATION_PACKAGES.contains(packageName)) {
            return STATE_NAVIGATION;
        } else if (VIDEO_CALL_PACKAGES.contains(packageName)) {
            return STATE_STREAMING;
        }

        final PackageManager pm = mContext.getPackageManager();
        final ApplicationInfo appInfo;
        try {
            appInfo = pm.getApplicationInfo(packageName, /* flags */ 0);
        } catch (PackageManager.NameNotFoundException e) {
            return STATE_DEFAULT;
        }

        switch (appInfo.category) {
            case ApplicationInfo.CATEGORY_GAME:
                return STATE_GAMING;
            case ApplicationInfo.CATEGORY_VIDEO:
                return STATE_VIDEO;
            case ApplicationInfo.CATEGORY_MAPS:
                return STATE_NAVIGATION;
        }

        if (AppUtils.isBrowserApp(mContext, packageName, UserHandle.myUserId())) {
            return STATE_BROWSER;
        } else if (isDefaultDialer(packageName)) {
            return STATE_DIALER;
        } else if (isCameraApp(packageName)) {
            return STATE_CAMERA;
        } else {
            return STATE_DEFAULT;
        }
    }

    private boolean isDefaultDialer(String packageName) {
        final TelecomManager telecom = mContext.getSystemService(TelecomManager.class);
        return telecom != null && packageName.equals(telecom.getDefaultDialerPackage());
    }

    private boolean isCameraApp(String packageName) {
        final Intent cameraIntent =
                new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                .setPackage(packageName);

        final List<ResolveInfo> list = mContext.getPackageManager().queryIntentActivitiesAsUser(
                cameraIntent, PackageManager.MATCH_ALL, UserHandle.myUserId());
        for (ResolveInfo info : list) {
            if (info.activityInfo != null) {
                return true;
            }
        }
        return false;
    }
}
