package com.ev.ffoptimizer;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Display;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

import java.util.Locale;

/**
 * Small live-telemetry overlay: free RAM %, battery temperature, battery %
 * and current display refresh rate. Display-only and non-touchable, so it
 * never blocks the game. Stoppable from the app or its notification.
 */
public class OverlayService extends Service {

    public static volatile boolean running = false;
    public static final String ACTION_STOP = "com.ev.ffoptimizer.STOP_OVERLAY";

    private static final int NOTIF_ID = 42;
    private static final String CHANNEL_ID = "ff_overlay";

    private WindowManager wm;
    private TextView pill;
    private WindowManager.LayoutParams pillLp;
    private int accentColor = Color.rgb(0, 229, 160);

    // Same accent palettes as MainActivity (green / orange / cyan / purple).
    private static final int[] ACCENTS = {
            Color.rgb(0, 229, 160), Color.rgb(255, 140, 0),
            Color.rgb(0, 184, 255), Color.rgb(176, 96, 255)
    };
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updatePill();
            handler.postDelayed(this, 2000);
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startAsForeground();
        if (pill == null) {
            if (!showPill()) {
                stopSelf();
                return START_NOT_STICKY;
            }
            handler.post(ticker);
        } else {
            // Settings changed while running: re-read prefs and re-place.
            applyPillSettings();
        }
        running = true;
        return START_STICKY;
    }

    private void startAsForeground() {
        NotificationManager nm =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm != null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "FF Optimizer EV V1 overlay", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Live RAM / temperature overlay");
            nm.createNotificationChannel(ch);
        }
        Intent stop = new Intent(this, OverlayService.class).setAction(ACTION_STOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                        ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent stopPi = PendingIntent.getService(this, 1, stop, piFlags);
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(this, 2, open, piFlags);

        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        Notification n = b
                .setContentTitle("FF Optimizer EV V1 overlay ON")
                .setContentText("RAM / temperature showing over the game")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(openPi)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPi)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private boolean showPill() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && !Settings.canDrawOverlays(this)) {
            return false;
        }
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        if (wm == null) return false;

        pill = new TextView(this);
        pill.setTypeface(Typeface.DEFAULT_BOLD);
        pill.setText("RAM …");

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        pillLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        applyPillSettings();
        try {
            wm.addView(pill, pillLp);
            return true;
        } catch (Exception e) {
            pill = null;
            return false;
        }
    }

    /** Position (top-left/top-right), size (small/large) and accent from prefs. */
    private void applyPillSettings() {
        if (pill == null || pillLp == null) return;
        SharedPreferences prefs = getSharedPreferences("ff_optimizer", MODE_PRIVATE);
        int pos = prefs.getInt("overlay_pos", 0);
        int size = prefs.getInt("overlay_size", 0);
        int accentIdx = Math.max(0, Math.min(ACCENTS.length - 1,
                prefs.getInt("accent", 0)));
        accentColor = ACCENTS[accentIdx];
        boolean large = size == 1;
        pill.setTextSize(large ? 15 : 12);
        pill.setPadding(dp(large ? 14 : 10), dp(large ? 9 : 6),
                dp(large ? 14 : 10), dp(large ? 9 : 6));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(190, 7, 11, 16));
        bg.setCornerRadius(dp(999));
        bg.setStroke(dp(1), Color.argb(160, Color.red(accentColor),
                Color.green(accentColor), Color.blue(accentColor)));
        pill.setBackground(bg);
        pillLp.gravity = Gravity.TOP | (pos == 1 ? Gravity.END : Gravity.START);
        pillLp.x = dp(10);
        pillLp.y = dp(48);
        if (wm != null && pill.getParent() != null) {
            try { wm.updateViewLayout(pill, pillLp); } catch (Exception ignored) {}
        }
    }

    private void updatePill() {
        if (pill == null) return;
        try {
            ActivityManager am =
                    (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            if (am != null) am.getMemoryInfo(mi);
            int freePct = mi.totalMem > 0
                    ? Math.round(mi.availMem * 100f / mi.totalMem) : 0;

            int battPct = -1;
            double temp = 0;
            Intent battery = registerReceiver(
                    null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (scale > 0) battPct = Math.round(level * 100f / scale);
                temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0;
            }

            float hz = 0;
            if (wm != null) {
                Display d = wm.getDefaultDisplay();
                if (d != null) hz = d.getRefreshRate();
            }

            pill.setTextColor(temp >= 42 ? Color.rgb(255, 82, 82)
                    : temp >= 38 ? Color.rgb(255, 176, 0)
                    : accentColor);
            pill.setText(String.format(Locale.US,
                    "RAM %d%% free · %.1f°C · 🔋%d%% · %.0fHz",
                    freePct, temp, battPct, hz));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(ticker);
        if (wm != null && pill != null) {
            try { wm.removeView(pill); } catch (Exception ignored) {}
        }
        pill = null;
        pillLp = null;
        super.onDestroy();
    }
}
