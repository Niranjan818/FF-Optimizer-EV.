package com.ev.ffoptimizer;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.Process;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.util.DisplayMetrics;
import android.text.InputType;
import android.text.SpannableString;
import android.text.TextWatcher;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.Display;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.lang.ref.WeakReference;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

public class MainActivity extends Activity {

    // Palette: near-black gaming theme, electric green + orange accents
    // GameBoost identity: lime green on deep green-black.
    private static final int BG = Color.rgb(10, 14, 22);
    private static final int CARD = Color.rgb(18, 24, 36);
    private static final int CARD2 = Color.rgb(14, 19, 29);
    private static final int BORDER = Color.rgb(42, 54, 72);
    private static final int ORANGE = Color.rgb(255, 122, 0);
    private static final int AMBER = Color.rgb(255, 176, 0);
    private static final int RED = Color.rgb(255, 82, 82);
    private static final int TEXT = Color.rgb(242, 247, 251);
    private static final int MUTED = Color.rgb(160, 172, 190);

    private static final String[] FF_PACKAGES = {
            "com.dts.freefireth",
            "com.dts.freefiremax",
            "com.dts.freefireindia",
            "com.dts.freefire"
    };

    private static final String[] RAM_LABELS = {"2 GB", "3 GB", "4 GB", "6 GB", "8 GB+"};
    private static final String[] RAM_SETTINGS = {
            "Graphics: Smooth\nHigh FPS: Normal\nShadow: Off\nHigh Res: Off\nEffects: Off\nPerformance Mode: On",
            "Graphics: Smooth\nHigh FPS: Try High, use Normal if it heats up\nShadow: Off\nHigh Res: Off\nEffects: Off\nPerformance Mode: On",
            "Graphics: Smooth (try Standard if the phone stays cool)\nHigh FPS: High\nShadow: Off\nHigh Res: Off\nEffects: Low / Off\nPerformance Mode: On",
            "Graphics: Standard\nHigh FPS: High\nShadow: Off\nHigh Res: Normal\nEffects: Low\nIf it heats up, lower Graphics to Smooth",
            "Graphics: Standard / Ultra\nHigh FPS: High\nShadow: Off (enemies are easier to see)\nHigh Res: Normal / High\nIf it heats up, lower Ultra to Standard"
    };

    private static final String[] PROBLEM_LABELS = {"Lag / FPS", "Phone heat", "Ping"};
    private static final String[] PROBLEM_TIPS = {
            "If it stutters in fights, lower High FPS by one step. Steady FPS is more important than a big number. Press RAM BOOST before opening the game.",
            "Do not play while charging, remove the phone cover, and lower brightness a little. Heat kills FPS.",
            "Ping problems are network problems, not graphics. Use 5GHz Wi-Fi or stable mobile data, and pause all downloads."
    };


    private SharedPreferences prefs;
    private RamGaugeView gauge;
    private TextView gaugeSub;
    private TextView modelText;
    private TextView tileRam, tileRamSub, tileStorage, tileStorageSub;
    private TextView tileBattery, tileBatterySub, tileTemp, tileTempSub;
    private TextView tileRefresh, tileRefreshSub, tileDisplay, tileDisplaySub;
    private TextView tileCpu, tileCpuSub, tileAndroid, tileAndroidSub;
    private Button fpsBtn;
    private TextView fpsResult;
    private FpsTestView fpsAnim;
    private boolean fpsRunning = false;
    private long fpsStartNanos, fpsLastNanos, fpsWorstNanos, fpsLiveStamp;
    private int fpsFrames, fpsJank, fpsDropped, fpsLiveFrames;
    private final Choreographer.FrameCallback fpsCallback =
            new Choreographer.FrameCallback() {
                @Override public void doFrame(long frameTimeNanos) {
                    onFpsFrame(frameTimeNanos);
                }
            };
    private LinearLayout bloatListBox;
    private EditText bloatSearch;
    private Button bloatShowMore;
    private final List<String[]> bloatEntries = new ArrayList<>(); // pkg,label,brand,systemFlag
    private int bloatShown = 30;
    private TextView logText;
    private TextView stepText;
    private ProgressBar boostProgress;
    private LinearLayout resultCard;
    private TextView resultBig;
    private TextView resultSub;
    private LinearLayout settingsBox;
    private TextView tipText;
    private Button optimizeBtn;
    private Button openFfBtn;
    private final List<Button> ramButtons = new ArrayList<>();
    private final List<Button> problemButtons = new ArrayList<>();
    private int selectedRam = 2;
    private int selectedProblem = 0;

    // ---- App state ----
    // Accent palettes: {accent, accent2, text-on-accent}. Read at UI-build
    // time; changing the picker saves the choice and recreates the activity.
    private static final int[][] ACCENT_PALETTES = {
            {Color.rgb(212, 175, 55), Color.rgb(245, 214, 123), Color.rgb(24, 18, 4)}, // Heaven Society gold (default)
            {Color.rgb(166, 255, 77), Color.rgb(120, 255, 170), Color.rgb(14, 18, 16)}, // green
            {Color.rgb(0, 184, 255), Color.rgb(0, 229, 255), Color.rgb(0, 22, 34)},    // cyan
            {Color.rgb(176, 96, 255), Color.rgb(232, 84, 220), Color.WHITE}           // purple
    };
    private static final String[] ACCENT_NAMES = {"Gold", "Green", "Cyan", "Purple"};
    private int accent = ACCENT_PALETTES[0][0];
    private int accent2 = ACCENT_PALETTES[0][1];
    private int darkOnAccent = ACCENT_PALETTES[0][2];

    private LinearLayout homeRoot, toolsRoot, appsRoot;
    private LinearLayout hudRoot, monitorRoot, historyRoot;
    private ScrollView homeScroll, toolsScroll, appsScroll;
    private ScrollView hudScroll, monitorScroll, historyScroll;
    private TextView hudPreview;
    private LinearLayout historyListBox;
    private final Map<String, TextView> monitorVals = new HashMap<>();
    private EditText gameSearch;
    private LinearLayout gameListBox;
    private Button gameShowMore;
    private int gameShown = pageSize();
    private final List<AppEntry> gameEntries = new ArrayList<>();
    private boolean gamesLoaded = false;
    private final List<Button> tabButtons = new ArrayList<>();
    private ScrollView licensesScroll;
    private boolean licensesOpen = false;

    // Glide-style icon loading, implemented in this app's own code (no
    // third-party image library is bundled): shared in-memory LruCache of
    // decoded app icons + background loading + placeholder + stale-load
    // guard, reused by Games, App Manager and Bloatware lists.
    private static final LruCache<String, Bitmap> ICON_CACHE = createIconCache();
    private static final int ICON_CACHE_FULL_KB = ICON_CACHE.maxSize();
    // ThreadPoolExecutor (not a fixed pool) so device mode can scale icon
    // loading threads: Low 1, Mid 1, High 2 (lag-first).
    private static final ThreadPoolExecutor ICON_EXECUTOR =
            (ThreadPoolExecutor) Executors.newFixedThreadPool(3, r -> {
                Thread t = new Thread(r, "icon-loader");
                t.setDaemon(true);
                // Background priority: icon work must never compete with a game.
                t.setPriority(Thread.MIN_PRIORITY + 1);
                return t;
            });
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final Map<String, List<WeakReference<ImageView>>> ICON_WAITERS =
            new HashMap<>();

    private static LruCache<String, Bitmap> createIconCache() {
        // ~1/16 of the app heap, in KB.
        int kb = (int) (Runtime.getRuntime().maxMemory() / 1024 / 16);
        return new LruCache<String, Bitmap>(Math.max(1024, kb)) {
            @Override protected int sizeOf(String key, Bitmap bmp) {
                return Math.max(1, bmp.getByteCount() / 1024);
            }
        };
    }
    private int selectedTab = 0;

    private Button primaryBtn;
    private TextView deviceModeStatus;
    private TextView deviceModeTips;
    private TextView lagFixTips;
    private final List<Button> deviceModeButtons = new ArrayList<>();
    private int detectedMode = DeviceMode.MID;
    private int selectedMode = DeviceMode.AUTO;
    private int effectiveMode = DeviceMode.MID;
    private long lastMonitorUpdateMs = 0;
    private Switch gamePrioritySwitch;
    private TextView gamePriorityStatus;
    private Button ffBatteryBtn;
    private Button restoreBtn;
    private TextView protectedStatus;
    private TextView readyText;
    private float refreshRateHz = 60f;
    private boolean gamesPageBuilt = false;
    private long lastAppsLoadMs = 0;
    private boolean boosting = false;
    private boolean preserveLog = false;
    private Switch gamingSwitch;
    private boolean gamingSuppress = false;
    private TextView gamingStatus;
    private LinearLayout gamingGrantBox;
    private Button grantDndBtn, grantWriteBtn;

    private TextView battLevelV, battLevelS, battTempV, battTempS;
    private TextView battVoltV, battVoltS, battCurrV, battCurrS;
    private TextView battWattV, battWattS, battHealthV, battHealthS;
    private TextView battStateText;

    private int sensStyle = 1;    // 0 Rush, 1 Balanced, 2 Sniper
    private int sensDpi = 440;
    private final List<Button> sensStyleButtons = new ArrayList<>();
    private TextView sensDpiLabel;
    private LinearLayout sensResultBox;

    private final List<Button> themeButtons = new ArrayList<>();

    private static class AppEntry {
        String pkg, label;
        boolean system;
        long size = -1; // bytes, -1 = unknown
        android.graphics.drawable.Drawable icon;
        boolean freeFire;
    }
    private final List<AppEntry> appEntries = new ArrayList<>();
    private LinearLayout appListBox;
    private EditText appSearch;
    private Button appShowMore;
    private TextView usageNote;
    private Button usageBtn;
    private final List<Button> appSortButtons = new ArrayList<>();
    private int appShown = 30;
    private int appSort = 0; // 0 = name, 1 = size
    private boolean appsLoaded = false;
    private boolean resumedOnce = false;
    private int appLoadGen = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        prefs = getSharedPreferences("ff_optimizer", MODE_PRIVATE);
        selectedRam = prefs.getInt("ram", closestRamIndex());
        selectedProblem = prefs.getInt("problem", 0);
        int accentIdx = Math.max(0, Math.min(ACCENT_PALETTES.length - 1,
                prefs.getInt("accent", 0)));
        accent = ACCENT_PALETTES[accentIdx][0];
        accent2 = ACCENT_PALETTES[accentIdx][1];
        darkOnAccent = ACCENT_PALETTES[accentIdx][2];
        selectedTab = prefs.getInt("tab", 0);
        if (selectedTab != 0 && selectedTab != 4 && selectedTab != 5) selectedTab = 0;
        // v17: FPS overlay removed (lag) — clear its old saved settings.
        prefs.edit().remove("overlay_pos").remove("overlay_size").apply();
        sensStyle = Math.max(0, Math.min(2, prefs.getInt("sens_style", 1)));
        sensDpi = Math.max(320, Math.min(640, prefs.getInt("sens_dpi",
                getResources().getDisplayMetrics().densityDpi)));
        cleanupOldAutoBoostSchedule();
        detectedMode = DeviceMode.detectedMode(this);
        selectedMode = DeviceMode.selectedMode(this);
        effectiveMode = DeviceMode.effectiveMode(this);
        gameShown = pageSize();
        applyIconLimits();
        buildUi();
        updateDeviceModeUi();
        refreshDevice();
        updateRamUi();
        updateProblemUi();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (fpsRunning) stopFpsTest(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (gauge != null) refreshDevice();
        refreshUsageUi();
        updateGamingGrants();
        updateFfBatteryButton();
        updateRestoreButton();
        updateProtectedStatus();
        // Returning from uninstall / usage-access settings: reload app list.
        if (resumedOnce && gamesPageBuilt && appsLoaded
                && System.currentTimeMillis() - lastAppsLoadMs > 60000) loadApps();
        resumedOnce = true;
    }

    // ---------- Drawing helpers ----------

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private GradientDrawable gradient(int[] colors, int radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, colors);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private StateListDrawable primaryBg(int[] normal, int[] pressed, int radiusDp) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, gradient(pressed, radiusDp));
        s.addState(new int[]{-android.R.attr.state_enabled},
                rounded(Color.rgb(38, 52, 66), radiusDp, 0, 0));
        s.addState(new int[]{}, gradient(normal, radiusDp));
        return s;
    }

    private StateListDrawable ghostBg() {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},
                rounded(Color.rgb(24, 38, 54), 14, accent, 1));
        s.addState(new int[]{}, rounded(CARD2, 14, BORDER, 1));
        return s;
    }

    private TextView text(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(dp(2), 1.05f);
        return t;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(rounded(CARD, 20, BORDER, 1));
        c.setElevation(dp(3));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(7), 0, dp(7));
        parent.addView(c, lp);
        return c;
    }

    private void sectionTitle(LinearLayout parent, String title, String sub) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View bar = new View(this);
        bar.setBackground(gradient(new int[]{accent, accent2}, 3));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(4), dp(20));
        blp.setMargins(0, 0, dp(10), 0);
        row.addView(bar, blp);
        row.addView(text(title, 17, TEXT, true));
        parent.addView(row);
        if (sub != null) {
            TextView s = text(sub, 13, MUTED, false);
            s.setPadding(dp(14), dp(4), 0, dp(2));
            parent.addView(s);
        }
    }

    private Button ghostButton(String label, int fg) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(fg);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setBackground(ghostBg());
        b.setMinHeight(dp(48));
        b.setPadding(dp(12), dp(8), dp(12), dp(8));
        b.setStateListAnimator(null);
        pressFx(b);
        return b;
    }

    private Button chip(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setMinHeight(dp(44));
        b.setMinimumWidth(0);
        b.setPadding(dp(4), dp(6), dp(4), dp(6));
        b.setStateListAnimator(null);
        pressFx(b);
        return b;
    }

    private void styleChip(Button b, boolean on) {
        if (on) {
            b.setBackground(primaryBg(
                    new int[]{accent, accent2},
                    new int[]{darken(accent, 0.72f), darken(accent2, 0.72f)}, 999));
            b.setTextColor(darkOnAccent);
            b.setTypeface(Typeface.DEFAULT_BOLD);
        } else {
            b.setBackground(rounded(CARD2, 999, BORDER, 1));
            b.setTextColor(MUTED);
            b.setTypeface(Typeface.DEFAULT);
        }
    }

    // ---------- RAM gauge ----------

    private class RamGaugeView extends View {
        private float percent = 0f; // 0..1 free
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);

        RamGaugeView(Context c) {
            super(c);
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeCap(Paint.Cap.ROUND);
            track.setColor(Color.rgb(28, 40, 56));
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeCap(Paint.Cap.ROUND);
            big.setColor(TEXT);
            big.setTypeface(Typeface.DEFAULT_BOLD);
            big.setTextAlign(Paint.Align.CENTER);
            small.setColor(MUTED);
            small.setTypeface(Typeface.DEFAULT_BOLD);
            small.setTextAlign(Paint.Align.CENTER);
        }

        void setPercent(float p, boolean animate) {
            final float target = Math.max(0f, Math.min(1f, p));
            if (!animate) {
                percent = target;
                invalidate();
                return;
            }
            ValueAnimator a = ValueAnimator.ofFloat(percent, target);
            a.setDuration(350); // v16: shorter = less lag, all modes
            a.setInterpolator(new DecelerateInterpolator());
            a.addUpdateListener(v -> {
                percent = (Float) v.getAnimatedValue();
                invalidate();
            });
            a.start();
        }

        private int gaugeColor() {
            if (percent >= 0.35f) return accent;
            if (percent >= 0.20f) return AMBER;
            return RED;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int size = dp(132);
            setMeasuredDimension(size, size);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float stroke = dp(15);
            float pad = stroke / 2f + dp(4);
            RectF rect = new RectF(pad, pad, getWidth() - pad, getHeight() - pad);
            track.setStrokeWidth(stroke);
            arc.setStrokeWidth(stroke);
            arc.setColor(gaugeColor());
            canvas.drawArc(rect, -90, 360, false, track);
            if (percent > 0.005f) {
                canvas.drawArc(rect, -90, 360 * percent, false, arc);
            }
            big.setTextSize(dp(40));
            small.setTextSize(dp(11));
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            canvas.drawText(Math.round(percent * 100) + "%", cx, cy + dp(6), big);
            canvas.drawText("FREE  RAM", cx, cy + dp(30), small);
        }
    }

    // ---------- UI building ----------

    private LinearLayout statTile(LinearLayout row, String label,
                                  TextView[] valueOut, TextView[] subOut) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackground(rounded(CARD2, 16, BORDER, 1));
        tile.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        row.addView(tile, lp);
        TextView lab = text(label, 11, MUTED, true);
        lab.setLetterSpacing(0.08f);
        tile.addView(lab);
        TextView val = text("—", 19, TEXT, true);
        val.setPadding(0, dp(3), 0, 0);
        tile.addView(val);
        TextView sub = text("", 12, MUTED, false);
        tile.addView(sub);
        valueOut[0] = val;
        subOut[0] = sub;
        return tile;
    }

    private ScrollView tabScroll(LinearLayout[] rootOut) {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(root);
        rootOut[0] = root;
        return scroll;
    }

    private void buildUi() {
        LinearLayout[] holder = new LinearLayout[1];
        homeScroll = tabScroll(holder); homeRoot = holder[0];
        hudScroll = tabScroll(holder); hudRoot = holder[0];
        monitorScroll = tabScroll(holder); monitorRoot = holder[0];
        historyScroll = tabScroll(holder); historyRoot = holder[0];
        appsScroll = tabScroll(holder); appsRoot = holder[0];
        toolsScroll = tabScroll(holder); toolsRoot = holder[0];
        LinearLayout root = homeRoot;

        // ---- Header ----
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{darken(accent, 0.20f), Color.rgb(9, 24, 38), darken(accent2, 0.20f)});
        headerBg.setCornerRadius(dp(24));
        headerBg.setStroke(dp(1), darken(accent, 0.45f));
        header.setBackground(headerBg);
        header.setElevation(dp(4));
        header.setPadding(dp(18), dp(18), dp(18), dp(18));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.setMargins(0, 0, 0, dp(7));
        root.addView(header, hlp);

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        int logoId = getResources().getIdentifier(
                "ic_launcher", "drawable", getPackageName());
        if (logoId != 0) logo.setImageResource(logoId);
        logo.setContentDescription("Heaven Society logo");
        headerRow.addView(logo, new LinearLayout.LayoutParams(dp(64), dp(64)));

        LinearLayout headerTexts = new LinearLayout(this);
        headerTexts.setOrientation(LinearLayout.VERTICAL);
        headerTexts.setPadding(dp(14), 0, 0, 0);
        TextView title = text("HEAVEN SOCIETY", 24, TEXT, true);
        title.setLetterSpacing(0.04f);
        headerTexts.addView(title);
        headerTexts.addView(text("Free Fire Game Booster  •  2.0", 14,
                Color.rgb(170, 220, 205), false));
        headerRow.addView(headerTexts, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(headerRow);

        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(0, dp(14), 0, 0);
        String[] headerChips = {"NO ROOT", "NO ADS", "NO INTERNET"};
        for (String c : headerChips) {
            TextView chip = text(c, 11, accent, true);
            chip.setLetterSpacing(0.06f);
            chip.setBackground(rounded(accentAlpha(40), 999, accentAlpha(110), 1));
            chip.setPadding(dp(10), dp(4), dp(10), dp(4));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, 0, dp(7), 0);
            chipRow.addView(chip, clp);
        }
        header.addView(chipRow);

        buildReadyCheckCard(root);

        // ---- RAM gauge + device stats ----
        LinearLayout deviceCard = card(root);
        sectionTitle(deviceCard, "Phone status", null);
        modelText = text("", 13, MUTED, false);
        modelText.setPadding(dp(14), dp(2), 0, dp(4));
        deviceCard.addView(modelText);

        LinearLayout gaugeWrap = new LinearLayout(this);
        gaugeWrap.setOrientation(LinearLayout.VERTICAL);
        gaugeWrap.setGravity(Gravity.CENTER_HORIZONTAL);
        gauge = new RamGaugeView(this);
        gaugeWrap.addView(gauge);
        gaugeSub = text("", 14, MUTED, false);
        gaugeSub.setGravity(Gravity.CENTER);
        gaugeWrap.addView(gaugeSub);
        deviceCard.addView(gaugeWrap);

        LinearLayout tileRow1 = new LinearLayout(this);
        tileRow1.setOrientation(LinearLayout.HORIZONTAL);
        tileRow1.setPadding(0, dp(10), 0, 0);
        TextView[] v = new TextView[1];
        TextView[] s = new TextView[1];
        statTile(tileRow1, "TOTAL RAM", v, s); tileRam = v[0]; tileRamSub = s[0];
        statTile(tileRow1, "STORAGE FREE", v, s); tileStorage = v[0]; tileStorageSub = s[0];
        deviceCard.addView(tileRow1);

        LinearLayout tileRow2 = new LinearLayout(this);
        tileRow2.setOrientation(LinearLayout.HORIZONTAL);
        statTile(tileRow2, "BATTERY", v, s); tileBattery = v[0]; tileBatterySub = s[0];
        statTile(tileRow2, "TEMPERATURE", v, s); tileTemp = v[0]; tileTempSub = s[0];
        deviceCard.addView(tileRow2);

        // ---- Low / Mid / High end device mode ----
        buildDeviceModeCard(toolsRoot);
        buildLagFixCard(toolsRoot);

        // ---- Optimizer ----
        LinearLayout optCard = card(root);
        sectionTitle(optCard, "Boost",
                "Closes background apps, clears this app's cache, and stops "
                + "interruptions. Protected apps are never touched.");

        // ---- ONE-CLICK BOOST: the main, biggest button ----
        optimizeBtn = new Button(this);
        optimizeBtn.setText("Boost now");
        optimizeBtn.setTextColor(darkOnAccent);
        optimizeBtn.setTextSize(19);
        optimizeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        optimizeBtn.setLetterSpacing(0.02f);
        optimizeBtn.setAllCaps(false);
        optimizeBtn.setBackground(primaryBg(
                new int[]{accent, accent2},
                new int[]{darken(accent, 0.72f), darken(accent2, 0.72f)}, 18));
        optimizeBtn.setElevation(dp(6));
        optimizeBtn.setStateListAnimator(null);
        pressFx(optimizeBtn);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(74));
        olp.setMargins(0, dp(14), 0, dp(6));
        optCard.addView(optimizeBtn, olp);
        optimizeBtn.setOnClickListener(view -> runOptimize());
        // ---- GAME PRIORITY + OPEN FREE FIRE: separate button ----
        primaryBtn = new Button(this);
        primaryBtn.setText("Boost & Play Free Fire");
        primaryBtn.setTextColor(darkOnAccent);
        primaryBtn.setTextSize(17);
        primaryBtn.setTypeface(Typeface.DEFAULT_BOLD);
        primaryBtn.setLetterSpacing(0.02f);
        primaryBtn.setAllCaps(false);
        primaryBtn.setBackground(primaryBg(
                new int[]{ORANGE, Color.rgb(255, 170, 0)},
                new int[]{Color.rgb(215, 100, 0), Color.rgb(230, 140, 0)}, 18));
        primaryBtn.setElevation(dp(5));
        primaryBtn.setStateListAnimator(null);
        pressFx(primaryBtn);
        LinearLayout.LayoutParams prlp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(60));
        prlp2.setMargins(0, dp(8), 0, dp(6));
        optCard.addView(primaryBtn, prlp2);
        primaryBtn.setOnClickListener(view -> runGamePriorityLaunch());

        // ---- Game Priority toggle (persisted) ----
        LinearLayout gpRow = new LinearLayout(this);
        gpRow.setOrientation(LinearLayout.HORIZONTAL);
        gpRow.setGravity(Gravity.CENTER_VERTICAL);
        gpRow.setPadding(0, dp(10), 0, 0);
        gamePriorityStatus = text("", 14, TEXT, true);
        gpRow.addView(gamePriorityStatus, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        gamePrioritySwitch = new Switch(this);
        gamePrioritySwitch.setText("");
        gamePrioritySwitch.setThumbTintList(
                android.content.res.ColorStateList.valueOf(accent));
        gamePrioritySwitch.setTrackTintList(
                android.content.res.ColorStateList.valueOf(Color.rgb(38, 52, 66)));
        pressFx(gamePrioritySwitch);
        gpRow.addView(gamePrioritySwitch);
        optCard.addView(gpRow);
        boolean gpOn = prefs.getBoolean("game_priority", true);
        gamePrioritySwitch.setChecked(gpOn);
        updateGamePriorityStatus(gpOn);
        gamePrioritySwitch.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean("game_priority", checked).apply();
            updateGamePriorityStatus(checked);
        });
        TextView gpNote = text("Boosts first, then opens Free Fire last. "
                + "No overlay, no root, no fake FPS claims.", 12, MUTED, false);
        gpNote.setPadding(dp(2), dp(7), dp(2), 0);
        optCard.addView(gpNote);
        ffBatteryBtn = ghostButton("🔋  Free Fire battery setting — check in settings", AMBER);
        LinearLayout.LayoutParams fblp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fblp2.setMargins(0, dp(10), 0, 0);
        ffBatteryBtn.setVisibility(View.GONE);
        optCard.addView(ffBatteryBtn, fblp2);
        ffBatteryBtn.setOnClickListener(view -> openFfBatterySettings());

        restoreBtn = ghostButton("↩  Restore my DND + screen timeout", accent);
        LinearLayout.LayoutParams rblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rblp.setMargins(0, dp(8), 0, 0);
        restoreBtn.setVisibility(View.GONE);
        optCard.addView(restoreBtn, rblp);
        restoreBtn.setOnClickListener(view -> {
            String result = restoreGamingSettings();
            appendLog(result);
            Toast.makeText(this, result, Toast.LENGTH_LONG).show();
            updateRestoreButton();
            updateGamingGrants();
        });

        stepText = text("", 13, accent, true);
        stepText.setGravity(Gravity.CENTER);
        stepText.setVisibility(View.GONE);
        optCard.addView(stepText);

        boostProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        boostProgress.setIndeterminate(true);
        boostProgress.setIndeterminateTintList(
                android.content.res.ColorStateList.valueOf(accent));
        boostProgress.setVisibility(View.GONE);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
        plp.setMargins(dp(4), dp(8), dp(4), dp(4));
        optCard.addView(boostProgress, plp);

        // Result card (shown after a boost)
        resultCard = new LinearLayout(this);
        resultCard.setOrientation(LinearLayout.VERTICAL);
        resultCard.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable resultBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{darken(accent, 0.20f), Color.rgb(9, 30, 40)});
        resultBg.setCornerRadius(dp(16));
        resultBg.setStroke(dp(1), darken(accent, 0.55f));
        resultCard.setBackground(resultBg);
        resultCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resLp.setMargins(0, dp(10), 0, dp(2));
        resultCard.setVisibility(View.GONE);
        TextView resultLabel = text("BOOST RESULT", 11, accent, true);
        resultLabel.setLetterSpacing(0.1f);
        resultLabel.setGravity(Gravity.CENTER);
        resultCard.addView(resultLabel);
        resultBig = text("", 24, TEXT, true);
        resultBig.setGravity(Gravity.CENTER);
        resultBig.setPadding(0, dp(4), 0, 0);
        resultCard.addView(resultBig);
        resultSub = text("", 13, MUTED, false);
        resultSub.setGravity(Gravity.CENTER);
        resultCard.addView(resultSub);
        optCard.addView(resultCard, resLp);

        openFfBtn = new Button(this);
        openFfBtn.setText("Open Free Fire only");
        openFfBtn.setTextColor(Color.WHITE);
        openFfBtn.setTextSize(18);
        openFfBtn.setTypeface(Typeface.DEFAULT_BOLD);
        openFfBtn.setAllCaps(false);
        openFfBtn.setBackground(primaryBg(
                new int[]{ORANGE, Color.rgb(255, 170, 0)},
                new int[]{Color.rgb(215, 100, 0), Color.rgb(230, 140, 0)}, 18));
        openFfBtn.setElevation(dp(5));
        openFfBtn.setStateListAnimator(null);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(58));
        flp.setMargins(0, dp(12), 0, 0);
        optCard.addView(openFfBtn, flp);
        pressFx(openFfBtn);
        openFfBtn.setOnClickListener(view -> openFreeFire());

        logText = text("Ready when you are.", 13, MUTED, false);
        logText.setBackground(rounded(CARD2, 14, BORDER, 1));
        logText.setPadding(dp(13), dp(11), dp(13), dp(11));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.setMargins(0, dp(12), 0, 0);
        optCard.addView(logText, llp);

        LinearLayout permCard = detachedCard();
        sectionTitle(permCard, "Permissions + Virtual RAM",
                "Allow once, and Boost / Gaming Mode will use it automatically.");
        Button dndBtn = ghostButton("Give DND permission (one time)", TEXT);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.setMargins(0, dp(12), 0, 0);
        permCard.addView(dndBtn, dlp);
        dndBtn.setOnClickListener(view ->
                openSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, null));

        Button writeBtn = ghostButton("Give screen timeout permission (one time)", TEXT);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.setMargins(0, dp(8), 0, 0);
        permCard.addView(writeBtn, wlp);
        writeBtn.setOnClickListener(view -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            try { startActivity(i); } catch (Exception e) {
                Toast.makeText(this, "Could not open those settings.", Toast.LENGTH_SHORT).show();
            }
        });

        Button virtualRamBtn = ghostButton("Virtual RAM / RAM Expansion settings", accent);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.setMargins(0, dp(8), 0, 0);
        permCard.addView(virtualRamBtn, vlp);
        virtualRamBtn.setOnClickListener(view -> openVirtualRamSettings());
        TextView vrNote = text("Virtual RAM can only be turned on if your phone system supports it. This button tries to open that settings page.", 12, MUTED, false);
        vrNote.setPadding(dp(2), dp(7), dp(2), 0);
        permCard.addView(vrNote);


        buildGamingCard(homeRoot);

        LinearLayout liveCard = card(toolsRoot);
        sectionTitle(liveCard, "FPS test",
                "Measure this phone's display frame rate inside the app. "
                + "Nothing runs over the game, so there is no overlay lag.");

        fpsBtn = ghostButton("🎞  Run FPS test (5 seconds)", accent);
        LinearLayout.LayoutParams fblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fblp.setMargins(0, dp(12), 0, 0);
        liveCard.addView(fpsBtn, fblp);
        fpsBtn.setOnClickListener(view -> runFpsTest());
        fpsAnim = new FpsTestView(this);
        fpsAnim.setBackground(rounded(BG, 14, BORDER, 1));
        LinearLayout.LayoutParams falp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        falp.setMargins(0, dp(8), 0, 0);
        liveCard.addView(fpsAnim, falp);
        fpsResult = text("Press the button to measure this phone's display frame rate for 5 seconds. "
                + "This test runs inside this app — it does not read Free Fire's FPS. "
                + "In-game FPS depends on the game and the phone.",
                13, MUTED, false);
        fpsResult.setBackground(rounded(CARD2, 14, BORDER, 1));
        fpsResult.setPadding(dp(13), dp(11), dp(13), dp(11));
        LinearLayout.LayoutParams frlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        frlp.setMargins(0, dp(8), 0, 0);
        liveCard.addView(fpsResult, frlp);

        // ---- Sensitivity helper (Tools) ----
        buildSensitivityCard(toolsRoot);

        // ---- Free Fire settings by RAM (Tools, added after Samsung) ----
        LinearLayout ramCard = detachedCard();
        sectionTitle(ramCard, "Free Fire settings", "Select your phone RAM:");
        LinearLayout ramRow = new LinearLayout(this);
        ramRow.setOrientation(LinearLayout.HORIZONTAL);
        ramRow.setPadding(0, dp(10), 0, dp(12));
        for (int i = 0; i < RAM_LABELS.length; i++) {
            final int idx = i;
            Button b = chip(RAM_LABELS[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            ramRow.addView(b, lp);
            ramButtons.add(b);
            b.setOnClickListener(view -> {
                selectedRam = idx;
                prefs.edit().putInt("ram", idx).apply();
                updateRamUi();
            });
        }
        ramCard.addView(ramRow);
        settingsBox = new LinearLayout(this);
        settingsBox.setOrientation(LinearLayout.VERTICAL);
        settingsBox.setBackground(rounded(CARD2, 14, BORDER, 1));
        settingsBox.setPadding(dp(14), dp(8), dp(14), dp(8));
        ramCard.addView(settingsBox);

        // ---- Problem tips ----
        LinearLayout probCard = detachedCard();
        sectionTitle(probCard, "What is your main problem?", null);
        LinearLayout probRow = new LinearLayout(this);
        probRow.setOrientation(LinearLayout.HORIZONTAL);
        probRow.setPadding(0, dp(10), 0, dp(12));
        for (int i = 0; i < PROBLEM_LABELS.length; i++) {
            final int idx = i;
            Button b = chip(PROBLEM_LABELS[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            probRow.addView(b, lp);
            problemButtons.add(b);
            b.setOnClickListener(view -> {
                selectedProblem = idx;
                prefs.edit().putInt("problem", idx).apply();
                updateProblemUi();
            });
        }
        probCard.addView(probRow);
        tipText = text("", 14, TEXT, false);
        tipText.setBackground(rounded(CARD2, 14, BORDER, 1));
        tipText.setPadding(dp(14), dp(12), dp(14), dp(12));
        probCard.addView(tipText);

        addCardTo(toolsRoot, permCard);
        buildProtectedAppsCard(toolsRoot);

        // Games page is built lazily on first open (lighter startup).

        // ---- Samsung / GOS section ----
        buildSamsungSection(toolsRoot);
        addCardTo(toolsRoot, ramCard);
        addCardTo(toolsRoot, probCard);
        buildThemeCard(toolsRoot);

        buildTrustCard(toolsRoot);

        // ---- About / Open Source Licenses (Settings) ----
        LinearLayout aboutCard = card(toolsRoot);
        sectionTitle(aboutCard, "About", "Heaven Society  •  Free Fire Booster 2.0");
        Button licensesBtn = ghostButton("📜  Open Source Licenses", TEXT);
        licensesBtn.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        LinearLayout.LayoutParams licLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        licLp.setMargins(0, dp(10), 0, dp(4));
        aboutCard.addView(licensesBtn, licLp);
        licensesBtn.setOnClickListener(view -> showLicenses());

        TextView footer = text("HEAVEN SOCIETY  •  Free Fire Booster 2.0", 12, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(10), 0, 0);
        homeRoot.addView(footer);


        // ---- Outer layout: tab content + bottom navigation ----
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(BG);
        LinearLayout.LayoutParams contentLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        outer.addView(homeScroll, contentLp);
        ScrollView[] pageScrolls = {hudScroll, monitorScroll, historyScroll,
                appsScroll, toolsScroll};
        for (ScrollView ps : pageScrolls) {
            outer.addView(ps, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        }
        LinearLayout[] licHolder = new LinearLayout[1];
        licensesScroll = tabScroll(licHolder);
        buildLicensesPage(licHolder[0]);
        licensesScroll.setVisibility(View.GONE);
        outer.addView(licensesScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setBackground(rounded(CARD2, 0, BORDER, 1));
        tabBar.setPadding(dp(10), dp(8), dp(10), dp(10));
        String[] tabLabels = {"Home", "Games", "Settings"};
        int[] tabPages = {0, 4, 5};
        for (int i = 0; i < tabLabels.length; i++) {
            final int idx = tabPages[i];
            Button tb = new Button(this);
            tb.setText(tabLabels[i]);
            tb.setTextSize(14);
            tb.setAllCaps(false);
            tb.setMinHeight(dp(52));
            tb.setMinimumWidth(0);
            tb.setPadding(dp(4), dp(8), dp(4), dp(8));
            tb.setStateListAnimator(null);
            pressFx(tb);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.setMargins(dp(4), 0, dp(4), 0);
            tabBar.addView(tb, tlp);
            tabButtons.add(tb);
            tb.setOnClickListener(view -> selectTab(idx));
        }
        outer.addView(tabBar);
        setContentView(outer);
        selectTab(selectedTab);
    }


    private void openSettings(String action, Uri data) {
        try {
            Intent i = data == null ? new Intent(action) : new Intent(action, data);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open those settings.", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------- Device info ----------

    private ActivityManager.MemoryInfo memInfo() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        if (am != null) am.getMemoryInfo(mi);
        return mi;
    }

    private int closestRamIndex() {
        double gb = memInfo().totalMem / 1073741824.0;
        if (gb <= 2.6) return 0;
        if (gb <= 3.6) return 1;
        if (gb <= 5.2) return 2;
        if (gb <= 7.2) return 3;
        return 4;
    }

    private String fmtBytes(long bytes) {
        double gb = bytes / 1073741824.0;
        if (gb >= 1) return String.format(Locale.US, "%.1f GB", gb);
        return String.format(Locale.US, "%.0f MB", bytes / 1048576.0);
    }

    private void refreshDevice() {
        refreshDevice(false);
    }

    private void refreshDevice(boolean forceMonitor) {
        ActivityManager.MemoryInfo mi = memInfo();
        StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
        long freeStorage = stat.getAvailableBytes();
        long totalStorage = stat.getTotalBytes();

        float freePct = mi.totalMem > 0 ? (float) mi.availMem / mi.totalMem : 0f;
        gauge.setPercent(freePct, effectiveMode != DeviceMode.LOW);
        gaugeSub.setText(fmtBytes(mi.availMem) + " free  /  " + fmtBytes(mi.totalMem) + " total");
        refreshBatteryCard();

        if (hudPreview != null) {
            Intent hb = registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int hLevel = 0; double hTemp = 0;
            if (hb != null) {
                int hl = hb.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
                int hs = hb.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                hLevel = hs > 0 ? Math.round(hl * 100f / hs) : hl;
                hTemp = hb.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0;
            }
            float hHz = 60f;
            try {
                WindowManager hwm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
                if (hwm != null && hwm.getDefaultDisplay() != null)
                    hHz = hwm.getDefaultDisplay().getRefreshRate();
            } catch (Exception ignored) {}
            hudPreview.setText(String.format(Locale.US,
                    "RAM      %d%% free\nTEMP     %.0f°C\nBATTERY  %d%%\nDISPLAY  %.0f Hz",
                    Math.round(freePct * 100), hTemp, hLevel, hHz));
            hudPreview.setTextColor(hTemp >= 42 ? RED : hTemp >= 38 ? AMBER : accent);
        }
        updateMonitorValues(mi, freeStorage, totalStorage, forceMonitor);
        modelText.setText(Build.MANUFACTURER + " " + Build.MODEL
                + "  ·  Android " + Build.VERSION.RELEASE);
        tileRam.setText(fmtBytes(mi.totalMem));
        tileRamSub.setText(fmtBytes(mi.availMem) + " free now");
        tileStorage.setText(fmtBytes(freeStorage));
        tileStorageSub.setText(fmtBytes(totalStorage) + " total");

        try {
            WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            Display display = wm != null ? wm.getDefaultDisplay() : null;
            if (display != null && display.getRefreshRate() > 0) {
                refreshRateHz = display.getRefreshRate();
            }
        } catch (Exception ignored) {}

        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery != null) {
            int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int tempTenths = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
            int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            int pct = scale > 0 ? Math.round(level * 100f / scale) : level;
            boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
            tileBattery.setText(pct + "%");
            tileBattery.setTextColor(pct <= 20 ? RED : pct <= 40 ? AMBER : TEXT);
            tileBatterySub.setText(charging ? "Charging" : "Not charging");
            double temp = tempTenths / 10.0;
            tileTemp.setText(String.format(Locale.US, "%.1f°C", temp));
            tileTemp.setTextColor(temp >= 42 ? RED : temp >= 38 ? AMBER : TEXT);
            tileTempSub.setText(temp >= 42 ? "Very hot! Give it a rest"
                    : temp >= 38 ? "A little hot" : "Normal");
        } else {
            tileBattery.setText("—");
            tileBatterySub.setText("Unknown");
            tileTemp.setText("—");
            tileTempSub.setText("Unknown");
        }
        updateReadyCheck();
    }

    // ---------- Optimizer ----------

    private void appendLog(final String line) {
        runOnUiThread(() -> {
            if (logText == null || stepText == null) return;
            String cur = logText.getText().toString();
            logText.setText(cur.isEmpty() ? line : cur + "\n" + line);
            String step = line.length() > 64 ? line.substring(0, 64) + "…" : line;
            stepText.setText(step);
        });
    }



    // ---------- Ready Check (compact, honest status) ----------

    private void buildReadyCheckCard(LinearLayout parent) {
        LinearLayout c = card(parent);
        sectionTitle(c, "Ready check", null);
        readyText = text("Checking your phone…", 13, MUTED, false);
        readyText.setPadding(dp(14), dp(6), dp(14), dp(4));
        c.addView(readyText);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(14), dp(8), dp(14), dp(2));
        Button storage = ghostButton("Free Fire storage", TEXT);
        storage.setOnClickListener(view -> openFreeFireStorageSettings());
        row.addView(storage, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button display = ghostButton("Display settings", TEXT);
        display.setOnClickListener(view -> openDisplaySettings());
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dlp.setMargins(dp(8), 0, 0, 0);
        row.addView(display, dlp);
        c.addView(row);
    }

    private String networkSummary() {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return "Unknown";
            Network n = cm.getActiveNetwork();
            if (n == null) return "No connection";
            NetworkCapabilities cap = cm.getNetworkCapabilities(n);
            if (cap == null) return "Connected";
            String type = cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    ? "Wi-Fi"
                    : cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                            ? "Mobile data" : "Connected";
            int kbps = cap.getLinkDownstreamBandwidthKbps();
            if (kbps > 0) {
                type += String.format(Locale.US, " (~%.0f Mbps link)", kbps / 1000.0);
            }
            return type;
        } catch (Exception e) {
            return "Unknown";
        }
    }

    private void updateReadyCheck() {
        if (readyText == null) return;
        try {
            ActivityManager.MemoryInfo mi = memInfo();
            int freePct = mi.totalMem > 0
                    ? Math.round(100f * mi.availMem / mi.totalMem) : 0;
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            long freeStorage = stat.getAvailableBytes();
            int battPct = -1;
            double temp = 0;
            Intent battery = registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (level >= 0 && scale > 0) battPct = Math.round(level * 100f / scale);
                temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0;
            }
            String ff = installedFreeFirePackage();
            int warnings = performanceWarnings().size();
            StringBuilder sb = new StringBuilder();
            sb.append(ff != null ? "✓ Free Fire found" : "⚠ Free Fire not found");
            sb.append("  •  RAM ").append(freePct).append("% free");
            if (battPct >= 0) {
                sb.append("\nBattery ").append(battPct).append("%");
                sb.append(String.format(Locale.US, "  •  %.0f°C", temp));
            }
            sb.append("  •  ").append(String.format(Locale.US, "%.0f Hz", refreshRateHz));
            sb.append("\n").append(networkSummary());
            sb.append("  •  Storage ").append(fmtBytes(freeStorage)).append(" free");
            sb.append("\nProtected apps: ").append(protectedPackages().size());
            sb.append(warnings == 0
                    ? "  •  ✓ No warnings"
                    : "  •  ⚠ " + warnings + " warning(s) — see Boost log");
            String history = prefs.getString("boost_history", "");
            if (!history.isEmpty()) {
                sb.append("\nLast boost: ").append(history.split("\n")[0]);
            }
            readyText.setText(sb.toString());
            readyText.setTextColor(warnings == 0 && ff != null ? TEXT : AMBER);
        } catch (Exception ignored) {
            readyText.setText("Status unavailable right now. Tap Boost when ready.");
        }
    }

    private void openFreeFireStorageSettings() {
        String pkg = installedFreeFirePackage();
        if (pkg == null) {
            Toast.makeText(this, "Free Fire was not found on this phone.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + pkg));
        Toast.makeText(this,
                "Open Storage here if you want to clear Free Fire cache. "
                        + "Do not clear data unless you know your login.",
                Toast.LENGTH_LONG).show();
    }

    private void openDisplaySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS));
            Toast.makeText(this,
                    "Set refresh rate to the highest your phone stays cool at.",
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            openSettings(Settings.ACTION_SETTINGS, null);
        }
    }

    // ---------- Trust card ----------

    private void buildTrustCard(LinearLayout parent) {
        LinearLayout c = card(parent);
        sectionTitle(c, "Trust & privacy", null);
        TextView t = text(
                "• No internet, no ads, no account, no tracking\n"
                + "• No root, no overlay, no game-file changes\n"
                + "• Protected apps are never closed by Boost\n"
                + "• DND + screen timeout can be restored anytime\n"
                + "• Uninstall always uses Android's own screen\n"
                + "• Everything stays on this phone",
                13, MUTED, false);
        t.setPadding(dp(14), dp(8), dp(14), dp(4));
        c.addView(t);
    }

    // ---------- Protected apps (boost allowlist) ----------

    private static final String PREF_PROTECTED_PACKAGES = "protected_packages";
    private static final String PREF_SAVED_DND_FILTER = "saved_dnd_filter";
    private static final String PREF_SAVED_SCREEN_TIMEOUT = "saved_screen_timeout";

    /** Packages the user chose to protect. Boost must never close these. */
    private Set<String> protectedPackages() {
        try {
            Set<String> saved = prefs.getStringSet(PREF_PROTECTED_PACKAGES, null);
            return saved == null ? new HashSet<>() : new HashSet<>(saved);
        } catch (Exception e) {
            return new HashSet<>();
        }
    }

    private boolean isProtectedPackage(String pkg) {
        return pkg != null && protectedPackages().contains(pkg);
    }

    private void setProtectedPackage(String pkg, boolean protect) {
        if (pkg == null) return;
        Set<String> updated = protectedPackages();
        if (protect) updated.add(pkg); else updated.remove(pkg);
        prefs.edit().putStringSet(PREF_PROTECTED_PACKAGES, updated).apply();
        updateProtectedStatus();
    }

    private void buildProtectedAppsCard(LinearLayout parent) {
        LinearLayout c = card(parent);
        sectionTitle(c, "🛡 Protected apps",
                "Boost never closes protected apps. Use this for recorder, "
                + "messaging, banking, or any app that must keep running.");
        protectedStatus = text("", 13, MUTED, false);
        protectedStatus.setPadding(dp(2), dp(10), dp(2), dp(4));
        c.addView(protectedStatus);
        TextView how = text("How: open Games → App manager, find the app, "
                + "and tap Protect. Tap Protected again to remove it.",
                12, MUTED, false);
        how.setPadding(dp(2), dp(4), dp(2), dp(4));
        c.addView(how);
        Button clear = ghostButton("Clear protected apps", TEXT);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMargins(0, dp(8), 0, 0);
        c.addView(clear, clp);
        clear.setOnClickListener(view -> {
            prefs.edit().remove(PREF_PROTECTED_PACKAGES).apply();
            updateProtectedStatus();
            if (appsLoaded) renderApps();
            Toast.makeText(this, "Protected apps cleared", Toast.LENGTH_SHORT).show();
        });
        updateProtectedStatus();
    }

    private void updateProtectedStatus() {
        if (protectedStatus == null) return;
        int count = protectedPackages().size();
        protectedStatus.setText(count == 0
                ? "No apps protected yet. Recorder and messaging apps can be closed by Boost until you protect them."
                : count + (count == 1 ? " app is" : " apps are")
                        + " protected from Boost.");
        protectedStatus.setTextColor(count == 0 ? AMBER : accent);
        updateReadyCheck();
    }

    // ---------- DND + screen timeout save / restore ----------

    /**
     * Remember the user's own DND filter and screen timeout the first time
     * this app is about to change them. Later boosts keep the original
     * values, so Restore always returns to the user's real settings.
     */
    private void saveGamingSettingsIfNeeded() {
        try {
            NotificationManager nm = (NotificationManager)
                    getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.isNotificationPolicyAccessGranted()
                    && !prefs.contains(PREF_SAVED_DND_FILTER)) {
                prefs.edit().putInt(PREF_SAVED_DND_FILTER,
                        nm.getCurrentInterruptionFilter()).apply();
            }
        } catch (Exception ignored) {}
        try {
            if (Settings.System.canWrite(this)
                    && !prefs.contains(PREF_SAVED_SCREEN_TIMEOUT)) {
                int current = Settings.System.getInt(getContentResolver(),
                        Settings.System.SCREEN_OFF_TIMEOUT, -1);
                if (current > 0) {
                    prefs.edit().putInt(PREF_SAVED_SCREEN_TIMEOUT, current).apply();
                }
            }
        } catch (Exception ignored) {}
        runOnUiThread(this::updateRestoreButton);
    }

    private boolean hasSavedGamingSettings() {
        return prefs.contains(PREF_SAVED_DND_FILTER)
                || prefs.contains(PREF_SAVED_SCREEN_TIMEOUT);
    }

    private void updateRestoreButton() {
        if (restoreBtn != null) {
            restoreBtn.setVisibility(hasSavedGamingSettings()
                    ? View.VISIBLE : View.GONE);
        }
    }

    /** Restore saved DND/timeout. Keeps a saved value if permission is missing. */
    private String restoreGamingSettings() {
        boolean restoredDnd = false;
        boolean restoredTimeout = false;
        boolean blocked = false;
        try {
            if (prefs.contains(PREF_SAVED_DND_FILTER)) {
                NotificationManager nm = (NotificationManager)
                        getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                    nm.setInterruptionFilter(
                            prefs.getInt(PREF_SAVED_DND_FILTER,
                                    NotificationManager.INTERRUPTION_FILTER_ALL));
                    prefs.edit().remove(PREF_SAVED_DND_FILTER).apply();
                    restoredDnd = true;
                } else {
                    blocked = true;
                }
            }
        } catch (Exception e) {
            blocked = true;
        }
        try {
            if (prefs.contains(PREF_SAVED_SCREEN_TIMEOUT)) {
                int saved = prefs.getInt(PREF_SAVED_SCREEN_TIMEOUT, -1);
                if (saved > 0 && Settings.System.canWrite(this)) {
                    Settings.System.putInt(getContentResolver(),
                            Settings.System.SCREEN_OFF_TIMEOUT, saved);
                    prefs.edit().remove(PREF_SAVED_SCREEN_TIMEOUT).apply();
                    restoredTimeout = true;
                } else if (saved > 0) {
                    blocked = true;
                } else {
                    prefs.edit().remove(PREF_SAVED_SCREEN_TIMEOUT).apply();
                }
            }
        } catch (Exception e) {
            blocked = true;
        }
        updateRestoreButton();
        if (blocked) {
            return "Could not restore everything yet — please give the DND / "
                    + "screen timeout permission again, then tap Restore.";
        }
        if (restoredDnd && restoredTimeout) {
            return "✓ Your DND and screen timeout are restored.";
        }
        if (restoredDnd) return "✓ Your DND setting is restored.";
        if (restoredTimeout) return "✓ Your screen timeout is restored.";
        return "Nothing to restore — your settings were not changed.";
    }

    private Set<String> excludedPackages() {
        Set<String> ex = new HashSet<>();
        ex.add(getPackageName());
        for (String p : FF_PACKAGES) ex.add(p);
        ex.add("com.android.settings");
        ex.add("com.android.systemui");
        ex.add("com.android.phone");
        ex.add("com.google.android.dialer");
        ex.add("com.android.dialer");
        ex.addAll(protectedPackages());
        try {
            String sms = Settings.Secure.getString(getContentResolver(),
                    "sms_default_application");
            if (sms != null && !sms.isEmpty()) ex.add(sms);
        } catch (Exception ignored) {}
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = getPackageManager().resolveActivity(
                    home, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null) ex.add(ri.activityInfo.packageName);
        } catch (Exception ignored) {}
        try {
            Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"));
            ResolveInfo ri = getPackageManager().resolveActivity(
                    web, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null) ex.add(ri.activityInfo.packageName);
        } catch (Exception ignored) {}
        try {
            String ime = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
            if (ime != null && ime.contains("/")) ex.add(ime.substring(0, ime.indexOf('/')));
        } catch (Exception ignored) {}
        try {
            Intent dial = new Intent(Intent.ACTION_DIAL);
            ResolveInfo ri = getPackageManager().resolveActivity(dial, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null) ex.add(ri.activityInfo.packageName);
        } catch (Exception ignored) {}
        return ex;
    }

    private long deleteRecursive(File f) {
        long freed = 0;
        if (f == null || !f.exists()) return 0;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) freed += deleteRecursive(k);
        }
        long len = f.isFile() ? f.length() : 0;
        if (f.delete()) freed += len;
        return freed;
    }

    private void updateGamePriorityStatus(boolean on) {
        if (gamePriorityStatus == null) return;
        gamePriorityStatus.setText(on
                ? "🎯 Game Priority launch: ON"
                : "🎯 Game Priority launch: OFF (normal boost + open)");
        gamePriorityStatus.setTextColor(on ? accent : MUTED);
    }


    /**
     * v13 had an Auto Boost Schedule; it was removed in favour of the
     * one-click boost. Cancel any alarm left over from that version and
     * clear its saved settings, once, on upgrade.
     */
    private void cleanupOldAutoBoostSchedule() {
        try {
            Intent intent = new Intent();
            intent.setComponent(new ComponentName(this,
                    "com.ev.ffoptimizer.AutoBoostReceiver"));
            intent.setAction("com.ev.ffoptimizer.AUTO_BOOST");
            int flags = PendingIntent.FLAG_NO_CREATE;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getBroadcast(this, 4102, intent, flags);
            if (pi != null) {
                AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                if (am != null) am.cancel(pi);
                pi.cancel();
            }
        } catch (Exception ignored) {}
        prefs.edit()
                .remove("auto_boost_enabled")
                .remove("auto_boost_mode")
                .remove("auto_boost_hour")
                .remove("auto_boost_minute")
                .remove("auto_boost_interval_hours")
                .remove("auto_boost_next_trigger")
                .apply();
    }

    private boolean gamePriorityEnabled() {
        return prefs.getBoolean("game_priority", true);
    }

    /** Primary button + Games-page Free Fire row entry point. */
    private void runGamePriorityLaunch() {
        runOptimize(true, null, gamePriorityEnabled());
    }

    private boolean freeFireBatteryRestricted(String pkg) {
        if (pkg == null) return false;
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            return pm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    && !pm.isIgnoringBatteryOptimizations(pkg);
        } catch (Exception e) {
            return false;
        }
    }

    private void updateFfBatteryButton() {
        if (ffBatteryBtn == null) return;
        boolean restricted = freeFireBatteryRestricted(installedFreeFirePackage());
        ffBatteryBtn.setVisibility(restricted ? View.VISIBLE : View.GONE);
    }

    private void openFfBatterySettings() {
        // Settings list route only: no extra permission, user confirms there.
        // Set Free Fire to Unrestricted so Android does not throttle it.
        try {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            Toast.makeText(this,
                    "Find Free Fire in this list and set it to Unrestricted / Don't optimize.",
                    Toast.LENGTH_LONG).show();
            return;
        } catch (Exception ignored) {}
        String pkg = installedFreeFirePackage();
        if (pkg != null) {
            openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + pkg));
            Toast.makeText(this,
                    "Open Battery here and set Free Fire to Unrestricted.",
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Battery Saver / thermal warnings that can cap game performance. */
    private List<String> performanceWarnings() {
        List<String> warnings = new ArrayList<>();
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null && pm.isPowerSaveMode()) {
                warnings.add("⚠ Battery Saver is ON — it can cap CPU and FPS. "
                        + "Turn it OFF before playing for full performance.");
            }
            if (pm != null && Build.VERSION.SDK_INT >= 29) {
                int thermal = pm.getCurrentThermalStatus();
                if (thermal >= PowerManager.THERMAL_STATUS_SEVERE) {
                    warnings.add("⚠ Phone is thermally throttling (severe heat). "
                            + "Let it cool, remove the cover, and avoid charging while playing.");
                } else if (thermal >= PowerManager.THERMAL_STATUS_MODERATE) {
                    warnings.add("⚠ Phone is warm (moderate thermal status) — "
                            + "FPS may drop until it cools down.");
                }
            }
        } catch (Exception ignored) {}
        try {
            Intent battery = registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                double temp = battery.getIntExtra(
                        BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0;
                if (temp >= 42) {
                    warnings.add(String.format(Locale.US,
                            "⚠ Battery temperature is %.0f°C — very hot. "
                            + "Heat kills FPS; give the phone a short rest.", temp));
                }
            }
        } catch (Exception ignored) {}
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            long free = stat.getAvailableBytes();
            long minFree = effectiveMode == DeviceMode.LOW
                    ? 2L * 1073741824L : 1L * 1073741824L;
            if (free < minFree) {
                warnings.add("⚠ Storage is low (" + fmtBytes(free)
                        + " free). Phones lag and stutter when storage "
                        + "is nearly full — keep at least "
                        + (effectiveMode == DeviceMode.LOW ? "2 GB" : "1 GB")
                        + " free.");
            }
        } catch (Exception ignored) {}
        try {
            String net = networkType();
            if ("No connection".equals(net)) {
                warnings.add("⚠ No network connection — Free Fire will "
                        + "lag/disconnect. Check Wi-Fi or mobile data.");
            } else if ("Mobile data".equals(net)) {
                warnings.add("ℹ On mobile data: ping lag is network, not "
                        + "graphics. Stable 5 GHz Wi-Fi usually feels "
                        + "smoother; pause downloads while playing.");
            }
        } catch (Exception ignored) {}
        try {
            long uptimeDays = SystemClock.elapsedRealtime()
                    / (24L * 60L * 60L * 1000L);
            if (uptimeDays >= 3) {
                warnings.add("ℹ Phone has not restarted in " + uptimeDays
                        + " days. A restart before a long session often "
                        + "clears little lag on every phone class.");
            }
        } catch (Exception ignored) {}
        return warnings;
    }

    /** One pass: ask Android to close background processes of other
     *  launchable user apps. Returns how many packages were asked. */
    private int killBackgroundAppsPass() {
        int sent = 0;
        ActivityManager am = (ActivityManager)
                getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return 0;
        PackageManager pm = getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(launcher, 0);
        Set<String> excluded = excludedPackages();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : apps) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg == null || !seen.add(pkg)) continue;
            if (excluded.contains(pkg)) continue;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
            } catch (Exception ignored) {
                continue; // Unknown package state: do not close it.
            }
            am.killBackgroundProcesses(pkg);
            sent++;
        }
        return sent;
    }

    /** Free this app's own resources so it does not compete with the game. */
    private void trimOwnResources() {
        ICON_CACHE.evictAll();
        synchronized (ICON_WAITERS) { ICON_WAITERS.clear(); }
        // Drop queued (not yet started) icon work so nothing of ours
        // runs while the game launches.
        try { ICON_EXECUTOR.getQueue().clear(); } catch (Exception ignored) {}
        runOnUiThread(() -> {
            if (fpsRunning) stopFpsTest(true);
            View[] animated = {gauge, primaryBtn, optimizeBtn, openFfBtn,
                    resultCard, homeScroll, hudScroll, monitorScroll,
                    historyScroll, appsScroll, toolsScroll};
            for (View v : animated) if (v != null) v.animate().cancel();
        });
    }

    /** One /proc/stat CPU sample: {busyJiffies, totalJiffies}, or null. */
    private long[] cpuSample() {
        try {
            java.io.BufferedReader br = new java.io.BufferedReader(
                    new java.io.FileReader("/proc/stat"));
            String line = br.readLine();
            br.close();
            if (line == null || !line.startsWith("cpu ")) return null;
            String[] f = line.trim().split("\\s+");
            long total = 0, idle = 0;
            for (int i = 1; i < f.length && i <= 8; i++) {
                long v = Long.parseLong(f[i]);
                total += v;
                if (i == 4 || i == 5) idle += v; // idle + iowait
            }
            return new long[]{total - idle, total};
        } catch (Exception e) {
            return null; // many phones block /proc/stat for apps
        }
    }

    /** Busy CPU % between two samples, or -1 if unavailable. */
    private int cpuBusyPercent(long[] a, long[] b) {
        if (a == null || b == null) return -1;
        long dTotal = b[1] - a[1], dBusy = b[0] - a[0];
        if (dTotal <= 0) return -1;
        return (int) Math.round(100.0 * Math.max(0, dBusy) / dTotal);
    }

    private void runOptimize() {
        runOptimize(false, null, false);
    }

    private void runOptimize(final boolean launchAfter, final Runnable onDone) {
        runOptimize(launchAfter, onDone, false);
    }

    private void runOptimize(final boolean launchAfter, final Runnable onDone,
                             final boolean priority) {
        if (boosting) return;
        boosting = true;
        primaryBtn.setEnabled(false);
        primaryBtn.setText(priority ? "Preparing game…" : "Boosting…");
        optimizeBtn.setEnabled(false);
        optimizeBtn.setText("Boosting…");
        openFfBtn.setEnabled(false);
        if (gamingSwitch != null) gamingSwitch.setEnabled(false);
        if (gamePrioritySwitch != null) gamePrioritySwitch.setEnabled(false);
        resultCard.setVisibility(View.GONE);
        stepText.setVisibility(View.VISIBLE);
        stepText.setText("Starting…");
        boostProgress.setVisibility(View.VISIBLE);
        if (!preserveLog) logText.setText("");
        preserveLog = false;

        Thread worker = new Thread(() -> {
            // This worker runs at background priority: it must never
            // compete with the game for CPU.
            try {
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
            } catch (Exception ignored) {}

            final String ffPkg = installedFreeFirePackage();
            long totalMem = memInfo().totalMem;
            long availBefore = memInfo().availMem;
            appendLog((priority ? "🎯 Game Priority started. " : "RAM + CPU Boost started. ")
                    + "Total RAM: " + fmtBytes(totalMem)
                    + " · Free RAM before: " + fmtBytes(availBefore));

            final long[] cpuBefore = cpuSample();
            appendLog("CPU: " + Runtime.getRuntime().availableProcessors()
                    + " cores. CPU boost = closing background apps and stopping "
                    + "this app's own work, so the game gets the CPU. (No overclock "
                    + "— Android does not allow that without root.)");
            for (String w : performanceWarnings()) appendLog(w);
            appendLog("📱 Device mode: " + DeviceMode.name(effectiveMode)
                    + (selectedMode == DeviceMode.AUTO
                            ? " (auto-detected)" : " (your choice)") + ". "
                    + modeBoostNote());
            if (priority) {
                if (launchAfter && ffPkg == null) {
                    appendLog("⚠ Free Fire was not found on this phone. "
                            + "I will still boost, but there is nothing to launch. "
                            + "Please check if Free Fire is installed.");
                } else if (ffPkg != null && freeFireBatteryRestricted(ffPkg)) {
                    appendLog("ℹ Free Fire uses Android's normal battery optimization "
                            + "(it is not set to Unrestricted). That is normal for most apps; "
                            + "only change it in the battery button below if Android is "
                            + "actually throttling the game, because Unrestricted can use "
                            + "more battery.");
                } else if (ffPkg != null) {
                    appendLog("✓ Free Fire battery is unrestricted.");
                }
            }

            // 1. Close background processes of other launchable user apps.
            //    v16: EVERY mode and every boost does a second pass after
            //    a settle (longer on Low), to catch apps that restarted
            //    during the first pass — little lag often comes from those.
            trimOwnResources();
            int sent = 0;
            try {
                sent = killBackgroundAppsPass();
                appendLog(sent + " background apps were asked to close. "
                        + "(Free Fire, Settings, keyboard, phone app and "
                        + protectedPackages().size() + " protected app(s) were not touched.)");
                try { Thread.sleep(effectiveMode == DeviceMode.LOW ? 900
                        : effectiveMode == DeviceMode.MID ? 600 : 450); }
                catch (InterruptedException ignored) {}
                int second = killBackgroundAppsPass();
                appendLog("Second pass: " + second
                        + " background apps asked to close again, so nothing "
                        + "restarted is left competing with the game.");
                appendLog("Note: if messaging apps like WhatsApp / Instagram close, "
                        + "notifications may come late until you open them again.");
            } catch (Exception e) {
                appendLog("Could not close background apps: " + e.getMessage());
            }

            // 2. Free this app's own resources + clear own cache
            trimOwnResources();
            appendLog("This app trimmed its icon cache and stopped its "
                    + "animations/workers run at low priority, so it uses as "
                    + "little RAM/CPU as possible.");
            long freed = deleteRecursive(getCacheDir());
            File ext = getExternalCacheDir();
            if (ext != null) freed += deleteRecursive(ext);
            appendLog("Cleared this app's cache (" + fmtBytes(freed) + ").");

            // 3. Do Not Disturb (save the user's own settings first)
            saveGamingSettingsIfNeeded();
            try {
                NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
                    appendLog("Do Not Disturb is ON — notifications will not disturb you while gaming. "
                            + "Use Restore on Home, or turn Gaming Mode OFF, to get your old setting back.");
                } else {
                    appendLog("DND permission is not given yet. Allow it once with the button in the Tools tab or Gaming Mode card, then this will turn ON automatically.");
                }
            } catch (Exception e) {
                appendLog("Could not set DND.");
            }

            // 4. Screen timeout (longer for a Game Priority session)
            try {
                if (Settings.System.canWrite(this)) {
                    int minutes = priority ? 30 : 10;
                    Settings.System.putInt(getContentResolver(),
                            Settings.System.SCREEN_OFF_TIMEOUT, minutes * 60 * 1000);
                    appendLog("Screen timeout set to " + minutes
                            + " minutes — the screen will not turn off during the game. "
                            + "Your old timeout is saved for Restore.");
                } else {
                    appendLog("Screen timeout permission is not given, so I skipped it. If you want it, allow it with the button in the Tools tab.");
                }
            } catch (Exception e) {
                appendLog("Could not set screen timeout.");
            }

            System.gc();
            try { Thread.sleep(900); } catch (InterruptedException ignored) {}
            System.gc();
            long availAfter = memInfo().availMem;
            long diff = availAfter - availBefore;
            final int cpuBusy = cpuBusyPercent(cpuBefore, cpuSample());
            appendLog(cpuBusy >= 0
                    ? "CPU busy during boost: ~" + cpuBusy + "% across "
                            + Runtime.getRuntime().availableProcessors()
                            + " cores (measured from /proc/stat). Background "
                            + "apps are closed, so that CPU is now free for the game."
                    : "CPU usage % is not readable on this phone (Android blocks "
                            + "it for apps), so I will not fake a number. "
                            + Runtime.getRuntime().availableProcessors()
                            + " cores are now free of background apps.");
            appendLog("Free RAM now: " + fmtBytes(availAfter) + " / " + fmtBytes(totalMem) + " total"
                    + (diff > 0 ? " (+" + fmtBytes(diff) + " freed)" : ""));
            if (priority) {
                appendLog("Honest note: Android does not let this app raise Free "
                        + "Fire's CPU priority without root. RAM/CPU are freed, "
                        + "interruptions are stopped, and Free Fire launches last "
                        + "so it gets maximum available resources.");
            }
            appendLog(launchAfter && ffPkg != null
                    ? "Done. Opening Free Fire now — play well!"
                    : "Done. Now open Free Fire and play well!");

            final int sentFinal = sent;
            recordBoostHistory(availBefore, availAfter, diff, sent, priority);
            runOnUiThread(() -> {
                boosting = false;
                primaryBtn.setEnabled(true);
                primaryBtn.setText("Boost & Play Free Fire");
                optimizeBtn.setEnabled(true);
                optimizeBtn.setText("Boost now");
                openFfBtn.setEnabled(true);
                if (gamingSwitch != null) gamingSwitch.setEnabled(true);
                if (gamePrioritySwitch != null) gamePrioritySwitch.setEnabled(true);
                stepText.setVisibility(View.GONE);
                boostProgress.setVisibility(View.GONE);
                resultBig.setText(fmtBytes(availBefore) + "  →  " + fmtBytes(availAfter));
                resultSub.setText((priority ? "Game Priority ready · " : "")
                        + (diff > 0
                        ? "+" + fmtBytes(diff) + " free RAM gained"
                        : "Free RAM was already good")
                        + "  ·  " + sentFinal + " background apps closed"
                        + (cpuBusy >= 0 ? "  ·  CPU ~" + cpuBusy + "% busy" : "  ·  CPU freed"));
                resultCard.setVisibility(View.VISIBLE);
                updateRestoreButton();
                refreshDevice();
                updateFfBatteryButton();
                if (onDone != null) onDone.run();
                if (launchAfter) {
                    if (ffPkg == null) {
                        Toast.makeText(this,
                                "Boost done, but Free Fire was not found on this phone.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        appendLog("Opening Free Fire…");
                        Toast.makeText(this,
                                (priority ? "🎯 Game Priority ready: " : "Boost ready: ")
                                        + (diff > 0 ? "+" + fmtBytes(diff) + " free RAM, " : "")
                                        + sentFinal + " apps closed. Opening Free Fire…",
                                Toast.LENGTH_LONG).show();
                        // Launch last, after every boost step above.
                        resultCard.postDelayed(this::openFreeFire, 800);
                    }
                }
            });
        });
        worker.setPriority(Thread.MIN_PRIORITY + 1);
        worker.setDaemon(true);
        worker.start();
    }


    // ---------- Virtual RAM settings ----------

    private void openVirtualRamSettings() {
        String[][] candidates = {
                // Xiaomi / Redmi / Poco (MIUI / HyperOS memory extension)
                {"com.miui.securitycenter", "com.miui.memory.ui.MemoryActivity"},
                {"com.android.settings", "com.android.settings.Settings$MemoryExtensionActivity"},
                {"com.miui.securitycenter", "com.miui.permcenter.memory.MemoryActivity"},
                // Oppo / Realme (ColorOS RAM expansion)
                {"com.coloros.settings", "com.coloros.settings.feature.ram.RamExpandSettingsActivity"},
                {"com.oplus.settings", "com.oplus.settings.feature.ram.RamExpandSettingsActivity"},
                {"com.android.settings", "com.android.settings.Settings$RamExpandSettingsActivity"},
                // Vivo (Funtouch / OriginOS)
                {"com.vivo.settings", "com.vivo.settings.ram.RamSettingsActivity"},
                {"com.android.settings", "com.vivo.settings.ram.RamSettingsActivity"},
                // Samsung One UI (RAM Plus in Device Care)
                {"com.samsung.android.sm", "com.samsung.android.sm.ui.ram.RamActivity"},
                {"com.samsung.android.lool", "com.samsung.android.sm.ui.ram.RamActivity"},
                {"com.android.settings", "com.samsung.android.settings.ram.RamSettingsActivity"}
        };
        for (String[] c : candidates) {
            try {
                Intent i = new Intent();
                i.setClassName(c[0], c[1]);
                if (getPackageManager().resolveActivity(i, 0) != null) {
                    startActivity(i);
                    return;
                }
            } catch (Exception ignored) {}
        }
        Toast.makeText(this,
                "Could not find Virtual RAM settings on this phone. Search Settings for 'Virtual RAM', 'RAM expansion' or 'Memory extension'.",
                Toast.LENGTH_LONG).show();
        openSettings(Settings.ACTION_SETTINGS, null);
    }

    // ---------- Free Fire launch ----------

    private String installedFreeFirePackage() {
        PackageManager pm = getPackageManager();
        for (String pkg : FF_PACKAGES) {
            try {
                pm.getPackageInfo(pkg, 0);
                return pkg;
            } catch (Exception ignored) {}
        }
        return null;
    }

    private void openFreeFire() {
        String pkg = installedFreeFirePackage();
        if (pkg == null) {
            Toast.makeText(this, "Free Fire was not found on this phone. Please check if it is installed.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch == null) {
            Toast.makeText(this, "Could not open Free Fire.", Toast.LENGTH_SHORT).show();
            return;
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(launch);
    }


    // ---------- Secondary sections ----------

    private void updateRamUi() {
        for (int i = 0; i < ramButtons.size(); i++) {
            styleChip(ramButtons.get(i), i == selectedRam);
        }
        settingsBox.removeAllViews();
        String[] lines = RAM_SETTINGS[selectedRam].split("\n");
        for (int i = 0; i < lines.length; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(6), 0, dp(6));
            if (i > 0) {
                View divider = new View(this);
                divider.setBackgroundColor(BORDER);
                settingsBox.addView(divider, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }
            TextView dot = text("●", 9, accent, true);
            dot.setPadding(0, 0, dp(10), 0);
            row.addView(dot);
            TextView line = text("", 14, TEXT, false);
            String raw = lines[i];
            int colon = raw.indexOf(": ");
            if (colon > 0) {
                SpannableString ss = new SpannableString(raw);
                ss.setSpan(new ForegroundColorSpan(MUTED), 0, colon + 1,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                ss.setSpan(new StyleSpan(Typeface.BOLD), colon + 2, raw.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                line.setText(ss);
            } else {
                line.setText(raw);
            }
            row.addView(line, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            settingsBox.addView(row);
        }
    }

    private void updateProblemUi() {
        for (int i = 0; i < problemButtons.size(); i++) {
            styleChip(problemButtons.get(i), i == selectedProblem);
        }
        tipText.setText(PROBLEM_TIPS[selectedProblem]);
    }

    // ---------- FPS run test (real display frame measurement) ----------

    private float displayRefreshHz() {
        try {
            Display d = getWindowManager().getDefaultDisplay();
            if (d != null && d.getRefreshRate() > 0) return d.getRefreshRate();
        } catch (Exception ignored) {}
        return 60f;
    }

    private void runFpsTest() {
        if (fpsRunning) return;
        fpsRunning = true;
        fpsStartNanos = 0;
        fpsLastNanos = 0;
        fpsWorstNanos = 0;
        fpsFrames = 0;
        fpsJank = 0;
        fpsDropped = 0;
        fpsLiveStamp = 0;
        fpsLiveFrames = 0;
        fpsBtn.setEnabled(false);
        fpsBtn.setText("🎞  FPS test running\u2026 5");
        fpsResult.setText("Measuring display frames\u2026 keep this page open.");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (fpsAnim != null) fpsAnim.setRunning(true);
        Choreographer.getInstance().postFrameCallback(fpsCallback);
    }

    private void onFpsFrame(long frameTimeNanos) {
        if (!fpsRunning) return;
        if (fpsStartNanos == 0) {
            fpsStartNanos = frameTimeNanos;
            fpsLastNanos = frameTimeNanos;
            fpsLiveStamp = frameTimeNanos;
        } else {
            long dt = frameTimeNanos - fpsLastNanos;
            fpsLastNanos = frameTimeNanos;
            if (dt > 0) {
                fpsFrames++;
                fpsLiveFrames++;
                if (dt > fpsWorstNanos) fpsWorstNanos = dt;
                double expectedMs = 1000.0 / displayRefreshHz();
                double dtMs = dt / 1000000.0;
                if (dtMs > expectedMs * 1.5) {
                    fpsJank++;
                    fpsDropped += Math.max(0,
                            (int) Math.round(dtMs / expectedMs) - 1);
                }
            }
        }
        double elapsed = (frameTimeNanos - fpsStartNanos) / 1000000000.0;
        if (fpsAnim != null) {
            fpsAnim.setPhase((float) (elapsed / 5.0));
            fpsAnim.invalidate();
        }
        if (frameTimeNanos - fpsLiveStamp >= 250000000L) {
            double window = (frameTimeNanos - fpsLiveStamp) / 1000000000.0;
            double liveFps = window > 0 ? fpsLiveFrames / window : 0;
            int remain = Math.max(0, (int) Math.ceil(5.0 - elapsed));
            fpsBtn.setText("🎞  FPS test running\u2026 " + remain);
            fpsResult.setText(String.format(Locale.US,
                    "Live FPS: %.0f   (%.1f / 5 sec)\nDisplay: %.0f Hz",
                    liveFps, Math.min(elapsed, 5.0), displayRefreshHz()));
            fpsLiveStamp = frameTimeNanos;
            fpsLiveFrames = 0;
        }
        if (elapsed >= 5.0) {
            finishFpsTest(elapsed);
            return;
        }
        Choreographer.getInstance().postFrameCallback(fpsCallback);
    }

    private void finishFpsTest(double elapsedSec) {
        double avgFps = elapsedSec > 0 ? fpsFrames / elapsedSec : 0;
        double worstMs = fpsWorstNanos / 1000000.0;
        double lowestFps = worstMs > 0 ? 1000.0 / worstMs : 0;
        double avgFrameMs = fpsFrames > 0 ? elapsedSec * 1000.0 / fpsFrames : 0;
        String verdict = avgFps >= displayRefreshHz() - 3
                ? "Display is running at full speed. If the game still lags, "
                  + "lower Graphics / High FPS in game settings or cool the phone."
                : avgFps >= 45
                ? "Good frame rate. Heat or background apps can still drop it in game."
                : "Low frame rate. Close background apps, turn off Battery Saver, "
                  + "and let the phone cool, then test again.";
        stopFpsTest(false);
        fpsResult.setText(String.format(Locale.US,
                "Average FPS: %.1f\n"
                + "Lowest FPS: %.0f  (worst frame %.1f ms)\n"
                + "Frame time: %.1f ms average\n"
                + "Janky frames: %d   Dropped frames: ~%d\n"
                + "Display refresh rate: %.0f Hz\n\n"
                + "%s\n\n"
                + "Note: this measures the display frame rate inside this app. "
                + "It does not read Free Fire's FPS; in-game FPS depends on "
                + "the game settings and the phone.",
                avgFps, lowestFps, worstMs, avgFrameMs,
                fpsJank, fpsDropped, displayRefreshHz(), verdict));
    }

    private void stopFpsTest(boolean cancelled) {
        if (!fpsRunning) return;
        fpsRunning = false;
        Choreographer.getInstance().removeFrameCallback(fpsCallback);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (fpsAnim != null) fpsAnim.setRunning(false);
        if (fpsBtn != null) {
            fpsBtn.setEnabled(true);
            fpsBtn.setText("🎞  Run FPS test (5 seconds)");
        }
        if (cancelled && fpsResult != null) {
            fpsResult.setText("FPS test stopped. Press the button to run it again.");
        }
    }

    // Animated strip shown while the FPS test runs, so real frames are
    // being produced and measured. Draws a moving dot + progress bar.
    private class FpsTestView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float phase = 0f;
        private boolean running = false;

        FpsTestView(Context ctx) { super(ctx); }

        void setPhase(float p) { phase = Math.max(0f, Math.min(1f, p)); }
        void setRunning(boolean r) {
            running = r;
            if (!r) phase = 0f;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float pad = dp(14);
            float cy = h / 2f - dp(6);
            // track
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(3));
            paint.setColor(BORDER);
            canvas.drawLine(pad, cy, w - pad, cy, paint);
            // progress
            paint.setColor(accent);
            canvas.drawLine(pad, cy, pad + (w - 2 * pad) * phase, cy, paint);
            // moving dot (ping-pong while running)
            float t = running
                    ? (float) (0.5 - 0.5 * Math.cos(phase * Math.PI * 10))
                    : 0f;
            float cx = pad + (w - 2 * pad) * t;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent2);
            canvas.drawCircle(cx, cy, dp(9), paint);
            paint.setColor(darkOnAccent);
            canvas.drawCircle(cx, cy, dp(3), paint);
            // label
            paint.setColor(MUTED);
            paint.setTextSize(dp(11));
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText(running ? "FPS TEST RUNNING" : "FPS TEST",
                    pad, h - dp(8), paint);
        }
    }

    // ---------- Game Mode settings ----------

    private void openGameModeSettings() {
        String[][] candidates = {
                // Samsung Game Booster / Game Launcher
                {"com.samsung.android.game.gamehome",
                        "com.samsung.android.game.gamehome.settings.SettingsActivity"},
                {"com.samsung.android.game.gamehome",
                        "com.samsung.android.game.gamehome.MainActivity"},
                // Xiaomi / Redmi Game Turbo
                {"com.miui.securitycenter",
                        "com.miui.gamebooster.activity.GameBoosterSettingActivity"},
                {"com.miui.securitycenter",
                        "com.miui.gamebooster.activity.GameBoosterActivity"},
                // Oppo / Realme Game Space
                {"com.coloros.gamespace", "com.coloros.gamespace.GameSpaceActivity"},
                {"com.oplus.games", "com.oplus.games.GameSpaceActivity"},
                // Vivo game mode
                {"com.vivo.game", "com.vivo.game.ui.GameActivity"},
                // OnePlus Game Space
                {"com.oneplus.gamespace", "com.oneplus.gamespace.GameSpaceActivity"}
        };
        for (String[] c : candidates) {
            try {
                Intent i = new Intent();
                i.setClassName(c[0], c[1]);
                if (getPackageManager().resolveActivity(i, 0) != null) {
                    startActivity(i);
                    return;
                }
            } catch (Exception ignored) {}
        }
        // Generic Android game settings action where available
        try {
            Intent i = new Intent("android.settings.GAME_SETTINGS");
            if (getPackageManager().resolveActivity(i, 0) != null) {
                startActivity(i);
                return;
            }
        } catch (Exception ignored) {}
        Toast.makeText(this,
                "Could not find Game Mode settings on this phone. Search Settings for 'Game'.",
                Toast.LENGTH_LONG).show();
        openSettings(Settings.ACTION_SETTINGS, null);
    }

    // ---------- Bloatware / app manager (safe debloater) ----------

    // Curated, original list of commonly pre-installed, usually-optional apps.
    // Format: package|brand. Critical system components are deliberately absent.
    private static final String[] BLOATWARE = {
            // Xiaomi / Redmi / Poco
            "com.miui.analytics|Xiaomi", "com.miui.msa.global|Xiaomi",
            "com.miui.hybrid|Xiaomi", "com.miui.hybrid.accessory|Xiaomi",
            "com.miui.player|Xiaomi", "com.miui.videoplayer|Xiaomi",
            "com.miui.bugreport|Xiaomi", "com.xiaomi.glgm|Xiaomi",
            "com.xiaomi.mipicks|Xiaomi", "com.miui.daemon|Xiaomi",
            "com.miui.yellowpage|Xiaomi", "com.miui.miservice|Xiaomi",
            "com.xiaomi.payment|Xiaomi", "com.miui.compass|Xiaomi",
            "com.miui.gallery|Xiaomi", "com.miui.cleanmaster|Xiaomi",
            // Samsung
            "com.samsung.android.bixby.agent|Samsung",
            "com.samsung.android.app.spage|Samsung",
            "com.samsung.android.bixby.wakeup|Samsung",
            "com.samsung.android.bixby.service|Samsung",
            "com.samsung.android.app.tips|Samsung",
            "com.samsung.android.mobileservice|Samsung",
            "com.samsung.android.samsungpass|Samsung",
            "com.samsung.android.app.watchmanager|Samsung",
            "com.samsung.android.aremoji|Samsung",
            "com.samsung.android.app.routines|Samsung",
            "com.sec.android.app.samsungapps|Samsung",
            // Oppo / Realme
            "com.heytap.browser|Oppo/Realme", "com.coloros.video|Oppo/Realme",
            "com.oppo.market|Oppo/Realme", "com.heytap.market|Oppo/Realme",
            "com.nearme.gamecenter|Oppo/Realme",
            "com.oppo.quicksearchbox|Oppo/Realme",
            "com.coloros.assistantscreen|Oppo/Realme",
            "com.oppo.usercenter|Oppo/Realme",
            "com.coloros.filemanager|Oppo/Realme",
            "com.heytap.cloud|Oppo/Realme", "com.coloros.ocrscanner|Oppo/Realme",
            // Vivo / iQOO
            "com.vivo.browser|Vivo", "com.vivo.appstore|Vivo",
            "com.bbk.appstore|Vivo", "com.vivo.easyshare|Vivo",
            "com.vivo.globalsearch|Vivo", "com.vivo.assistant|Vivo",
            "com.vivo.video|Vivo", "com.vivo.website|Vivo",
            // Huawei / Honor
            "com.huawei.browser|Huawei", "com.huawei.appmarket|Huawei",
            "com.huawei.video|Huawei", "com.huawei.music|Huawei",
            "com.huawei.health|Huawei",
            // OnePlus
            "com.oneplus.account|OnePlus", "com.oneplus.store|OnePlus",
            "com.oneplus.brickmode|OnePlus",
            // Common pre-installed third-party / Google optional apps
            "com.facebook.system|Facebook", "com.facebook.appmanager|Facebook",
            "com.facebook.services|Facebook", "com.facebook.katana|Facebook",
            "com.netflix.mediaclient|Netflix",
            "com.netflix.partner.activation|Netflix",
            "com.spotify.music|Spotify", "com.skype.raider|Skype",
            "com.amazon.mShop.android.shopping|Amazon",
            "com.google.android.videos|Google",
            "com.google.android.apps.magazines|Google",
            "com.google.android.apps.books|Google",
            "com.google.android.apps.youtube.music|Google",
            "com.google.android.apps.tachyon|Google",
            "com.microsoft.office.officehubrow|Microsoft",
            "com.microsoft.skydrive|Microsoft",
            "com.linkedin.android|LinkedIn"
    };

    private void loadBloatEntries() {
        bloatEntries.clear();
        PackageManager pm = getPackageManager();
        for (String entry : BLOATWARE) {
            String[] parts = entry.split("\\|");
            String pkg = parts[0];
            String brand = parts.length > 1 ? parts[1] : "";
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                String label = String.valueOf(pm.getApplicationLabel(ai));
                boolean system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                bloatEntries.add(new String[]{pkg, label, brand, system ? "1" : "0"});
            } catch (Exception ignored) {
                // Not installed on this phone — skip.
            }
        }
        Collections.sort(bloatEntries,
                Comparator.comparing((String[] e) -> e[1].toLowerCase(Locale.US)));
    }

    private void renderBloat() {
        if (bloatListBox == null) return;
        bloatListBox.removeAllViews();
        String query = bloatSearch != null
                ? bloatSearch.getText().toString().trim().toLowerCase(Locale.US) : "";
        List<String[]> filtered = new ArrayList<>();
        for (String[] e : bloatEntries) {
            if (query.isEmpty()
                    || e[1].toLowerCase(Locale.US).contains(query)
                    || e[0].toLowerCase(Locale.US).contains(query)) {
                filtered.add(e);
            }
        }
        if (filtered.isEmpty()) {
            TextView empty = text(bloatEntries.isEmpty()
                    ? "No bloatware from the list was found on this phone. Good news!"
                    : "No app matches your search.",
                    13, MUTED, false);
            empty.setPadding(dp(2), dp(10), dp(2), dp(4));
            bloatListBox.addView(empty);
            bloatShowMore.setVisibility(View.GONE);
            return;
        }
        int limit = Math.min(bloatShown, filtered.size());
        for (int i = 0; i < limit; i++) {
            bloatListBox.addView(bloatRow(filtered.get(i), i > 0));
        }
        if (filtered.size() > limit) {
            bloatShowMore.setVisibility(View.VISIBLE);
            bloatShowMore.setText("Show more (" + (filtered.size() - limit) + " remaining)");
        } else {
            bloatShowMore.setVisibility(View.GONE);
        }
    }

    private View bloatRow(final String[] e, boolean divider) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        if (divider) {
            View d = new View(this);
            d.setBackgroundColor(BORDER);
            wrap.addView(d, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        ImageView bloatIv = new ImageView(this);
        loadIconInto(bloatIv, e[0]);
        LinearLayout.LayoutParams bivLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        bivLp.setMargins(0, 0, dp(12), 0);
        row.addView(bloatIv, bivLp);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView label = text(e[1], 14, TEXT, true);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(label);
        boolean system = "1".equals(e[3]);
        TextView sub = text(e[0] + "  ·  " + e[2] + (system ? "  ·  system app" : "  ·  user app"),
                11, MUTED, false);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(sub);
        row.addView(texts, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button action = new Button(this);
        action.setText(system ? "App Info" : "Uninstall");
        action.setTextColor(system ? TEXT : RED);
        action.setTextSize(12);
        action.setAllCaps(false);
        action.setBackground(ghostBg());
        action.setMinHeight(dp(42));
        action.setMinimumWidth(0);
        action.setPadding(dp(12), dp(6), dp(12), dp(6));
        action.setStateListAnimator(null);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.setMargins(dp(8), 0, 0, 0);
        row.addView(action, alp);
        final String pkg = e[0];
        action.setOnClickListener(view -> {
            if (system) {
                Toast.makeText(this,
                        "System app: only disable it if App Info shows a 'Disable' option. If you are not sure, leave it as it is.",
                        Toast.LENGTH_LONG).show();
                openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + pkg));
            } else {
                try {
                    startActivity(new Intent(Intent.ACTION_DELETE,
                            Uri.parse("package:" + pkg)));
                } catch (Exception ex) {
                    openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + pkg));
                }
            }
        });
        wrap.addView(row);
        return wrap;
    }

    // ---------- Samsung / GOS (safe equivalent) ----------

    private void buildSamsungSection(LinearLayout root) {
        boolean samsung = "samsung".equalsIgnoreCase(Build.MANUFACTURER);
        if (!samsung) {
            LinearLayout noteCard = card(root);
            sectionTitle(noteCard, "Samsung GOS", null);
            TextView t = text("Your phone is not Samsung (" + Build.MANUFACTURER
                    + "), so the GOS section is not needed.", 13, MUTED, false);
            t.setPadding(dp(14), dp(6), 0, 0);
            noteCard.addView(t);
            return;
        }
        LinearLayout samCard = card(root);
        sectionTitle(samCard, "Samsung gaming (GOS)",
                "GOS (Game Optimization Service) is a Samsung service that controls game performance.");
        addSamsungAppRow(samCard, "GOS — Game Optimization Service",
                "com.samsung.android.game.gos");
        addSamsungAppRow(samCard, "Game Launcher",
                "com.samsung.android.game.gamehome");
        TextView note = text(
                "Truth: fully disabling GOS and enabling Power Bypass charging "
                + "can only be done on supported Samsung S/Note/Z models through PC ADB or Samsung's own Game Booster settings. "
                + "This app cannot do it directly and will not try to.\n\n"
                + "To reduce heat: check performance mode in Game Booster settings, do not play while charging "
                + "(models with bypass charging have that option in Game Booster), and remove the cover.",
                13, MUTED, false);
        note.setPadding(dp(2), dp(10), dp(2), 0);
        samCard.addView(note);
        Button gb = ghostButton("🎯  Open Game Booster settings", accent);
        LinearLayout.LayoutParams gblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gblp.setMargins(0, dp(12), 0, 0);
        samCard.addView(gb, gblp);
        gb.setOnClickListener(view -> openGameModeSettings());
    }

    private void addSamsungAppRow(LinearLayout parent, String label, final String pkg) {
        boolean installed;
        try {
            getPackageManager().getPackageInfo(pkg, 0);
            installed = true;
        } catch (Exception e) {
            installed = false;
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(2));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(label, 14, TEXT, true));
        texts.addView(text(pkg + (installed ? "  ·  installed" : "  ·  not on this phone"),
                11, installed ? accent : MUTED, false));
        row.addView(texts, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (installed) {
            Button info = new Button(this);
            info.setText("App Info");
            info.setTextColor(TEXT);
            info.setTextSize(12);
            info.setAllCaps(false);
            info.setBackground(ghostBg());
            info.setMinHeight(dp(42));
            info.setMinimumWidth(0);
            info.setPadding(dp(12), dp(6), dp(12), dp(6));
            info.setStateListAnimator(null);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ilp.setMargins(dp(8), 0, 0, 0);
            row.addView(info, ilp);
            info.setOnClickListener(view -> openSettings(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
        }
        parent.addView(row);
    }

    // ---------- UI helpers ----------

    private int darken(int color, float factor) {
        return Color.rgb(
                Math.round(Color.red(color) * factor),
                Math.round(Color.green(color) * factor),
                Math.round(Color.blue(color) * factor));
    }

    private int accentAlpha(int alpha) {
        return Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent));
    }

    /** Haptic tick only; returns false so clicks still fire. */
    private void pressFx(final View v) {
        v.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            }
            return false;
        });
    }

    private LinearLayout detachedCard() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(rounded(CARD, 20, BORDER, 1));
        c.setElevation(dp(3));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        return c;
    }

    private void addCardTo(LinearLayout parent, LinearLayout cardLayout) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(7), 0, dp(7));
        parent.addView(cardLayout, lp);
    }

    private void selectTab(int idx) {
        if (idx != 5 && fpsRunning) stopFpsTest(true);
        if (idx == 4) ensureGamesPageBuilt();
        licensesOpen = false;
        if (licensesScroll != null) licensesScroll.setVisibility(View.GONE);
        selectedTab = idx;
        prefs.edit().putInt("tab", idx).apply();
        ScrollView[] scrolls = {homeScroll, hudScroll, monitorScroll,
                historyScroll, appsScroll, toolsScroll};
        for (int i = 0; i < scrolls.length; i++) {
            if (scrolls[i] == null) continue;
            scrolls[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
        }
        if (idx == 0) refreshDevice(true);
        int[] tabPages = {0, 4, 5};
        for (int i = 0; i < tabButtons.size(); i++) {
            Button b = tabButtons.get(i);
            if (i < tabPages.length && tabPages[i] == idx) {
                b.setBackground(primaryBg(new int[]{accent, accent2},
                        new int[]{darken(accent, 0.72f), darken(accent2, 0.72f)}, 16));
                b.setTextColor(darkOnAccent);
                b.setTypeface(Typeface.DEFAULT_BOLD);
            } else {
                b.setBackground(rounded(CARD2, 16, BORDER, 1));
                b.setTextColor(MUTED);
                b.setTypeface(Typeface.DEFAULT);
            }
        }
    }


    /** Build the heavier Games page only when it is first opened. */
    private void ensureGamesPageBuilt() {
        if (gamesPageBuilt) return;
        gamesPageBuilt = true;
        // ---- Games page: launcher first, then bloatware + app manager ----
        buildGamesCard(appsRoot);

        // ---- Bloatware remover (Games page) ----
        LinearLayout bloatCard = card(appsRoot);
        sectionTitle(bloatCard, "Bloatware remover",
                "List of unwanted pre-installed apps. This app never removes anything by itself — "
                + "every app goes through Android's own confirmation screen.");
        TextView bloatWarn = text("⚠️ Do not remove important system apps. "
                + "If you are not sure, check App Info before removing. "
                + "The app needs permission to see all packages only to show this list.",
                12, AMBER, false);
        bloatWarn.setPadding(dp(2), dp(8), dp(2), dp(4));
        bloatCard.addView(bloatWarn);

        bloatSearch = new EditText(this);
        bloatSearch.setHint("Search app name or package…");
        bloatSearch.setHintTextColor(MUTED);
        bloatSearch.setTextColor(TEXT);
        bloatSearch.setTextSize(14);
        bloatSearch.setSingleLine(true);
        bloatSearch.setInputType(InputType.TYPE_CLASS_TEXT);
        bloatSearch.setBackground(rounded(CARD2, 14, BORDER, 1));
        bloatSearch.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams bslp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bslp.setMargins(0, dp(8), 0, dp(4));
        bloatCard.addView(bloatSearch, bslp);
        bloatSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) {
                bloatShown = 30;
                renderBloat();
            }
            @Override public void afterTextChanged(Editable e) {}
        });

        bloatListBox = new LinearLayout(this);
        bloatListBox.setOrientation(LinearLayout.VERTICAL);
        bloatCard.addView(bloatListBox);
        bloatShowMore = ghostButton("Show more", accent);
        LinearLayout.LayoutParams smlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        smlp.setMargins(0, dp(8), 0, 0);
        bloatCard.addView(bloatShowMore, smlp);
        bloatShowMore.setOnClickListener(view -> {
            bloatShown += 30;
            renderBloat();
        });
        TextView bloatLoading = text("Loading…", 13, MUTED, false);
        bloatLoading.setPadding(dp(2), dp(10), dp(2), dp(4));
        bloatListBox.addView(bloatLoading);
        new Thread(() -> {
            loadBloatEntries();
            runOnUiThread(this::renderBloat);
        }).start();

        // ---- App manager: all user apps + sizes (Apps) ----
        buildAppManagerCard(appsRoot);

    }

    // ---------- Low / Mid / High end device mode ----------

    /** Rows per page in the Games list, by device mode. */
    private int pageSize() {
        // v16: smaller pages = fewer rows/icons built at once.
        return effectiveMode == DeviceMode.LOW ? 12
                : effectiveMode == DeviceMode.MID ? 18 : 24;
    }

    /** Icon cache + loader threads scaled by device mode. */
    private void applyIconLimits() {
        try {
            int threads = effectiveMode == DeviceMode.LOW ? 1
                    : effectiveMode == DeviceMode.MID ? 1 : 2;
            int cacheKb = effectiveMode == DeviceMode.LOW
                    ? Math.max(384, ICON_CACHE_FULL_KB / 6)
                    : effectiveMode == DeviceMode.MID
                            ? Math.max(512, ICON_CACHE_FULL_KB / 3)
                            : Math.max(768, ICON_CACHE_FULL_KB / 2);
            // Pool resize order matters: raise max before core, lower
            // core before max, or ThreadPoolExecutor throws.
            if (threads > ICON_EXECUTOR.getMaximumPoolSize()) {
                ICON_EXECUTOR.setMaximumPoolSize(threads);
                ICON_EXECUTOR.setCorePoolSize(threads);
            } else {
                ICON_EXECUTOR.setCorePoolSize(threads);
                ICON_EXECUTOR.setMaximumPoolSize(threads);
            }
            ICON_CACHE.resize(cacheKb);
        } catch (Exception ignored) {}
    }

    private String deviceClassText() {
        double gb = DeviceMode.totalRamBytes(this) / 1073741824.0;
        String specs = String.format(Locale.US, "%.1f GB RAM, %d cores",
                gb, DeviceMode.cores())
                + (DeviceMode.isLowRamDevice(this)
                        ? ", Android low-RAM device" : "");
        return "Detected: " + DeviceMode.name(detectedMode)
                + " (" + specs + ")";
    }

    private String modeBoostNote() {
        switch (effectiveMode) {
            case DeviceMode.LOW:
                return "Stronger two-pass boost, no overlay, no "
                        + "animations. In Free Fire use Graphics: Smooth, "
                        + "High FPS: High (Normal if it still lags/heats), "
                        + "Shadow / High Res / Effects: Off.";
            case DeviceMode.HIGH:
                return "Light animations and no overlay. In Free Fire you "
                        + "can try Graphics: Standard/Ultra and High FPS: "
                        + "High/Ultra, and set the phone refresh rate to max "
                        + "— only suggestions, lower them if it heats up.";
            default:
                return "Two-pass balanced boost and no overlay. In Free Fire use "
                        + "Graphics: Smooth, High FPS: High, Shadow / "
                        + "High Res: Off, Effects: Low/Off.";
        }
    }

    private String modeTipsText() {
        switch (effectiveMode) {
            case DeviceMode.LOW:
                return "🐢 Low-end smooth gameplay tips:\n"
                        + "• Free Fire: Graphics Smooth\n"
                        + "• High FPS: High — if it still lags or heats, "
                        + "use Normal. Steady FPS beats a big number.\n"
                        + "• Shadow, High Res, Effects: Off · "
                        + "Performance Mode: On\n"
                        + "• Keep at least 2 GB storage free\n"
                        + "• Do not play while charging; remove the cover "
                        + "if it heats\n"
                        + "• Tap Boost & Play before "
                        + "every session";
            case DeviceMode.HIGH:
                return "🚀 High-end gameplay tips:\n"
                        + "• Phone display: set refresh rate to max "
                        + "(90/120 Hz if supported)\n"
                        + "• Free Fire: Graphics Standard/Ultra, "
                        + "High FPS: High/Ultra (suggestions — lower if "
                        + "it heats)\n"
                        + "• Shadow: Off (enemies are easier to see)\n"
                        + "• Game Priority for steady frames (no overlay lag)";
            default:
                return "⚖ Mid-end balanced gameplay tips:\n"
                        + "• Free Fire: Graphics Smooth "
                        + "(try Standard if the phone stays cool)\n"
                        + "• High FPS: High\n"
                        + "• Shadow, High Res: Off · Effects: Low/Off\n"
                        + "• Keep at least 1 GB storage free\n"
                        + "• Boost before long sessions; cool the phone "
                        + "if FPS drops";
        }
    }

    private void buildDeviceModeCard(LinearLayout root) {
        LinearLayout c = card(root);
        sectionTitle(c, "📱 Device Mode — Low / Mid / High",
                "Separate settings for each phone class. Auto detects from "
                        + "RAM and CPU cores; or pick a mode yourself. "
                        + "One-click boost and Game Priority follow it.");
        deviceModeStatus = text("", 14, TEXT, true);
        deviceModeStatus.setPadding(dp(2), dp(10), dp(2), 0);
        c.addView(deviceModeStatus);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(10), 0, 0);
        String[] labels = {"Auto", "🐢 Low", "⚖ Mid", "🚀 High"};
        int[] values = {DeviceMode.AUTO, DeviceMode.LOW,
                DeviceMode.MID, DeviceMode.HIGH};
        deviceModeButtons.clear();
        for (int i = 0; i < labels.length; i++) {
            Button b = chip(labels[i]);
            final int value = values[i];
            b.setOnClickListener(view -> setDeviceMode(value));
            deviceModeButtons.add(b);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.setMargins(dp(6), 0, 0, 0);
            row.addView(b, lp);
        }
        c.addView(row);
        LinearLayout tipsBox = new LinearLayout(this);
        tipsBox.setOrientation(LinearLayout.VERTICAL);
        tipsBox.setBackground(rounded(CARD2, 14, BORDER, 1));
        tipsBox.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.setMargins(0, dp(10), 0, 0);
        deviceModeTips = text("", 13, TEXT, false);
        tipsBox.addView(deviceModeTips);
        c.addView(tipsBox, tlp);
    }

    private void setDeviceMode(int value) {
        selectedMode = value;
        prefs.edit().putInt(DeviceMode.PREF_KEY, value).apply();
        effectiveMode = value == DeviceMode.AUTO ? detectedMode : value;
        applyIconLimits();
        gameShown = pageSize();
        if (gamesLoaded) renderGames();
        lastMonitorUpdateMs = 0;
        updateDeviceModeUi();
        refreshDevice();
        Toast.makeText(this, "Device mode: "
                + DeviceMode.name(effectiveMode)
                + (value == DeviceMode.AUTO ? " (auto)" : ""),
                Toast.LENGTH_SHORT).show();
    }

    private void updateDeviceModeUi() {
        if (deviceModeStatus != null) {
            deviceModeStatus.setText(deviceClassText()
                    + "\nActive mode: " + DeviceMode.name(effectiveMode)
                    + (selectedMode == DeviceMode.AUTO
                            ? " (auto-detected)" : " (your choice)"));
            deviceModeStatus.setTextColor(accent);
        }
        int[] values = {DeviceMode.AUTO, DeviceMode.LOW,
                DeviceMode.MID, DeviceMode.HIGH};
        for (int i = 0; i < deviceModeButtons.size() && i < values.length; i++) {
            styleChip(deviceModeButtons.get(i), values[i] == selectedMode);
        }
        if (deviceModeTips != null) deviceModeTips.setText(modeTipsText());
        if (lagFixTips != null) lagFixTips.setText(lagFixText());
    }

    /** Concise per-mode lag-fix tips (v16). */
    private String lagFixText() {
        String common = "\n• No FPS overlay runs over the game now, "
                + "so that lag source is gone\n"
                + "• Restart the phone if it has not restarted in days\n"
                + "• Pause downloads/updates; stable Wi-Fi beats weak data\n"
                + "• Do not play while charging if the phone heats";
        switch (effectiveMode) {
            case DeviceMode.LOW:
                return "🐢 Low-end lag fix:\n"
                        + "• Graphics Smooth, High FPS Normal if High lags\n"
                        + "• Shadow / High Res / Effects OFF, keep 2 GB free\n"
                        + "• Boost before every session; close WhatsApp/"
                        + "Instagram type apps yourself too" + common;
            case DeviceMode.HIGH:
                return "🚀 High-end lag fix:\n"
                        + "• If it heats, drop Graphics/High FPS one step — "
                        + "steady frames beat max settings\n"
                        + "• Refresh rate max only if the phone stays cool\n"
                        + "• Keep 1 GB+ storage free" + common;
            default:
                return "⚖ Mid-end lag fix:\n"
                        + "• Graphics Smooth, High FPS High, Effects Low/Off\n"
                        + "• Keep 1 GB+ storage free; cool the phone if "
                        + "FPS drops" + common;
        }
    }

    private void buildLagFixCard(LinearLayout root) {
        LinearLayout c = card(root);
        sectionTitle(c, "🛠 Lag Fix — smooth gameplay",
                "Little lag on any phone class: this app now uses less "
                + "RAM/CPU itself (no overlay, fewer animations, "
                + "two-pass boost in every mode). These tips help more:");
        lagFixTips = text(lagFixText(), 13, TEXT, false);
        lagFixTips.setBackground(rounded(CARD2, 14, BORDER, 1));
        lagFixTips.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(10), 0, 0);
        c.addView(lagFixTips, lp);
    }

    // ---------- Gaming Mode ----------

    private void buildGamingCard(LinearLayout parent) {
        LinearLayout cardLayout = card(parent);
        sectionTitle(cardLayout, "🎮 Gaming Mode",
                "Turn ON: DND + screen timeout + RAM boost, all in one tap.");
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, 0);
        gamingStatus = text("Gaming Mode is OFF.", 14, MUTED, false);
        row.addView(gamingStatus, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        gamingSwitch = new Switch(this);
        gamingSwitch.setText("");
        gamingSwitch.setTextColor(TEXT);
        gamingSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
        gamingSwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(
                Color.rgb(38, 52, 66)));
        pressFx(gamingSwitch);
        row.addView(gamingSwitch);
        cardLayout.addView(row);
        gamingSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (!gamingSuppress) setGamingMode(checked);
        });

        gamingGrantBox = new LinearLayout(this);
        gamingGrantBox.setOrientation(LinearLayout.VERTICAL);
        gamingGrantBox.setVisibility(View.GONE);
        TextView grantNote = text("Some permissions are not given yet — I skipped those. "
                + "If you want, allow them from here:", 12, AMBER, false);
        grantNote.setPadding(dp(2), dp(10), dp(2), dp(2));
        gamingGrantBox.addView(grantNote);
        grantDndBtn = ghostButton("Give DND permission", TEXT);
        grantWriteBtn = ghostButton("Give screen timeout permission", TEXT);
        Button[] grants = {grantDndBtn, grantWriteBtn};
        for (Button g : grants) {
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            glp.setMargins(0, dp(8), 0, 0);
            gamingGrantBox.addView(g, glp);
        }
        grantDndBtn.setOnClickListener(view ->
                openSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, null));
        grantWriteBtn.setOnClickListener(view -> {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                Toast.makeText(this, "Could not open those settings.",
                        Toast.LENGTH_SHORT).show();
            }
        });
        cardLayout.addView(gamingGrantBox);
        if (prefs.getBoolean("gaming_on", false)) {
            gamingSuppress = true;
            gamingSwitch.setChecked(true);
            gamingSuppress = false;
            gamingStatus.setText("Gaming Mode is ON.");
            gamingStatus.setTextColor(accent);
            updateGamingGrants();
        }
    }

    private void updateGamingGrants() {
        if (gamingGrantBox == null || gamingSwitch == null) return;
        if (!gamingSwitch.isChecked()) {
            gamingGrantBox.setVisibility(View.GONE);
            return;
        }
        NotificationManager nm = (NotificationManager)
                getSystemService(Context.NOTIFICATION_SERVICE);
        boolean dndOk = nm != null && nm.isNotificationPolicyAccessGranted();
        boolean writeOk = Settings.System.canWrite(this);
        grantDndBtn.setVisibility(dndOk ? View.GONE : View.VISIBLE);
        grantWriteBtn.setVisibility(writeOk ? View.GONE : View.VISIBLE);
        gamingGrantBox.setVisibility(!dndOk || !writeOk
                ? View.VISIBLE : View.GONE);
    }

    private void setGamingMode(boolean on) {
        prefs.edit().putBoolean("gaming_on", on).apply();
        logText.setText("");
        stepText.setVisibility(View.GONE);
        if (on) {
            appendLog("🎮 Turning Gaming Mode ON…");
            saveGamingSettingsIfNeeded();
            // 1. DND
            try {
                NotificationManager nm = (NotificationManager)
                        getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                    nm.setInterruptionFilter(
                            NotificationManager.INTERRUPTION_FILTER_PRIORITY);
                    appendLog("✓ DND is ON — notifications will not disturb you.");
                } else {
                    appendLog("✗ No DND permission, skipped. Below, in the Gaming Mode "
                            + "card, there is a permission button.");
                }
            } catch (Exception e) {
                appendLog("✗ Could not set DND, skipped.");
            }
            // 2. Screen timeout
            try {
                if (Settings.System.canWrite(this)) {
                    Settings.System.putInt(getContentResolver(),
                            Settings.System.SCREEN_OFF_TIMEOUT, 10 * 60 * 1000);
                    appendLog("✓ Screen timeout set to 10 minutes.");
                } else {
                    appendLog("✗ No screen timeout permission, skipped.");
                }
            } catch (Exception e) {
                appendLog("✗ Could not set screen timeout, skipped.");
            }
            updateGamingGrants();
            gamingStatus.setText("Gaming Mode ON — open the game after the boost finishes.");
            gamingStatus.setTextColor(accent);
            // 3. RAM boost (keep the step log above)
            if (boosting) {
                appendLog("RAM boost is already running. Gaming Mode will be ready when it finishes.");
            } else {
                preserveLog = true;
                runOptimize(false, () -> appendLog(
                        "🎮 Gaming Mode ready! Now open Free Fire and play well."));
            }
        } else {
            appendLog("🎮 Turning Gaming Mode OFF…");
            if (hasSavedGamingSettings()) {
                appendLog(restoreGamingSettings());
            } else {
                try {
                    NotificationManager nm = (NotificationManager)
                            getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
                        appendLog("✓ DND is back to normal — notifications will come.");
                    } else {
                        appendLog("No DND permission, so I could not change it.");
                    }
                } catch (Exception e) {
                    appendLog("Could not restore DND.");
                }
            }
            updateRestoreButton();
            gamingStatus.setText("Gaming Mode is OFF.");
            gamingStatus.setTextColor(MUTED);
            updateGamingGrants();
        }
    }

    // ---------- Battery details ----------

    private void buildBatteryCard(LinearLayout parent) {
        LinearLayout cardLayout = card(parent);
        sectionTitle(cardLayout, "🔋 Battery details", null);
        battStateText = text("", 14, TEXT, true);
        battStateText.setPadding(dp(14), dp(6), 0, dp(2));
        cardLayout.addView(battStateText);
        TextView[] v = new TextView[1];
        TextView[] s = new TextView[1];
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        statTile(r1, "LEVEL", v, s); battLevelV = v[0]; battLevelS = s[0];
        statTile(r1, "TEMPERATURE", v, s); battTempV = v[0]; battTempS = s[0];
        cardLayout.addView(r1);
        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        statTile(r2, "VOLTAGE", v, s); battVoltV = v[0]; battVoltS = s[0];
        statTile(r2, "CURRENT", v, s); battCurrV = v[0]; battCurrS = s[0];
        cardLayout.addView(r2);
        LinearLayout r3 = new LinearLayout(this);
        r3.setOrientation(LinearLayout.HORIZONTAL);
        statTile(r3, "POWER (approx)", v, s); battWattV = v[0]; battWattS = s[0];
        statTile(r3, "HEALTH", v, s); battHealthV = v[0]; battHealthS = s[0];
        cardLayout.addView(r3);
        TextView note = text("Current / watts do not show on some phones, and on some phones "
                + "the sign (+ / −) changes — that is just how the phone reports it, not a problem.",
                12, MUTED, false);
        note.setPadding(dp(2), dp(8), dp(2), 0);
        cardLayout.addView(note);
    }

    private void refreshBatteryCard() {
        if (battLevelV == null) return;
        Intent battery = registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery == null) {
            battStateText.setText("Battery details not available.");
            return;
        }
        int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int pct = scale > 0 && level >= 0 ? Math.round(level * 100f / scale) : -1;
        double temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0;
        int voltageMv = battery.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        int health = battery.getIntExtra(BatteryManager.EXTRA_HEALTH, -1);

        String state;
        switch (status) {
            case BatteryManager.BATTERY_STATUS_CHARGING: state = "Charging"; break;
            case BatteryManager.BATTERY_STATUS_FULL: state = "Fully charged"; break;
            case BatteryManager.BATTERY_STATUS_DISCHARGING: state = "Battery in use"; break;
            case BatteryManager.BATTERY_STATUS_NOT_CHARGING: state = "Not charging"; break;
            default: state = "Charging status unknown"; break;
        }
        String plug = plugged == BatteryManager.BATTERY_PLUGGED_AC ? " · AC charger"
                : plugged == BatteryManager.BATTERY_PLUGGED_USB ? " · USB"
                : plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS ? " · Wireless charging"
                : "";
        battStateText.setText(state + plug);

        battLevelV.setText(pct >= 0 ? pct + "%" : "—");
        battLevelV.setTextColor(pct >= 0 && pct <= 20 ? RED
                : pct >= 0 && pct <= 40 ? AMBER : TEXT);
        battLevelS.setText(pct <= 20 && pct >= 0 ? "Please charge"
                : pct >= 80 ? "Ready for game" : "OK");
        battTempV.setText(String.format(Locale.US, "%.1f°C", temp));
        battTempV.setTextColor(temp >= 42 ? RED : temp >= 38 ? AMBER : TEXT);
        battTempS.setText(temp >= 42 ? "Very hot! Give it a rest"
                : temp >= 38 ? "A little hot" : "Normal");

        double volts = voltageMv > 0 ? voltageMv / 1000.0 : 0;
        battVoltV.setText(volts > 0
                ? String.format(Locale.US, "%.2f V", volts) : "—");
        battVoltS.setText(voltageMv > 0 ? voltageMv + " mV" : "Unknown");

        double milliAmps = 0;
        boolean currentOk = false;
        try {
            BatteryManager bm = (BatteryManager) getSystemService(Context.BATTERY_SERVICE);
            if (bm != null) {
                int micro = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
                if (micro != Integer.MIN_VALUE && micro != 0) {
                    milliAmps = micro / 1000.0;
                    currentOk = true;
                }
            }
        } catch (Exception ignored) {}
        battCurrV.setText(currentOk
                ? String.format(Locale.US, "%.0f mA", milliAmps) : "—");
        battCurrS.setText(currentOk ? "Sign changes by phone"
                : "This phone does not show it");

        if (currentOk && volts > 0) {
            double watts = volts * Math.abs(milliAmps) / 1000.0;
            battWattV.setText(String.format(Locale.US, "%.1f W", watts));
            battWattS.setText("Voltage × current");
        } else {
            battWattV.setText("—");
            battWattS.setText("Current unknown");
        }

        String healthText;
        switch (health) {
            case BatteryManager.BATTERY_HEALTH_GOOD: healthText = "Good"; break;
            case BatteryManager.BATTERY_HEALTH_OVERHEAT: healthText = "Too hot"; break;
            case BatteryManager.BATTERY_HEALTH_DEAD: healthText = "Battery weak"; break;
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE: healthText = "Voltage high"; break;
            case BatteryManager.BATTERY_HEALTH_COLD: healthText = "Too cold"; break;
            case BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE:
                healthText = "Some problem"; break;
            default: healthText = "Unknown"; break;
        }
        battHealthV.setText(healthText);
        battHealthV.setTextSize(16);
        battHealthS.setText(health == BatteryManager.BATTERY_HEALTH_GOOD
                ? "No problem" : "Please check");
    }

    // ---------- Sensitivity helper (advice only) ----------

    private void buildSensitivityCard(LinearLayout parent) {
        LinearLayout cardLayout = card(parent);
        sectionTitle(cardLayout, "🎯 Sensitivity helper",
                "Starting sensitivity suggestion based on your DPI + play style.");
        sensDpiLabel = text("", 14, TEXT, true);
        sensDpiLabel.setPadding(dp(2), dp(12), 0, dp(2));
        cardLayout.addView(sensDpiLabel);
        SeekBar seek = new SeekBar(this);
        seek.setMax(640 - 320);
        seek.setProgress(sensDpi - 320);
        seek.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        seek.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
        cardLayout.addView(seek, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                sensDpi = 320 + progress;
                if (fromUser) prefs.edit().putInt("sens_dpi", sensDpi).apply();
                updateSensitivity();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        styleRow.setPadding(0, dp(10), 0, dp(12));
        String[] styles = {"🔥 Rush", "⚖ Balanced", "🎯 Sniper"};
        for (int i = 0; i < styles.length; i++) {
            final int idx = i;
            Button b = chip(styles[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            styleRow.addView(b, lp);
            sensStyleButtons.add(b);
            b.setOnClickListener(view -> {
                sensStyle = idx;
                prefs.edit().putInt("sens_style", idx).apply();
                updateSensitivity();
            });
        }
        cardLayout.addView(styleRow);

        sensResultBox = new LinearLayout(this);
        sensResultBox.setOrientation(LinearLayout.VERTICAL);
        sensResultBox.setBackground(rounded(CARD2, 14, BORDER, 1));
        sensResultBox.setPadding(dp(14), dp(8), dp(14), dp(8));
        cardLayout.addView(sensResultBox);

        TextView note = text("This is only a starting point. Fine-tune it in the training ground. "
                + "This DPI is only for calculation — it does not change phone settings or game files. "
                + "Type the values yourself in the game settings.",
                12, MUTED, false);
        note.setPadding(dp(2), dp(10), dp(2), 0);
        cardLayout.addView(note);
        updateSensitivity();
    }

    private void updateSensitivity() {
        if (sensResultBox == null) return;
        for (int i = 0; i < sensStyleButtons.size(); i++) {
            styleChip(sensStyleButtons.get(i), i == sensStyle);
        }
        sensDpiLabel.setText("DPI: " + sensDpi
                + "  (your phone density: "
                + getResources().getDisplayMetrics().densityDpi + ")");
        String[] labels = {"General", "Red Dot", "2x Scope", "4x Scope",
                "Sniper Scope", "Free Look"};
        int[][] base = {
                {185, 175, 165, 155, 120, 150},  // Rush
                {165, 155, 145, 135, 105, 130},  // Balanced
                {145, 135, 125, 120, 95, 110}    // Sniper
        };
        // Higher DPI -> slightly lower sensitivity feels steadier.
        int adj = Math.round((440 - sensDpi) / 20f);
        sensResultBox.removeAllViews();
        for (int i = 0; i < labels.length; i++) {
            if (i > 0) {
                View divider = new View(this);
                divider.setBackgroundColor(BORDER);
                sensResultBox.addView(divider, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }
            int value = Math.max(0, Math.min(200, base[sensStyle][i] + adj));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(7), 0, dp(7));
            row.addView(text(labels[i], 14, MUTED, false),
                    new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(text(String.valueOf(value), 17, accent, true));
            sensResultBox.addView(row);
        }
    }

    // ---------- Theme accent picker ----------

    private void buildThemeCard(LinearLayout parent) {
        LinearLayout cardLayout = card(parent);
        sectionTitle(cardLayout, "🎨 Theme color",
                "Select the app accent color. The app will refresh after you select.");
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(12), 0, 0);
        int selected = Math.max(0, Math.min(ACCENT_PALETTES.length - 1,
                prefs.getInt("accent", 0)));
        for (int i = 0; i < ACCENT_PALETTES.length; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setText((i == selected ? "✓ " : "") + ACCENT_NAMES[i]);
            b.setTextSize(12);
            b.setAllCaps(false);
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setTextColor(ACCENT_PALETTES[i][2]);
            b.setBackground(rounded(ACCENT_PALETTES[i][0], 14,
                    i == selected ? Color.WHITE : BORDER, i == selected ? 2 : 1));
            b.setMinHeight(dp(52));
            b.setMinimumWidth(0);
            b.setPadding(dp(2), dp(8), dp(2), dp(8));
            b.setStateListAnimator(null);
            pressFx(b);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            row.addView(b, lp);
            themeButtons.add(b);
            b.setOnClickListener(view -> {
                if (prefs.getInt("accent", 0) == idx) return;
                prefs.edit().putInt("accent", idx).apply();
                Toast.makeText(this, ACCENT_NAMES[idx] + " theme applying…",
                        Toast.LENGTH_SHORT).show();
                recreate();
            });
        }
        cardLayout.addView(row);
    }

    // ---------- App manager (all user apps + sizes) ----------

    private void buildAppManagerCard(LinearLayout parent) {
        LinearLayout cardLayout = card(parent);
        sectionTitle(cardLayout, "📱 App manager",
                "All installed user apps. Find big apps and, "
                + "if you do not need them, uninstall through Android confirmation.");

        usageNote = text("", 12, MUTED, false);
        usageNote.setBackground(rounded(CARD2, 14, BORDER, 1));
        usageNote.setPadding(dp(13), dp(11), dp(13), dp(11));
        LinearLayout.LayoutParams unlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        unlp.setMargins(0, dp(10), 0, 0);
        cardLayout.addView(usageNote, unlp);
        usageBtn = ghostButton("Give Usage Access permission (to see app sizes)", accent);
        LinearLayout.LayoutParams ublp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ublp.setMargins(0, dp(8), 0, 0);
        cardLayout.addView(usageBtn, ublp);
        usageBtn.setOnClickListener(view ->
                openSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS, null));

        appSearch = new EditText(this);
        appSearch.setHint("Search app name or package…");
        appSearch.setHintTextColor(MUTED);
        appSearch.setTextColor(TEXT);
        appSearch.setTextSize(14);
        appSearch.setSingleLine(true);
        appSearch.setInputType(InputType.TYPE_CLASS_TEXT);
        appSearch.setBackground(rounded(CARD2, 14, BORDER, 1));
        appSearch.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams aslp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aslp.setMargins(0, dp(10), 0, dp(4));
        cardLayout.addView(appSearch, aslp);
        appSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) {
                appShown = 30;
                renderApps();
            }
            @Override public void afterTextChanged(Editable e) {}
        });

        LinearLayout sortRow = new LinearLayout(this);
        sortRow.setOrientation(LinearLayout.HORIZONTAL);
        sortRow.setPadding(0, dp(6), 0, dp(8));
        String[] sorts = {"Name (A–Z)", "Size (biggest first)"};
        for (int i = 0; i < sorts.length; i++) {
            final int idx = i;
            Button b = chip(sorts[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            sortRow.addView(b, lp);
            appSortButtons.add(b);
            b.setOnClickListener(view -> {
                if (idx == 1 && !hasUsageAccess()) {
                    Toast.makeText(this,
                            "Usage Access permission is needed to sort by size. Allow it with the button above.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                appSort = idx;
                appShown = 30;
                sortAppEntries();
                refreshUsageUi();
                renderApps();
            });
        }
        cardLayout.addView(sortRow);

        appListBox = new LinearLayout(this);
        appListBox.setOrientation(LinearLayout.VERTICAL);
        cardLayout.addView(appListBox);
        appShowMore = ghostButton("Show more", accent);
        LinearLayout.LayoutParams smlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        smlp.setMargins(0, dp(8), 0, 0);
        cardLayout.addView(appShowMore, smlp);
        appShowMore.setOnClickListener(view -> {
            appShown += 30;
            renderApps();
        });
        refreshUsageUi();
        loadApps();
    }

    private boolean hasUsageAccess() {
        try {
            AppOpsManager ops = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
            if (ops == null) return false;
            int mode = ops.checkOpNoThrow("android:get_usage_stats",
                    Process.myUid(), getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    private void refreshUsageUi() {
        if (usageNote == null) return;
        boolean granted = hasUsageAccess();
        if (granted && Build.VERSION.SDK_INT >= 26) {
            usageNote.setText("✓ Usage Access is given — showing every app size. "
                    + "This permission is used only to see sizes.");
            usageBtn.setVisibility(View.GONE);
        } else if (granted) {
            usageNote.setText("Usage Access is given, but on this Android version "
                    + "app sizes cannot be read. Showing the apps list only.");
            usageBtn.setVisibility(View.GONE);
        } else {
            usageNote.setText("Android 'Usage Access' permission is needed to show app sizes. "
                    + "It is only for sizes — your usage is not sent anywhere. "
                    + "Without permission, the apps list still shows, only sizes will not show.");
            usageBtn.setVisibility(View.VISIBLE);
        }
        for (int i = 0; i < appSortButtons.size(); i++) {
            styleChip(appSortButtons.get(i), i == appSort);
        }
    }

    private void sortAppEntries() {
        if (appSort == 1) {
            Collections.sort(appEntries, (a, b) -> {
                if (a.size != b.size) return a.size > b.size ? -1 : 1;
                return a.label.compareToIgnoreCase(b.label);
            });
        } else {
            Collections.sort(appEntries,
                    (a, b) -> a.label.compareToIgnoreCase(b.label));
        }
    }

    private void loadApps() {
        if (appListBox == null) return;
        lastAppsLoadMs = System.currentTimeMillis();
        final int gen = ++appLoadGen;
        if (appEntries.isEmpty()) {
            appListBox.removeAllViews();
            TextView loading = text("Loading apps…", 13, MUTED, false);
            loading.setPadding(dp(2), dp(10), dp(2), dp(4));
            appListBox.addView(loading);
            appShowMore.setVisibility(View.GONE);
        }
        new Thread(() -> {
            List<AppEntry> loaded = new ArrayList<>();
            try {
                PackageManager pm = getPackageManager();
                boolean withSizes = hasUsageAccess() && Build.VERSION.SDK_INT >= 26;
                android.app.usage.StorageStatsManager ssm = withSizes
                        ? (android.app.usage.StorageStatsManager)
                                getSystemService(Context.STORAGE_STATS_SERVICE)
                        : null;
                for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
                    if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
                    if (getPackageName().equals(ai.packageName)) continue;
                    AppEntry e = new AppEntry();
                    e.pkg = ai.packageName;
                    e.label = String.valueOf(pm.getApplicationLabel(ai));
                    e.system = false;
                    if (ssm != null) {
                        try {
                            android.app.usage.StorageStats stats =
                                    ssm.queryStatsForPackage(
                                            android.os.storage.StorageManager.UUID_DEFAULT,
                                            e.pkg, Process.myUserHandle());
                            e.size = stats.getAppBytes() + stats.getDataBytes()
                                    + stats.getCacheBytes();
                        } catch (Exception ignored) {
                            e.size = -1;
                        }
                    }
                    loaded.add(e);
                }
            } catch (Exception ignored) {}
            runOnUiThread(() -> {
                if (gen != appLoadGen) return;
                appEntries.clear();
                appEntries.addAll(loaded);
                appsLoaded = true;
                sortAppEntries();
                refreshUsageUi();
                renderApps();
            });
        }).start();
    }

    private String fmtAppSize(long bytes) {
        if (bytes < 0) return "size unknown";
        double gb = bytes / 1073741824.0;
        if (gb >= 1) return String.format(Locale.US, "%.2f GB", gb);
        double mb = bytes / 1048576.0;
        if (mb >= 10) return String.format(Locale.US, "%.0f MB", mb);
        if (mb >= 1) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
    }

    private void renderApps() {
        if (appListBox == null) return;
        appListBox.removeAllViews();
        String query = appSearch != null
                ? appSearch.getText().toString().trim().toLowerCase(Locale.US) : "";
        List<AppEntry> filtered = new ArrayList<>();
        for (AppEntry e : appEntries) {
            if (query.isEmpty()
                    || e.label.toLowerCase(Locale.US).contains(query)
                    || e.pkg.toLowerCase(Locale.US).contains(query)) {
                filtered.add(e);
            }
        }
        if (filtered.isEmpty()) {
            TextView empty = text(appsLoaded
                    ? "No app matches your search."
                    : "Loading apps…", 13, MUTED, false);
            empty.setPadding(dp(2), dp(10), dp(2), dp(4));
            appListBox.addView(empty);
            appShowMore.setVisibility(View.GONE);
            return;
        }
        int limit = Math.min(appShown, filtered.size());
        for (int i = 0; i < limit; i++) {
            appListBox.addView(appRow(filtered.get(i), i > 0));
        }
        if (filtered.size() > limit) {
            appShowMore.setVisibility(View.VISIBLE);
            appShowMore.setText("Show more (" + (filtered.size() - limit)
                    + " remaining)");
        } else {
            appShowMore.setVisibility(View.GONE);
        }
    }

    private View appRow(final AppEntry e, boolean divider) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        if (divider) {
            View d = new View(this);
            d.setBackgroundColor(BORDER);
            wrap.addView(d, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        ImageView appIv = new ImageView(this);
        loadIconInto(appIv, e.pkg);
        LinearLayout.LayoutParams aivLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        aivLp.setMargins(0, 0, dp(12), 0);
        row.addView(appIv, aivLp);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView label = text(e.label, 14, TEXT, true);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(label);
        TextView sub = text(e.pkg + "  ·  " + fmtAppSize(e.size), 11, MUTED, false);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(sub);
        row.addView(texts, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.setMargins(dp(8), 0, 0, 0);
        row.addView(actions, actionsLp);

        Button protect = new Button(this);
        boolean isProtected = isProtectedPackage(e.pkg);
        protect.setText(isProtected ? "🛡 Protected" : "Protect");
        protect.setTextColor(isProtected ? accent : TEXT);
        protect.setTextSize(12);
        protect.setAllCaps(false);
        protect.setBackground(ghostBg());
        protect.setMinHeight(dp(42));
        protect.setMinimumWidth(0);
        protect.setPadding(dp(12), dp(6), dp(12), dp(6));
        protect.setStateListAnimator(null);
        pressFx(protect);
        actions.addView(protect, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        protect.setOnClickListener(view -> {
            boolean nowProtected = !isProtectedPackage(e.pkg);
            setProtectedPackage(e.pkg, nowProtected);
            protect.setText(nowProtected ? "🛡 Protected" : "Protect");
            protect.setTextColor(nowProtected ? accent : TEXT);
            Toast.makeText(this, nowProtected
                    ? e.label + " is protected — Boost will not close it."
                    : e.label + " is no longer protected.",
                    Toast.LENGTH_SHORT).show();
        });

        Button action = new Button(this);
        action.setText(e.system ? "App Info" : "Uninstall");
        action.setTextColor(e.system ? TEXT : RED);
        action.setTextSize(12);
        action.setAllCaps(false);
        action.setBackground(ghostBg());
        action.setMinHeight(dp(42));
        action.setMinimumWidth(0);
        action.setPadding(dp(12), dp(6), dp(12), dp(6));
        action.setStateListAnimator(null);
        pressFx(action);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.setMargins(0, dp(6), 0, 0);
        actions.addView(action, alp);
        action.setOnClickListener(view -> {
            if (e.system) {
                openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + e.pkg));
            } else {
                try {
                    startActivity(new Intent(Intent.ACTION_DELETE,
                            Uri.parse("package:" + e.pkg)));
                } catch (Exception ex) {
                    openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + e.pkg));
                }
            }
        });
        wrap.addView(row);
        return wrap;
    }

    // ---------- GameBoost pages: Monitor / History / Games ----------

    private void buildMonitorPage(LinearLayout root) {
        LinearLayout c = card(root);
        sectionTitle(c, "Device Monitor",
                "Live readings from Android. Tap Refresh for the latest values.");
        String[][] rows = {
                {"battery", "Battery"}, {"temp", "Temperature"},
                {"voltage", "Voltage"}, {"health", "Battery health"},
                {"model", "Model"}, {"android", "Android"},
                {"cpu", "CPU cores"}, {"ram", "RAM free / total"},
                {"storage", "Storage free / total"},
                {"display", "Display"}, {"hz", "Refresh rate"},
                {"network", "Network"}};
        monitorVals.clear();
        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(9), 0, dp(9));
            TextView l = text(r[1], 13, MUTED, false);
            TextView v = text("—", 13, TEXT, true);
            v.setGravity(Gravity.END);
            row.addView(l, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(v, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            c.addView(row);
            monitorVals.put(r[0], v);
        }
        Button refresh = ghostButton("⟳  Refresh monitor", accent);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        rlp.setMargins(0, dp(10), 0, 0);
        c.addView(refresh, rlp);
        refresh.setOnClickListener(view -> refreshDevice(true));
    }

    private void setMonitor(String key, String value) {
        TextView v = monitorVals.get(key);
        if (v != null) v.setText(value);
    }

    private void updateMonitorValues(ActivityManager.MemoryInfo mi,
                                     long freeStorage, long totalStorage,
                                     boolean force) {
        if (monitorVals.isEmpty()) return;
        // Monitor throttle by device mode (v16: Low 8s, Mid 6s,
        // High 4s), so monitoring itself never adds lag.
        long nowMs = System.currentTimeMillis();
        long minGap = effectiveMode == DeviceMode.LOW ? 8000
                : effectiveMode == DeviceMode.MID ? 6000 : 4000;
        if (!force && minGap > 0 && lastMonitorUpdateMs > 0
                && nowMs - lastMonitorUpdateMs < minGap) return;
        lastMonitorUpdateMs = nowMs;
        Intent batt = registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (batt != null) {
            int level = batt.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = batt.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int pct = scale > 0 ? Math.round(level * 100f / scale) : level;
            int status = batt.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
            setMonitor("battery", pct + "%" + (charging ? " (charging)" : ""));
            setMonitor("temp", String.format(Locale.US, "%.1f°C",
                    batt.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0));
            setMonitor("voltage", String.format(Locale.US, "%.2f V",
                    batt.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000f));
            int health = batt.getIntExtra(BatteryManager.EXTRA_HEALTH, 0);
            setMonitor("health",
                    health == BatteryManager.BATTERY_HEALTH_GOOD ? "Good"
                    : health == BatteryManager.BATTERY_HEALTH_OVERHEAT ? "Overheating"
                    : "Unknown");
        }
        setMonitor("model", Build.MANUFACTURER + " " + Build.MODEL);
        setMonitor("android", Build.VERSION.RELEASE + " (SDK "
                + Build.VERSION.SDK_INT + ")");
        setMonitor("cpu", String.valueOf(
                Runtime.getRuntime().availableProcessors()));
        setMonitor("ram", fmtBytes(mi.availMem) + " / " + fmtBytes(mi.totalMem));
        setMonitor("storage", fmtBytes(freeStorage) + " / "
                + fmtBytes(totalStorage));
        DisplayMetrics dm = getResources().getDisplayMetrics();
        setMonitor("display", dm.widthPixels + " × " + dm.heightPixels
                + " • " + dm.densityDpi + " dpi");
        try {
            WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            Display d = wm != null ? wm.getDefaultDisplay() : null;
            if (d != null) {
                java.util.TreeSet<Integer> rates = new java.util.TreeSet<>();
                for (Display.Mode m : d.getSupportedModes())
                    rates.add(Math.round(m.getRefreshRate()));
                StringBuilder sb = new StringBuilder();
                for (int r : rates) {
                    if (sb.length() > 0) sb.append(" / ");
                    sb.append(r);
                }
                setMonitor("hz", String.format(Locale.US, "%.0f Hz (supports %s)",
                        d.getRefreshRate(), sb.toString()));
            }
        } catch (Exception ignored) {}
        setMonitor("network", networkType());
    }

    private String networkType() {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return "Unknown";
            Network n = cm.getActiveNetwork();
            if (n == null) return "No connection";
            NetworkCapabilities cap = cm.getNetworkCapabilities(n);
            if (cap == null) return "Connected";
            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "Wi-Fi";
            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
                return "Mobile data";
            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
                return "Ethernet";
            return "Connected";
        } catch (Exception e) {
            return "Unknown";
        }
    }

    private void buildHistoryPage(LinearLayout root) {
        LinearLayout c = card(root);
        sectionTitle(c, "Boost history",
                "Every boost is recorded automatically on this device.");
        historyListBox = new LinearLayout(this);
        historyListBox.setOrientation(LinearLayout.VERTICAL);
        c.addView(historyListBox);
        Button boost = ghostButton("Boost now", accent);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        blp.setMargins(0, dp(12), 0, 0);
        c.addView(boost, blp);
        boost.setOnClickListener(view -> runOptimize());
        Button clear = ghostButton("Clear history", TEXT);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        clp.setMargins(0, dp(8), 0, 0);
        c.addView(clear, clp);
        clear.setOnClickListener(view -> {
            prefs.edit().remove("boost_history").apply();
            renderHistory();
            Toast.makeText(this, "History cleared", Toast.LENGTH_SHORT).show();
        });
        renderHistory();
    }

    private void renderHistory() {
        if (historyListBox == null) return;
        historyListBox.removeAllViews();
        String raw = prefs.getString("boost_history", "");
        if (raw.isEmpty()) {
            TextView t = text("No boosts yet. Tap Boost now and your "
                    + "result will appear here.", 14, MUTED, false);
            t.setPadding(0, dp(10), 0, dp(4));
            historyListBox.addView(t);
            return;
        }
        for (String e : raw.split("\n")) {
            TextView t = text("⚡  " + e, 13, TEXT, false);
            t.setPadding(0, dp(10), 0, dp(10));
            historyListBox.addView(t);
            View div = new View(this);
            div.setBackgroundColor(BORDER);
            historyListBox.addView(div, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        }
    }

    private void recordBoostHistory(long before, long after, long diff, int closed,
                                    boolean priority) {
        String when = new SimpleDateFormat("dd MMM, HH:mm",
                Locale.getDefault()).format(new Date());
        String entry = when + (priority ? " • Game Priority" : " • RAM+CPU Boost") + " • Freed " + fmtBytes(Math.max(0, diff))
                + " • " + closed + " apps closed • Free RAM "
                + fmtBytes(before) + " → " + fmtBytes(after);
        String old = prefs.getString("boost_history", "");
        String joined = entry + (old.isEmpty() ? "" : "\n" + old);
        String[] parts = joined.split("\n");
        if (parts.length > 50) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 50; i++) {
                if (i > 0) sb.append("\n");
                sb.append(parts[i]);
            }
            joined = sb.toString();
        }
        prefs.edit().putString("boost_history", joined).apply();
        runOnUiThread(this::renderHistory);
    }

    private void buildGamesCard(LinearLayout root) {
        LinearLayout c = card(root);
        sectionTitle(c, "Games",
                "Free Fire is pinned first and launches with Game Priority (when the Home toggle is ON). Tap to launch, long-press for app info.");
        gameSearch = new EditText(this);
        gameSearch.setHint("Search games and apps…");
        gameSearch.setHintTextColor(MUTED);
        gameSearch.setTextColor(TEXT);
        gameSearch.setTextSize(14);
        gameSearch.setSingleLine(true);
        gameSearch.setInputType(InputType.TYPE_CLASS_TEXT);
        gameSearch.setBackground(rounded(CARD2, 14, BORDER, 1));
        gameSearch.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, dp(10), 0, dp(4));
        c.addView(gameSearch, slp);
        gameSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int d) {
                gameShown = pageSize();
                renderGames();
            }
            @Override public void afterTextChanged(Editable e) {}
        });
        gameListBox = new LinearLayout(this);
        gameListBox.setOrientation(LinearLayout.VERTICAL);
        c.addView(gameListBox);
        gameShowMore = ghostButton("Show more", accent);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        mlp.setMargins(0, dp(8), 0, 0);
        c.addView(gameShowMore, mlp);
        gameShowMore.setOnClickListener(view -> {
            gameShown += pageSize();
            renderGames();
        });
        if (!gamesLoaded) {
            TextView loading = text("Loading your apps…", 13, MUTED, false);
            loading.setPadding(0, dp(10), 0, dp(4));
            gameListBox.addView(loading);
            new Thread(() -> {
                loadGameEntries();
                runOnUiThread(this::renderGames);
            }).start();
        } else {
            renderGames();
        }
    }

    private void loadGameEntries() {
        PackageManager pm = getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> infos = pm.queryIntentActivities(launcher, 0);
        Map<String, AppEntry> byPkg = new HashMap<>();
        for (ResolveInfo ri : infos) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || byPkg.containsKey(pkg)) continue;
            AppEntry e = new AppEntry();
            e.pkg = pkg;
            e.label = String.valueOf(ri.loadLabel(pm));
            for (String ff : FF_PACKAGES) if (ff.equals(pkg)) e.freeFire = true;
            byPkg.put(pkg, e);
        }
        List<AppEntry> apps = new ArrayList<>(byPkg.values());
        Collections.sort(apps, (a, b) -> {
            if (a.freeFire != b.freeFire) return a.freeFire ? -1 : 1;
            return a.label.compareToIgnoreCase(b.label);
        });
        gameEntries.clear();
        gameEntries.addAll(apps);
        gamesLoaded = true;
    }

    private void renderGames() {
        if (gameListBox == null) return;
        gameListBox.removeAllViews();
        if (!gamesLoaded) return;
        String q = gameSearch == null ? ""
                : gameSearch.getText().toString().trim().toLowerCase(Locale.US);
        List<AppEntry> filtered = new ArrayList<>();
        for (AppEntry e : gameEntries) {
            if (q.isEmpty() || e.label.toLowerCase(Locale.US).contains(q)
                    || e.pkg.toLowerCase(Locale.US).contains(q)) {
                filtered.add(e);
            }
        }
        if (filtered.isEmpty()) {
            TextView t = text("No apps match your search.", 13, MUTED, false);
            t.setPadding(0, dp(10), 0, dp(4));
            gameListBox.addView(t);
            gameShowMore.setVisibility(View.GONE);
            return;
        }
        int shown = Math.min(gameShown, filtered.size());
        for (int i = 0; i < shown; i++) {
            final AppEntry e = filtered.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(rounded(e.freeFire ? CARD2 : CARD, 16,
                    e.freeFire ? accent : BORDER, 1));
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.setMargins(0, dp(4), 0, dp(4));
            ImageView iv = new ImageView(this);
            loadIconInto(iv, e.pkg);
            row.addView(iv, new LinearLayout.LayoutParams(dp(44), dp(44)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(dp(12), 0, dp(8), 0);
            texts.addView(text(e.label + (e.freeFire ? "  🔥" : ""), 15, TEXT, true));
            texts.addView(text(e.pkg, 11, MUTED, false));
            row.addView(texts, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(text(e.freeFire && gamePriorityEnabled() ? "PRIORITY  ›" : "OPEN  ›", 12, accent, true));
            pressFx(row);
            row.setOnClickListener(view -> {
                if (e.freeFire && gamePriorityEnabled()) {
                    selectTab(0); // show the Game Priority log/result on Home
                    runGamePriorityLaunch();
                    return;
                }
                Intent launch = getPackageManager()
                        .getLaunchIntentForPackage(e.pkg);
                if (launch != null) startActivity(launch);
                else Toast.makeText(this, "Could not open this app",
                        Toast.LENGTH_SHORT).show();
            });
            row.setOnLongClickListener(view -> {
                openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + e.pkg));
                return true;
            });
            gameListBox.addView(row, rp);
        }
        gameShowMore.setVisibility(
                filtered.size() > shown ? View.VISIBLE : View.GONE);
        if (filtered.size() > shown) {
            gameShowMore.setText("Show more (" + (filtered.size() - shown) + " left)");
        }
    }

    // ---------- Icon loading (own Glide-style cache) ----------

    /** Show pkg's icon in iv: cache hit is instant; otherwise a placeholder
     *  shows while the icon decodes on a background thread. The view tag
     *  guards against stale results when rows are rebuilt/recycled. */
    private void loadIconInto(final ImageView iv, final String pkg) {
        iv.setTag(pkg);
        Bitmap cached = ICON_CACHE.get(pkg);
        if (cached != null) {
            iv.setImageBitmap(cached);
            return;
        }
        iv.setImageDrawable(rounded(CARD2, 12, BORDER, 1)); // placeholder
        synchronized (ICON_WAITERS) {
            List<WeakReference<ImageView>> waiters = ICON_WAITERS.get(pkg);
            if (waiters != null) {           // load already in flight: join it
                waiters.add(new WeakReference<>(iv));
                return;
            }
            waiters = new ArrayList<>();
            waiters.add(new WeakReference<>(iv));
            ICON_WAITERS.put(pkg, waiters);
        }
        final int targetPx = dp(48);
        final PackageManager pm = getPackageManager();
        ICON_EXECUTOR.execute(() -> {
            Bitmap bmp = null;
            try {
                Drawable d = pm.getApplicationIcon(pkg);
                bmp = drawableToBitmap(d, targetPx);
            } catch (Exception ignored) {
                // Icon unavailable: placeholder stays.
            }
            if (bmp != null) ICON_CACHE.put(pkg, bmp);
            final Bitmap result = bmp;
            MAIN_HANDLER.post(() -> {
                List<WeakReference<ImageView>> waiters;
                synchronized (ICON_WAITERS) {
                    waiters = ICON_WAITERS.remove(pkg);
                }
                if (result == null || waiters == null) return;
                for (WeakReference<ImageView> ref : waiters) {
                    ImageView target = ref.get();
                    if (target != null && pkg.equals(target.getTag())) {
                        target.setImageBitmap(result);
                    }
                }
            });
        });
    }

    private Bitmap drawableToBitmap(Drawable d, int targetPx) {
        if (d instanceof BitmapDrawable) {
            Bitmap src = ((BitmapDrawable) d).getBitmap();
            if (src != null) {
                if (src.getWidth() <= targetPx && src.getHeight() <= targetPx) return src;
                return Bitmap.createScaledBitmap(src, targetPx, targetPx, true);
            }
        }
        Bitmap bmp = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        d.setBounds(0, 0, targetPx, targetPx);
        d.draw(canvas);
        return bmp;
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_RUNNING_LOW) ICON_CACHE.trimToSize(ICON_CACHE.maxSize() / 2);
        if (level >= TRIM_MEMORY_COMPLETE) ICON_CACHE.evictAll();
    }

    // ---------- Open Source Licenses page ----------

    private void showLicenses() {
        licensesOpen = true;
        ScrollView[] scrolls = {homeScroll, hudScroll, monitorScroll,
                historyScroll, appsScroll, toolsScroll};
        for (ScrollView sc : scrolls) if (sc != null) sc.setVisibility(View.GONE);
        licensesScroll.setVisibility(View.VISIBLE);
        licensesScroll.scrollTo(0, 0);
        if (effectiveMode == DeviceMode.LOW) {
            licensesScroll.setAlpha(1f);
        } else {
            licensesScroll.setAlpha(0f);
            licensesScroll.animate().alpha(1f).setDuration(120).start();
        }
    }

    @Override
    public void onBackPressed() {
        if (licensesOpen) {
            selectTab(5); // back to Settings, bottom nav stays in sync
            return;
        }
        super.onBackPressed();
    }

    private void buildLicensesPage(LinearLayout root) {
        LinearLayout c = card(root);
        sectionTitle(c, "Open Source Licenses", "Heaven Society 2.0");
        Button back = ghostButton("‹  Back to Settings", accent);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.setMargins(0, dp(12), 0, dp(4));
        c.addView(back, blp);
        back.setOnClickListener(view -> selectTab(5));

        String body =
                "About this app\n"
                + "Heaven Society Free Fire Booster 2.0 is written in Java code for this "
                + "project and built with the Android SDK. No third-party "
                + "libraries are bundled in this version. In particular, the "
                + "Glide image loading library (com.github.bumptech.glide) is "
                + "NOT included: the fast, cached app-icon loading in the Games, "
                + "App Manager and Bloatware lists is implemented in this app's "
                + "own code (an in-memory icon cache with background loading), "
                + "so no Glide, DiskLruCache or GIF decoder/encoder license "
                + "notices apply to this build. If a third-party library is "
                + "added in a future version, its name and license will be "
                + "listed on this page.\n\n"
                + "Android SDK / Android Open Source Project\n"
                + "Parts of the Android platform this app is built against are "
                + "licensed under the Apache License, Version 2.0.\n\n"
                + "Apache License 2.0 — summary\n"
                + "You may use, reproduce, modify and distribute the licensed "
                + "work, in source or object form, provided that you:\n"
                + "• give recipients a copy of the Apache License 2.0;\n"
                + "• mark files you changed with a notice saying you changed them;\n"
                + "• keep copyright, patent, trademark and attribution notices;\n"
                + "• include readable attribution notices from any NOTICE file "
                + "that came with the work.\n"
                + "The license also grants patent rights from contributors, "
                + "does not grant trademark rights, and provides the work "
                + "\"AS IS\", without warranties of any kind. Contributors are "
                + "not liable for damages arising from use of the work.\n\n"
                + "Full license text:\n"
                + "http://www.apache.org/licenses/LICENSE-2.0\n\n"
                + "This page is a summary for convenience and does not replace "
                + "the full license text at the link above.";
        TextView t = text(body, 13, MUTED, false);
        t.setPadding(dp(2), dp(10), dp(2), dp(6));
        t.setTextIsSelectable(true);
        c.addView(t);
    }

}
