/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.blacktheme;

import android.os.Bundle;

import com.android.settingslib.collapsingtoolbar.CollapsingToolbarBaseActivity;

public class BlackThemeSettingsActivity extends CollapsingToolbarBaseActivity {

    private static final String TAG_BLACK_THEME = "black_theme";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // The activity gets recreated once the overlay state changes
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(com.android.settingslib.collapsingtoolbar.R.id.content_frame,
                             new BlackThemeSettingsFragment(),
                             TAG_BLACK_THEME)
                    .commit();
        }
    }
}
