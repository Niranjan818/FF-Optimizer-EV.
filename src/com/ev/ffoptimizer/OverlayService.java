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
import android.view.Choreographer;
import android.view.Display;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

import java.util.Locale;

/**
 * FPS overlay pill: current display FPS (measured with Choreographer frame
 * callbacks over a rolling window), plus free RAM % and battery temperature.
 * Note: this measures the display vsync cadence from outside the game; the
 * game's exact internal FPS cannot be read by another app. Display-only and
 * non-touchable, so it never blocks the game. Stoppable from the app or its
 * notification.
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
    // Device mode scales the overlay: Low = slower secondary updates,
    // longer FPS window, FPS-only pill; Mid = balanced; High = fast.
    private int deviceMode = DeviceMode.MID;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateSecondary();
            // Secondary values, extra light in v16: Low 8s, Mid 6s,
            // High 4s. RAM/temp change slowly; checking less = less lag.
            handler.postDelayed(this, deviceMode == DeviceMode.LOW ? 8000
                    : deviceMode == DeviceMode.MID ? 6000 : 4000);
        }
    };

    // Current-FPS measurement: count Choreographer frames over a rolling
    // ~500 ms window, then FPS = frames / elapsed seconds.
    private Choreographer choreographer;
    private boolean fpsRunning = false;
    private long fpsWindowStartNanos = 0;
    private int fpsWindowFrames = 0;
    private int currentFps = -1;
    private int freePct = -1;
    private double tempC = 0;
    private float refreshHz = 0;
    private String lastPillText = "";
    private int lastPillColor = 0;
    private final Choreographer.FrameCallback fpsCallback =
            new Choreographer.FrameCallback() {
                @Override
                public void doFrame(long frameTimeNanos) {
                    if (!fpsRunning) return;
                    if (fpsWindowStartNanos == 0) {
                        fpsWindowStartNanos = frameTimeNanos;
                        fpsWindowFrames = 0;
                    }
                    fpsWindowFrames++;
                    long elapsed = frameTimeNanos - fpsWindowStartNanos;
                    // FPS window, longer in v16 for every mode so the
                    // pill redraws rarely: Low 1.5 s, Mid 1 s, High
                    // 0.75 s. Steadier reading, less work over the game.
                    long windowNanos = deviceMode == DeviceMode.LOW
                            ? 1_500_000_000L
                            : deviceMode == DeviceMode.MID
                                    ? 1_000_000_000L : 750_000_000L;
                    if (elapsed >= windowNanos) {
                        currentFps = Math.round(
                                fpsWindowFrames * 1_000_000_000f / elapsed);
                        fpsWindowStartNanos = frameTimeNanos;
                        fpsWindowFrames = 0;
                        renderPill();
                    }
                    if (choreographer != null) {
                        choreographer.postFrameCallback(this);
                    }
                }
            };

    private void startFpsMeter() {
        if (fpsRunning) return;
        choreographer = Choreographer.getInstance();
        fpsRunning = true;
        fpsWindowStartNanos = 0;
        fpsWindowFrames = 0;
        currentFps = -1;
        choreographer.postFrameCallback(fpsCallback);
    }

    private void stopFpsMeter() {
        fpsRunning = false;
        if (choreographer != null) {
            choreographer.removeFrameCallback(fpsCallback);
        }
    }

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
            startFpsMeter();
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
            ch.setDescription("Current FPS overlay");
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
                .setContentText("Current FPS showing over the game")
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
        pill.setText("FPS …");

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        pillLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        // Keep the screen on while the gaming overlay runs,
                        // so it never dims mid-game. Stops with the overlay.
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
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
        deviceMode = DeviceMode.effectiveMode(this);
        int pos = prefs.getInt("overlay_pos", 0);
        int size = prefs.getInt("overlay_size", 0);
        int accentIdx = Math.max(0, Math.min(ACCENTS.length - 1,
                prefs.getInt("accent", 0)));
        accentColor = ACCENTS[accentIdx];
        // Smaller pill by default in v16 (less area redrawn over the
        // game); Large still available, Low always uses Small.
        boolean large = size == 1 && deviceMode != DeviceMode.LOW;
        pill.setTextSize(large ? 16 : 12.5f);
        pill.setPadding(dp(large ? 12 : 8), dp(large ? 7 : 4),
                dp(large ? 12 : 8), dp(large ? 7 : 4));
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

    /** Refresh secondary values (RAM %, temperature, refresh rate). */
    private void updateSecondary() {
        try {
            ActivityManager am =
                    (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            if (am != null) am.getMemoryInfo(mi);
            freePct = mi.totalMem > 0
                    ? Math.round(mi.availMem * 100f / mi.totalMem) : -1;

            Intent battery = registerReceiver(
                    null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                tempC = battery.getIntExtra(
                        BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0;
            }

            if (wm != null) {
                Display d = wm.getDefaultDisplay();
                if (d != null) refreshHz = d.getRefreshRate();
            }
        } catch (Exception ignored) {
        }
        renderPill();
    }

    private void renderPill() {
        if (pill == null) return;
        try {
            int color = accentColor;
            if (currentFps >= 0 && refreshHz > 0) {
                float ratio = currentFps / refreshHz;
                if (ratio < 0.5f) color = Color.rgb(255, 82, 82);
                else if (ratio < 0.9f) color = Color.rgb(255, 176, 0);
            }
            if (tempC >= 42) color = Color.rgb(255, 82, 82);
            String fpsText = currentFps >= 0
                    ? String.format(Locale.US, "FPS %d", currentFps)
                    : "FPS …";
            // Low-end pill is FPS-only: shorter text, less drawing.
            String newText = deviceMode == DeviceMode.LOW ? fpsText
                    : freePct >= 0
                    ? String.format(Locale.US,
                            "%s  ·  RAM %d%%  ·  %.0f°C", fpsText, freePct, tempC)
                    : fpsText;
            // Lightweight: only touch the view when something changed.
            if (!newText.equals(lastPillText) || color != lastPillColor) {
                lastPillText = newText;
                lastPillColor = color;
                pill.setTextColor(color);
                pill.setText(newText);
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        stopFpsMeter();
        handler.removeCallbacks(ticker);
        if (wm != null && pill != null) {
            try { wm.removeView(pill); } catch (Exception ignored) {}
        }
        pill = null;
        pillLp = null;
        super.onDestroy();
    }
}
