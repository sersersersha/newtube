package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Frosted / liquid-glass chrome for the phone UI. API 31+ blurs a snapshot of the content behind
 * a surface with {@link RenderEffect}; older APIs keep a translucent tinted fill so the same
 * layouts still render. Layout, IDs and touch targets stay as they were.
 */
public final class LiquidGlass {
    private static final float BLUR_RADIUS = 28f;
    private static final int SNAPSHOT_SCALE = 8;
    private static final int TAG_INSTALLED = R.id.liquid_glass_installed;

    private LiquidGlass() {
    }

    public static void install(@NonNull Activity activity) {
        View content = activity.findViewById(android.R.id.content);
        if (content != null && Boolean.TRUE.equals(content.getTag(TAG_INSTALLED))) {
            refreshAccent(activity);
            return;
        }
        applyKnown(activity);
        refreshAccent(activity);
        if (content != null) {
            content.setTag(TAG_INSTALLED, Boolean.TRUE);
        }
    }

    public static void refreshAccent(@NonNull Activity activity) {
        int stroke = hairline(activity);
        tintStroke(activity.findViewById(R.id.mobile_bottom_nav), stroke);
        tintStroke(activity.findViewById(R.id.mobile_top_bar_glass), stroke);
        tintStroke(activity.findViewById(R.id.mobile_title_bar), stroke);
        View mini = activity.findViewById(R.id.mobile_mini_player);
        if (mini instanceof MaterialCardView) {
            ((MaterialCardView) mini).setStrokeColor(stroke);
            ((MaterialCardView) mini).setStrokeWidth(dp(mini, 1));
        }
    }

    private static void applyKnown(@NonNull Activity activity) {
        View topGlass = activity.findViewById(R.id.mobile_top_bar_glass);
        if (topGlass != null) {
            glassBar(topGlass, false);
        } else {
            glassBar(activity.findViewById(R.id.mobile_title_bar), false);
        }
        glassBar(activity.findViewById(R.id.mobile_bottom_nav), true);
        glassBar(activity.findViewById(R.id.mobile_search_toolbar), false);
        glassBar(activity.findViewById(R.id.mobile_channel_toolbar), false);
        glassBar(activity.findViewById(R.id.mobile_channel_tabs), false);
        glassBar(activity.findViewById(R.id.mobile_channel_uploads_toolbar), false);
        glassBar(activity.findViewById(R.id.mobile_signin_toolbar), false);
        glassBar(activity.findViewById(R.id.mobile_dialog_toolbar), false);
        glassSheet(activity.findViewById(R.id.mobile_dialog_content));
        glassBar(activity.findViewById(R.id.comments_header), false);
        glassMini(activity.findViewById(R.id.mobile_mini_player));
        glassPlayerChrome(activity.findViewById(R.id.mobile_player_options));
        glassPlayerChrome(activity.findViewById(R.id.mobile_player_transport));
        glassPlayerChrome(activity.findViewById(R.id.mobile_player_bottom_row));
        keepRippleWithGlass(activity.findViewById(R.id.mobile_player_play_pause));
        glassControl(activity.findViewById(R.id.mobile_player_top_pill));
        glassControl(activity.findViewById(R.id.mobile_player_level_pill));
        glassControl(activity.findViewById(R.id.mobile_player_scrub_chapter));

        View settingsRoot = activity.findViewById(R.id.settings_container);
        if (settingsRoot instanceof ViewGroup) {
            glassSettingsBars((ViewGroup) settingsRoot);
        }
    }

    private static void glassSettingsBars(ViewGroup root) {
        for (int i = 0; i < root.getChildCount(); i++) {
            View child = root.getChildAt(i);
            if (child instanceof ViewGroup) {
                ViewGroup page = (ViewGroup) child;
                if (page.getChildCount() > 0) {
                    glassBar(page.getChildAt(0), false);
                }
            }
        }
        root.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
            @Override
            public void onChildViewAdded(View parent, View child) {
                if (child instanceof ViewGroup && ((ViewGroup) child).getChildCount() > 0) {
                    glassBar(((ViewGroup) child).getChildAt(0), false);
                }
            }

            @Override
            public void onChildViewRemoved(View parent, View child) {
            }
        });
    }

    public static void glassBar(@Nullable View bar, boolean bottom) {
        if (bar == null) {
            return;
        }
        bar.setBackground(barDrawable(bar, bottom, null));
        bar.setElevation(dp(bar, 8));
        attachBlur(bar, bottom);
    }

    public static void glassSheet(@Nullable View sheet) {
        if (sheet == null) {
            return;
        }
        sheet.setBackground(sheetDrawable(sheet, null));
        sheet.setElevation(dp(sheet, 12));
        attachBlur(sheet, false);
        if (Build.VERSION.SDK_INT >= 31 && sheet.getContext() instanceof Activity) {
            try {
                ((Activity) sheet.getContext()).getWindow().setBackgroundBlurRadius(48);
            } catch (RuntimeException ignored) {
                // Some OEM windows reject blur; the translucent fill still draws.
            }
        }
    }

    public static void glassMini(@Nullable View card) {
        if (!(card instanceof MaterialCardView)) {
            return;
        }
        MaterialCardView mini = (MaterialCardView) card;
        mini.setCardElevation(dp(card, 10));
        mini.setRadius(dp(card, 16));
        mini.setStrokeWidth(dp(card, 1));
        mini.setStrokeColor(hairline(card.getContext()));
        com.newtube.mobile.ui.playback.AmbientGlow.applyMiniStroke(mini);
    }

    public static void glassPlayerChrome(@Nullable View chrome) {
        if (chrome == null) {
            return;
        }
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(ContextCompat.getColor(chrome.getContext(), R.color.mobile_glass_player));
        fill.setCornerRadius(dp(chrome, 22));
        fill.setStroke(dp(chrome, 1), 0x66FFFFFF);
        chrome.setBackground(fill);
        chrome.setElevation(dp(chrome, 6));
        attachBlur(chrome, false);
    }

    public static void glassControl(@Nullable View control) {
        if (control == null) {
            return;
        }
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(ContextCompat.getColor(control.getContext(), R.color.mobile_glass_player));
        fill.setCornerRadius(dp(control, 100));
        fill.setStroke(dp(control, 1), 0x66FFFFFF);
        control.setBackground(fill);
        attachBlur(control, false);
    }

    private static void keepRippleWithGlass(@Nullable View control) {
        if (control == null) {
            return;
        }
        GradientDrawable ring = new GradientDrawable();
        ring.setColor(Color.TRANSPARENT);
        ring.setShape(GradientDrawable.OVAL);
        ring.setStroke(dp(control, 1), 0x66FFFFFF);
        control.setForeground(ring);
    }

    private static Drawable barDrawable(View bar, boolean bottom, @Nullable Bitmap blurred) {
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(ContextCompat.getColor(bar.getContext(), R.color.mobile_glass_bar));
        fill.setStroke(dp(bar, 1), hairline(bar.getContext()));
        if (bottom) {
            fill.setCornerRadii(new float[] {
                    dp(bar, 18), dp(bar, 18),
                    dp(bar, 18), dp(bar, 18),
                    0, 0, 0, 0
            });
        }
        if (blurred == null) {
            return fill;
        }
        return new LayerDrawable(new Drawable[] {new BitmapFillDrawable(blurred), fill});
    }

    private static Drawable sheetDrawable(View sheet, @Nullable Bitmap blurred) {
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(ContextCompat.getColor(sheet.getContext(), R.color.mobile_glass_sheet));
        fill.setCornerRadii(new float[] {
                dp(sheet, 20), dp(sheet, 20),
                dp(sheet, 20), dp(sheet, 20),
                0, 0, 0, 0
        });
        fill.setStroke(dp(sheet, 1), hairline(sheet.getContext()));
        if (blurred == null) {
            return fill;
        }
        return new LayerDrawable(new Drawable[] {new BitmapFillDrawable(blurred), fill});
    }

    private static void attachBlur(@NonNull View host, boolean bottomBar) {
        if (Build.VERSION.SDK_INT < 31) {
            return;
        }
        host.post(() -> {
            try {
                captureBlur(host, bottomBar);
            } catch (RuntimeException ignored) {
                // Frost is decorative. A snapshot failure must leave the translucent fill.
            }
        });
    }

    private static void captureBlur(@NonNull View host, boolean bottomBar) {
        if (Build.VERSION.SDK_INT < 31 || host.getWidth() <= 0 || host.getHeight() <= 0) {
            return;
        }
        View root = host.getRootView();
        if (root.getWidth() <= 0 || root.getHeight() <= 0) {
            return;
        }
        int snapW = Math.max(1, root.getWidth() / SNAPSHOT_SCALE);
        int snapH = Math.max(1, root.getHeight() / SNAPSHOT_SCALE);
        Bitmap snapshot;
        try {
            snapshot = Bitmap.createBitmap(snapW, snapH, Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError e) {
            return;
        }
        int oldVisibility = host.getVisibility();
        host.setVisibility(View.INVISIBLE);
        Canvas canvas = new Canvas(snapshot);
        canvas.scale(1f / SNAPSHOT_SCALE, 1f / SNAPSHOT_SCALE);
        try {
            root.draw(canvas);
        } catch (RuntimeException ignored) {
            snapshot.recycle();
            return;
        } finally {
            host.setVisibility(oldVisibility);
        }

        int[] loc = new int[2];
        host.getLocationOnScreen(loc);
        int[] rootLoc = new int[2];
        root.getLocationOnScreen(rootLoc);
        int left = Math.max(0, (loc[0] - rootLoc[0]) / SNAPSHOT_SCALE);
        int top = Math.max(0, (loc[1] - rootLoc[1]) / SNAPSHOT_SCALE);
        int width = Math.max(1, Math.min(snapW - left, host.getWidth() / SNAPSHOT_SCALE));
        int height = Math.max(1, Math.min(snapH - top, host.getHeight() / SNAPSHOT_SCALE));
        Bitmap crop;
        try {
            crop = Bitmap.createBitmap(snapshot, left, top, width, height);
        } catch (RuntimeException e) {
            snapshot.recycle();
            return;
        }
        snapshot.recycle();
        Bitmap blurred = blurWithRenderEffect(host.getContext(), crop);
        if (blurred != crop) {
            crop.recycle();
        }
        if (host.getId() == R.id.mobile_dialog_content || host.getId() == R.id.comments_sheet) {
            host.setBackground(sheetDrawable(host, blurred));
        } else if (host.getId() == R.id.mobile_player_options
                || host.getId() == R.id.mobile_player_transport
                || host.getId() == R.id.mobile_player_bottom_row
                || host.getId() == R.id.mobile_player_top_pill
                || host.getId() == R.id.mobile_player_level_pill
                || host.getId() == R.id.mobile_player_scrub_chapter) {
            GradientDrawable fill = new GradientDrawable();
            fill.setColor(ContextCompat.getColor(host.getContext(), R.color.mobile_glass_player));
            fill.setCornerRadius(dp(host, host.getId() == R.id.mobile_player_options
                    || host.getId() == R.id.mobile_player_transport
                    || host.getId() == R.id.mobile_player_bottom_row ? 22 : 100));
            fill.setStroke(dp(host, 1), 0x66FFFFFF);
            host.setBackground(new LayerDrawable(new Drawable[] {new BitmapFillDrawable(blurred), fill}));
        } else {
            host.setBackground(barDrawable(host, bottomBar, blurred));
        }
    }

    /** Blur a small bitmap with RenderEffect by drawing an unattached ImageView. */
    static Bitmap blurWithRenderEffect(@NonNull android.content.Context context, @NonNull Bitmap source) {
        if (Build.VERSION.SDK_INT < 31) {
            return source;
        }
        ImageView image = new ImageView(context);
        try {
            image.setImageBitmap(source);
            image.setRenderEffect(RenderEffect.createBlurEffect(BLUR_RADIUS, BLUR_RADIUS, Shader.TileMode.CLAMP));
            int w = Math.max(1, source.getWidth());
            int h = Math.max(1, source.getHeight());
            image.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            image.layout(0, 0, w, h);
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            image.draw(canvas);
            // An unattached ImageView often skips the hardware RenderEffect pass, so a
            // cheap box blur on the already-downscaled snapshot keeps the frost visible.
            boxBlur(out, 3);
            return out;
        } catch (RuntimeException e) {
            boxBlur(source, 3);
            return source;
        }
    }

    /** Separable box blur. Radius is in snapshot pixels; the snapshot is already 1/8 scale. */
    static void boxBlur(@NonNull Bitmap bitmap, int radius) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        if (w <= 1 || h <= 1 || radius < 1) {
            return;
        }
        int[] src = new int[w * h];
        int[] dst = new int[w * h];
        bitmap.getPixels(src, 0, w, 0, 0, w, h);
        blurPass(src, dst, w, h, radius, true);
        blurPass(dst, src, w, h, radius, false);
        bitmap.setPixels(src, 0, w, 0, 0, w, h);
    }

    private static void blurPass(int[] src, int[] dst, int w, int h, int radius, boolean horizontal) {
        int span = radius * 2 + 1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = 0, r = 0, g = 0, b = 0;
                for (int k = -radius; k <= radius; k++) {
                    int sx = horizontal ? Math.max(0, Math.min(w - 1, x + k)) : x;
                    int sy = horizontal ? y : Math.max(0, Math.min(h - 1, y + k));
                    int c = src[sy * w + sx];
                    a += (c >>> 24) & 0xFF;
                    r += (c >>> 16) & 0xFF;
                    g += (c >>> 8) & 0xFF;
                    b += c & 0xFF;
                }
                dst[y * w + x] = ((a / span) << 24) | ((r / span) << 16) | ((g / span) << 8) | (b / span);
            }
        }
    }

    private static void tintStroke(@Nullable View view, int stroke) {
        if (view == null) {
            return;
        }
        Drawable background = view.getBackground();
        if (background instanceof GradientDrawable) {
            ((GradientDrawable) background.mutate()).setStroke(dp(view, 1), stroke);
        } else if (background instanceof LayerDrawable) {
            Drawable top = ((LayerDrawable) background).getDrawable(((LayerDrawable) background).getNumberOfLayers() - 1);
            if (top instanceof GradientDrawable) {
                ((GradientDrawable) top.mutate()).setStroke(dp(view, 1), stroke);
            }
        }
    }

    private static int hairline(@NonNull android.content.Context context) {
        int accent = AccentMode.colorOnPage(context);
        int white = ContextCompat.getColor(context, R.color.mobile_glass_stroke);
        return blend(white, accent, 0.28f);
    }

    private static int blend(int base, int accent, float amount) {
        int a = (int) (((base >>> 24) & 0xFF) * (1 - amount) + ((accent >>> 24) & 0xFF) * amount);
        int r = (int) (((base >>> 16) & 0xFF) * (1 - amount) + ((accent >>> 16) & 0xFF) * amount);
        int g = (int) (((base >>> 8) & 0xFF) * (1 - amount) + ((accent >>> 8) & 0xFF) * amount);
        int b = (int) ((base & 0xFF) * (1 - amount) + (accent & 0xFF) * amount);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int dp(View view, int dp) {
        return Math.round(dp * view.getResources().getDisplayMetrics().density);
    }

    /** Draws a blurred snapshot stretched to the host bounds, behind the glass tint. */
    private static final class BitmapFillDrawable extends Drawable {
        private final Bitmap mBitmap;
        private final Paint mPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);

        BitmapFillDrawable(Bitmap bitmap) {
            mBitmap = bitmap;
            mPaint.setAlpha(180);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            if (mBitmap.isRecycled()) {
                return;
            }
            Rect bounds = getBounds();
            canvas.drawBitmap(mBitmap, null, bounds, mPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            mPaint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable android.graphics.ColorFilter colorFilter) {
            mPaint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
