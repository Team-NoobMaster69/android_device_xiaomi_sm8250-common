/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.refreshrate;

import android.os.Bundle;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settingslib.widget.SettingsBasePreferenceFragment;

import org.lineageos.settings.R;

import java.util.List;

public class RefreshRateSettingsFragment extends SettingsBasePreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String KEY_MIN_REFRESH_RATE = "min_refresh_rate";
    private static final String KEY_PEAK_REFRESH_RATE = "peak_refresh_rate";

    private ListPreference mMinRefreshRatePreference;
    private ListPreference mPeakRefreshRatePreference;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.refresh_rate_settings, rootKey);
        mMinRefreshRatePreference = initPreference(KEY_MIN_REFRESH_RATE);
        mPeakRefreshRatePreference = initPreference(KEY_PEAK_REFRESH_RATE);
    }

    @Override
    public void onResume() {
        super.onResume();
        updateState();
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final int refreshRate = Integer.parseInt((String) newValue);
        if (preference == mMinRefreshRatePreference) {
            RefreshRateUtils.setMinRefreshRate(requireContext(), refreshRate);
        } else {
            RefreshRateUtils.setPeakRefreshRate(requireContext(), refreshRate);
        }
        updateState();
        return true;
    }

    private ListPreference initPreference(String key) {
        final List<Integer> refreshRates =
                RefreshRateUtils.getSupportedRefreshRates(requireContext());
        final CharSequence[] entries = new CharSequence[refreshRates.size()];
        final CharSequence[] values = new CharSequence[refreshRates.size()];
        for (int i = 0; i < entries.length; i++) {
            entries[i] = getString(R.string.refresh_rate_value, refreshRates.get(i));
            values[i] = String.valueOf(refreshRates.get(i));
        }

        final ListPreference preference = findPreference(key);
        preference.setEntries(entries);
        preference.setEntryValues(values);
        preference.setOnPreferenceChangeListener(this);
        return preference;
    }

    private void updateState() {
        mMinRefreshRatePreference.setValue(
                String.valueOf(RefreshRateUtils.getMinRefreshRate(requireContext())));
        mPeakRefreshRatePreference.setValue(
                String.valueOf(RefreshRateUtils.getPeakRefreshRate(requireContext())));
    }
}
