package com.ev.ffoptimizer;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;

/**
 * Separate Low / Mid / High end device modes, shared by MainActivity and
 * the overlay. Auto-detection uses total RAM, Android's low-RAM flag and
 * CPU cores; the user's manual choice (Auto/Low/Mid/High) is saved and
 * always wins over auto-detection.
 *
 * Marketed RAM is higher than totalMem (usable memory), so thresholds sit
 * between classes: a "4 GB" phone reports under 4 GiB, "6-8 GB" phones
 * report roughly 5.5-7.8 GiB, and "12 GB+" phones report over ~10.5 GiB.
 */
final class DeviceMode {

    static final int AUTO = -1;
    static final int LOW = 0;
    static final int MID = 1;
    static final int HIGH = 2;

    static final String PREF_KEY = "device_mode";

    private DeviceMode() {}

    static long totalRamBytes(Context context) {
        try {
            ActivityManager am = (ActivityManager)
                    context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return 0;
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            return mi.totalMem;
        } catch (Exception e) {
            return 0;
        }
    }

    static boolean isLowRamDevice(Context context) {
        try {
            ActivityManager am = (ActivityManager)
                    context.getSystemService(Context.ACTIVITY_SERVICE);
            return am != null && am.isLowRamDevice();
        } catch (Exception e) {
            return false;
        }
    }

    static int cores() {
        return Runtime.getRuntime().availableProcessors();
    }

    /** Detected class: Low <= ~4 GB, Mid ~6-8 GB, High >= ~12 GB. */
    static int detectedMode(Context context) {
        long ram = totalRamBytes(context);
        double gib = ram / 1073741824.0;
        if (isLowRamDevice(context) || cores() <= 4
                || (ram > 0 && gib <= 4.5)) {
            return LOW;
        }
        if (gib >= 10.5 && cores() >= 8) return HIGH;
        return MID;
    }

    /** Saved manual choice: AUTO, LOW, MID or HIGH. */
    static int selectedMode(Context context) {
        SharedPreferences prefs =
                context.getSharedPreferences("ff_optimizer", Context.MODE_PRIVATE);
        int v = prefs.getInt(PREF_KEY, AUTO);
        return (v >= LOW && v <= HIGH) ? v : AUTO;
    }

    /** Mode actually in effect: manual choice, or detected when Auto. */
    static int effectiveMode(Context context) {
        int sel = selectedMode(context);
        return sel == AUTO ? detectedMode(context) : sel;
    }

    static String name(int mode) {
        switch (mode) {
            case LOW: return "Low-end";
            case HIGH: return "High-end";
            default: return "Mid-end";
        }
    }
}
