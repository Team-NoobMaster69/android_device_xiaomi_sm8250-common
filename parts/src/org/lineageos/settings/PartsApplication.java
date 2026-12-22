/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings;

import android.app.Application;

import org.lineageos.settings.blacktheme.BlackThemeUtils;

public class PartsApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        BlackThemeUtils.startMonitoring(this);
    }
}
