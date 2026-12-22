/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.blacktheme;

import android.os.Bundle;

import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settingslib.widget.SettingsBasePreferenceFragment;

import org.lineageos.settings.R;

public class BlackThemeSettingsFragment extends SettingsBasePreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String KEY_BLACK_THEME = "black_theme";

    private SwitchPreferenceCompat mBlackThemePreference;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.black_theme_settings, rootKey);
        mBlackThemePreference = findPreference(KEY_BLACK_THEME);
        mBlackThemePreference.setOnPreferenceChangeListener(this);
    }

    @Override
    public void onResume() {
        super.onResume();
        mBlackThemePreference.setEnabled(BlackThemeUtils.isAvailable(requireContext()));
        mBlackThemePreference.setChecked(BlackThemeUtils.isEnabled(requireContext()));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        return BlackThemeUtils.setEnabled(requireContext(), (Boolean) newValue);
    }
}
