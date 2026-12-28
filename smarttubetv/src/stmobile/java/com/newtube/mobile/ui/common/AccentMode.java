package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.tabs.TabLayout;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.playback.PlayerTimeBar;

/**
 * Appearance accent: five presets only (Red, Purple, Blue, Green, White), persisted in
 * SharedPreferences and applied to the few surfaces that read as accented chrome.
 */
public final class AccentMode {
    public static final int RED = 0;
    public static final int PURPLE = 1;
    public static final int BLUE = 2;
    public static final int GREEN = 3;
    public static final int WHITE = 4;

    private static final String PREFS = "newtube_appearance";
    private static final String KEY_ACCENT = "accent";
    private static final String KEY_AMBIENT = "ambient_glow";
    private static final String KEY_LIQUID_GLASS = "liquid_glass_player";
    private static final String KEY_COMPACT_FEED = "compact_feed_grid";

    private static volatile int sAccent = RED;
    private static volatile boolean sAmbientGlow = true;
    private static volatile boolean sLiquidGlassPlayer = true;
    private static volatile boolean sCompactFeedGrid;
    private static volatile boolean sReady;

    private AccentMode() {
    }

    public static void init(@NonNull Context context) {
        SharedPreferences prefs = prefs(context);
        sAccent = sanitize(prefs.getInt(KEY_ACCENT, RED));
        sAmbientGlow = prefs.getBoolean(KEY_AMBIENT, true);
        sLiquidGlassPlayer = prefs.getBoolean(KEY_LIQUID_GLASS, true);
        sCompactFeedGrid = prefs.getBoolean(KEY_COMPACT_FEED, false);
        sReady = true;
    }

    public static int get() {
        return sAccent;
    }

    public static void set(@NonNull Context context, int accent) {
        ensure(context);
        accent = sanitize(accent);
        if (accent == sAccent) {
            return;
        }
        sAccent = accent;
        prefs(context).edit().putInt(KEY_ACCENT, accent).apply();
        if (context instanceof Activity) {
            apply((Activity) context);
        }
    }

    public static boolean isAmbientGlowEnabled() {
        return sAmbientGlow;
    }

    public static void setAmbientGlowEnabled(@NonNull Context context, boolean on) {
        ensure(context);
        if (on == sAmbientGlow) {
            return;
        }
        sAmbientGlow = on;
        prefs(context).edit().putBoolean(KEY_AMBIENT, on).apply();
        if (context instanceof Activity) {
            Activity activity = (Activity) context;
            View glow = activity.findViewById(R.id.mobile_player_ambient_glow);
            if (glow instanceof com.newtube.mobile.ui.playback.AmbientGlowView) {
                ((com.newtube.mobile.ui.playback.AmbientGlowView) glow).setGlowEnabled(on);
            }
            View scroll = activity.findViewById(R.id.mobile_watch_scroll);
            if (scroll != null && scroll.getBackground() != null) {
                scroll.getBackground().mutate().setAlpha(on ? 0 : 255);
            }
        }
    }

    public static boolean isLiquidGlassPlayerEnabled() {
        return sLiquidGlassPlayer;
    }

    public static void setLiquidGlassPlayerEnabled(@NonNull Context context, boolean on) {
        ensure(context);
        if (on == sLiquidGlassPlayer) {
            return;
        }
        sLiquidGlassPlayer = on;
        prefs(context).edit().putBoolean(KEY_LIQUID_GLASS, on).apply();
        if (context instanceof Activity) {
            LiquidGlass.applyPlayerOverlay((Activity) context);
        }
    }

    public static boolean isCompactFeedGridEnabled() {
        return sCompactFeedGrid;
    }

    public static void setCompactFeedGridEnabled(@NonNull Context context, boolean on) {
        ensure(context);
        if (on == sCompactFeedGrid) {
            return;
        }
        sCompactFeedGrid = on;
        prefs(context).edit().putBoolean(KEY_COMPACT_FEED, on).apply();
    }

    /** The preset colour itself, including White as #FFFFFF. */
    public static int color() {
        switch (sAccent) {
            case PURPLE:
                return 0xFF8B5CF6;
            case BLUE:
                return 0xFF2F80ED;
            case GREEN:
                return 0xFF22C55E;
            case WHITE:
                return 0xFFFFFFFF;
            case RED:
            default:
                return 0xFFFF0033;
        }
    }

    /**
     * Accent used on a page or sheet. White stays white on the dark side; on the light side it
     * becomes the page ink so icons and labels stay crisp on pale glass.
     */
    public static int colorOnPage(@NonNull Context context) {
        if (sAccent == WHITE && !isNight(context)) {
            return ContextCompat.getColor(context, R.color.mobile_color_on_surface);
        }
        return color();
    }

    /** Player chrome is always dark, so White stays white over the video. */
    public static int colorOnPlayer() {
        return color();
    }

    public static int bufferedOnPlayer() {
        int accent = colorOnPlayer();
        return Color.argb(0x80, Color.red(accent), Color.green(accent), Color.blue(accent));
    }

    public static int label(@NonNull Context context) {
        switch (sAccent) {
            case PURPLE:
                return R.string.mobile_settings_accent_purple;
            case BLUE:
                return R.string.mobile_settings_accent_blue;
            case GREEN:
                return R.string.mobile_settings_accent_green;
            case WHITE:
                return R.string.mobile_settings_accent_white;
            case RED:
            default:
                return R.string.mobile_settings_accent_red;
        }
    }

    /** Tint the accented chrome on a live screen. Safe to call more than once. */
    public static void apply(@NonNull Activity activity) {
        ensure(activity);
        View root = activity.findViewById(android.R.id.content);
        if (root == null) {
            return;
        }
        int pageAccent = colorOnPage(activity);
        int playerAccent = colorOnPlayer();
        applyTree(root, activity, pageAccent, playerAccent);
        LiquidGlass.refreshAccent(activity);
    }

    private static void applyTree(View view, Context context, int pageAccent, int playerAccent) {
        if (view instanceof BottomNavigationView) {
            tintBottomNav((BottomNavigationView) view, context, pageAccent);
        } else if (view instanceof TabLayout) {
            TabLayout tabs = (TabLayout) view;
            tabs.setSelectedTabIndicatorColor(pageAccent);
            tabs.setTabTextColors(
                    ContextCompat.getColor(context, R.color.mobile_color_on_surface_secondary),
                    pageAccent);
        } else if (view instanceof PlayerTimeBar) {
            ((PlayerTimeBar) view).setAccentColors(playerAccent, bufferedOnPlayer());
        } else if (view instanceof SwitchMaterial) {
            tintSwitch((SwitchMaterial) view, pageAccent);
        } else if (view instanceof ProgressBar) {
            tintProgress((ProgressBar) view, context, pageAccent, playerAccent);
        } else if (view instanceof MaterialButton) {
            tintPrimaryButton((MaterialButton) view, context, pageAccent, playerAccent);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyTree(group.getChildAt(i), context, pageAccent, playerAccent);
            }
        }
    }

    private static void tintBottomNav(BottomNavigationView nav, Context context, int accent) {
        int idle = ContextCompat.getColor(context, R.color.mobile_color_on_surface);
        int[][] states = new int[][] {
                new int[] {android.R.attr.state_checked},
                new int[] {}
        };
        ColorStateList tint = new ColorStateList(states, new int[] {accent, idle});
        nav.setItemIconTintList(tint);
        nav.setItemTextColor(tint);
        nav.setItemActiveIndicatorEnabled(true);
        nav.setItemActiveIndicatorColor(ColorStateList.valueOf(Color.argb(0x33,
                Color.red(accent), Color.green(accent), Color.blue(accent))));
    }

    private static void tintSwitch(SwitchMaterial toggle, int accent) {
        int[][] states = new int[][] {
                new int[] {android.R.attr.state_checked},
                new int[] {}
        };
        toggle.setThumbTintList(new ColorStateList(states, new int[] {accent, 0xFFBDBDBD}));
        toggle.setTrackTintList(new ColorStateList(states, new int[] {
                Color.argb(0x80, Color.red(accent), Color.green(accent), Color.blue(accent)),
                0xFF757575
        }));
    }

    private static void tintPrimaryButton(MaterialButton button, Context context, int pageAccent, int playerAccent) {
        int id = button.getId();
        boolean subscribe = id == R.id.mobile_watch_subscribe;
        if (subscribe) {
            CharSequence label = button.getText();
            if (label != null && label.toString().equals(context.getString(R.string.mobile_watch_subscribed))) {
                return; // subscribed stays the quiet grey pill
            }
        }
        if (id != R.id.mobile_error_action
                && id != R.id.mobile_watch_subscribe
                && id != R.id.mobile_signin_retry_button
                && id != R.id.mobile_signin_open_button
                && id != R.id.mobile_signin_reopen_button
                && id != R.id.mobile_channel_uploads_play_all) {
            return;
        }
        int fill = id == R.id.mobile_watch_subscribe ? playerAccent : pageAccent;
        button.setBackgroundTintList(ColorStateList.valueOf(fill));
        button.setTextColor(onAccent(fill));
    }

    /** Dark ink on a pale accent (White, light Green); white ink otherwise. */
    static int onAccent(int accent) {
        int r = Color.red(accent);
        int g = Color.green(accent);
        int b = Color.blue(accent);
        double luma = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
        return luma > 0.55 ? 0xFF0F0F0F : 0xFFFFFFFF;
    }

    private static void tintProgress(ProgressBar bar, Context context, int pageAccent, int playerAccent) {
        int id = bar.getId();
        if (id == R.id.mobile_mini_progress || id == R.id.mobile_player_progress) {
            bar.setProgressTintList(ColorStateList.valueOf(playerAccent));
            bar.setIndeterminateTintList(ColorStateList.valueOf(playerAccent));
            return;
        }
        if (id == R.id.video_watch_progress || id == R.id.related_watch_progress) {
            bar.setProgressTintList(ColorStateList.valueOf(pageAccent));
        }
    }

    static int sanitize(int accent) {
        return accent >= RED && accent <= WHITE ? accent : RED;
    }

    static boolean isNight(@NonNull Context context) {
        int night = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    private static void ensure(Context context) {
        if (!sReady) {
            init(context.getApplicationContext());
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
