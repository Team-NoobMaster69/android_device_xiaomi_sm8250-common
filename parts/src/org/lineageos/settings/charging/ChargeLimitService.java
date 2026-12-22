/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.charging;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.IBinder;

/** Watches the battery level while a charge limit is set. */
public class ChargeLimitService extends Service {

    private static final IntentFilter BATTERY_FILTER =
            new IntentFilter(Intent.ACTION_BATTERY_CHANGED);

    private final BroadcastReceiver mBatteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            ChargeLimitUtils.update(context, intent);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        registerReceiver(mBatteryReceiver, BATTERY_FILTER);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Apply a limit changed while the service was already running.
        final Intent battery = registerReceiver(null, BATTERY_FILTER);
        if (battery != null) {
            ChargeLimitUtils.update(this, battery);
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        unregisterReceiver(mBatteryReceiver);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
