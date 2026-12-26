/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.charge;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import com.android.settingslib.drawer.DynamicSummary;
import com.android.settingslib.drawer.EntriesProvider;
import com.android.settingslib.drawer.EntryController;
import com.android.settingslib.drawer.ProviderSwitch;

import org.lineageos.settings.R;

import java.util.List;

/** Adds the bypass charging switch to the battery settings, without a screen of its own. */
public class BypassChargeProvider extends EntriesProvider {

    private static final String AUTHORITY = "org.lineageos.settings.charge";
    private static final String CATEGORY_BATTERY = "com.android.settings.category.ia.battery";
    private static final String KEY_BYPASS_CHARGE = "bypass_charge";

    @Override
    protected List<? extends EntryController> createEntryControllers() {
        return List.of(new BypassChargeController(getContext()));
    }

    /** Refreshes the switch after something else changed bypass charging. */
    static void notifyChanged(Context context) {
        final ContentResolver resolver = context.getContentResolver();
        resolver.notifyChange(buildUri(METHOD_IS_CHECKED), null);
        resolver.notifyChange(buildUri(METHOD_GET_DYNAMIC_SUMMARY), null);
    }

    private static Uri buildUri(String method) {
        return new Uri.Builder()
                .scheme(ContentResolver.SCHEME_CONTENT)
                .authority(AUTHORITY)
                .appendPath(method)
                .appendPath(KEY_BYPASS_CHARGE)
                .build();
    }

    private static class BypassChargeController extends EntryController
            implements DynamicSummary, ProviderSwitch {

        private final Context mContext;
        private final ChargeUtils mChargeUtils;

        BypassChargeController(Context context) {
            mContext = context;
            mChargeUtils = new ChargeUtils(context);
        }

        @Override
        public String getKey() {
            return KEY_BYPASS_CHARGE;
        }

        @Override
        protected MetaData getMetaData() {
            return new MetaData(CATEGORY_BATTERY)
                    .setTitle(R.string.charge_bypass_title);
        }

        @Override
        public String getDynamicSummary() {
            if (!mChargeUtils.isBypassChargeSupported()) {
                return mContext.getString(R.string.charge_bypass_unavailable);
            }
            return mContext.getString(mChargeUtils.isBypassChargeEnabled()
                    ? R.string.charge_bypass_warning : R.string.charge_bypass_summary);
        }

        @Override
        public boolean isSwitchChecked() {
            return mChargeUtils.isBypassChargeEnabled();
        }

        @Override
        public boolean onSwitchCheckedChanged(boolean checked) {
            mChargeUtils.enableBypassCharge(checked);
            if (mChargeUtils.isBypassChargeEnabled() != checked) {
                return false;
            }
            BypassChargeTileService.updateTile(mContext);
            return true;
        }

        @Override
        public String getSwitchErrorMessage(boolean attemptedChecked) {
            if (attemptedChecked) {
                final ChargeUtils.SafetyCheckResult safetyCheck =
                        mChargeUtils.performSafetyChecks();
                if (!safetyCheck.isSafe()) {
                    return safetyCheck.getReason();
                }
            }
            return mContext.getString(R.string.parts_apply_failed);
        }
    }
}
