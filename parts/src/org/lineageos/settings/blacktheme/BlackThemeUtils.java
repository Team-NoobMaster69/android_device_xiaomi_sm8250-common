/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.blacktheme;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.om.IOverlayManager;
import android.content.om.OverlayInfo;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.PatternMatcher;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;

public final class BlackThemeUtils {

    private static final String TAG = "BlackThemeUtils";
    private static final String OVERLAY_PACKAGE = "org.lineageos.settings.overlay.blacktheme";

    private BlackThemeUtils() {}

    private static IOverlayManager getOverlayManager() {
        return IOverlayManager.Stub.asInterface(
                ServiceManager.getService(Context.OVERLAY_SERVICE));
    }

    private static OverlayInfo getOverlayInfo(Context context) {
        try {
            return getOverlayManager().getOverlayInfo(OVERLAY_PACKAGE, context.getUserId());
        } catch (RemoteException e) {
            Log.e(TAG, "Failed to get overlay info", e);
            return null;
        }
    }

    public static boolean isAvailable(Context context) {
        return getOverlayInfo(context) != null;
    }

    public static boolean isEnabled(Context context) {
        final OverlayInfo info = getOverlayInfo(context);
        return info != null && info.isEnabled();
    }

    public static boolean setEnabled(Context context, boolean enabled) {
        final IOverlayManager overlayManager = getOverlayManager();
        final int userId = context.getUserId();
        try {
            // Stay above the palette overlays created by SystemUI
            if (enabled) {
                overlayManager.setHighestPriority(OVERLAY_PACKAGE, userId);
            }
            return overlayManager.setEnabled(OVERLAY_PACKAGE, enabled, userId);
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "Failed to set overlay state", e);
            return false;
        }
    }

    /**
     * Moves the overlay back above the palette ones, as those get on top of it whenever they
     * are registered again. This is a no-op if the overlay is already the topmost one.
     */
    private static void restorePriority(Context context) {
        if (!isEnabled(context)) {
            return;
        }
        try {
            getOverlayManager().setHighestPriority(OVERLAY_PACKAGE, context.getUserId());
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "Failed to restore overlay priority", e);
        }
    }

    /** Restores the overlay priority now and every time the framework overlays change. */
    public static void startMonitoring(Context context) {
        final HandlerThread thread = new HandlerThread(TAG);
        thread.start();
        final Handler handler = new Handler(thread.getLooper());

        final IntentFilter filter = new IntentFilter(Intent.ACTION_OVERLAY_CHANGED);
        filter.addDataScheme("package");
        filter.addDataSchemeSpecificPart("android", PatternMatcher.PATTERN_LITERAL);
        context.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context receiverContext, Intent intent) {
                restorePriority(context);
            }
        }, filter, null /* broadcastPermission */, handler, Context.RECEIVER_NOT_EXPORTED);

        handler.post(() -> restorePriority(context));
    }
}
