package com.newtube.mobile.ui.playback;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import androidx.annotation.Nullable;

import com.google.android.material.card.MaterialCardView;
import com.newtube.mobile.ui.common.AccentMode;

/**
 * Samples the playing video with {@link PixelCopy} and paints a soft ambient glow.
 * The player renders on a TextureView, so the copy reads that view's session {@link Surface}
 * (API 26+) and falls back to a window {@link PixelCopy} of the video rectangle. It never
 * calls {@link TextureView#getBitmap}.
 */
public final class AmbientGlow {
    static final long INTERVAL_MS = 1750L;
    private static final int SAMPLE_W = 64;
    private static final int SAMPLE_H = 36;
    private static final int BLACK_LUMA = 18;

    private static volatile int sLastColor = Color.TRANSPARENT;

    public interface SurfaceSource {
        @Nullable Surface surface();
    }

    public interface PlayingCheck {
        boolean isPlaying();
    }

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    @Nullable private final AmbientGlowView mGlow;
    @Nullable private final View mMiniPlayer;
    @Nullable private TextureView mTexture;
    @Nullable private SurfaceSource mSurfaceSource;
    @Nullable private PlayingCheck mPlayingCheck;
    @Nullable private Bitmap mSample;
    private boolean mRunning;
    private boolean mCopyInFlight;
    private boolean mFullscreen;
    private int mGeneration;
    private int mLastColor = Color.TRANSPARENT;

    private final Runnable mTick = new Runnable() {
        @Override
        public void run() {
            if (!mRunning) {
                return;
            }
            sample();
            mHandler.postDelayed(this, INTERVAL_MS);
        }
    };

    public AmbientGlow(@Nullable AmbientGlowView glow, @Nullable View miniPlayer) {
        mGlow = glow;
        mMiniPlayer = miniPlayer;
    }

    public static int lastColor() {
        return sLastColor;
    }

    /** Paint the last sampled video colour onto a mini-player hairline. */
    public static void applyMiniStroke(@Nullable View miniPlayer) {
        if (!(miniPlayer instanceof MaterialCardView)) {
            return;
        }
        MaterialCardView card = (MaterialCardView) miniPlayer;
        if (!AccentMode.isAmbientGlowEnabled() || Color.alpha(sLastColor) == 0) {
            card.setStrokeColor(0x66FFFFFF);
            return;
        }
        int color = sLastColor;
        card.setStrokeColor(Color.argb(0xAA, Color.red(color), Color.green(color), Color.blue(color)));
    }

    public void setTexture(@Nullable TextureView texture) {
        mTexture = texture;
    }

    public void setSurfaceSource(@Nullable SurfaceSource source) {
        mSurfaceSource = source;
    }

    public void setPlayingCheck(@Nullable PlayingCheck check) {
        mPlayingCheck = check;
    }

    public void setFullscreen(boolean fullscreen) {
        mFullscreen = fullscreen;
        applyVisibility();
        if (fullscreen) {
            fadeTransparent();
        }
    }

    public void start() {
        boolean on = AccentMode.isAmbientGlowEnabled();
        applyVisibility();
        applyMini(on ? mLastColor : Color.TRANSPARENT);
        if (!on || mFullscreen) {
            stopSampling();
            return;
        }
        if (mRunning) {
            return;
        }
        mRunning = true;
        mHandler.removeCallbacks(mTick);
        mHandler.post(mTick);
    }

    public void stop() {
        stopSampling();
        mGeneration++;
        mCopyInFlight = false;
    }

    public void release() {
        stop();
        if (mSample != null) {
            mSample.recycle();
            mSample = null;
        }
        mTexture = null;
        mSurfaceSource = null;
        mPlayingCheck = null;
    }

    public void refreshEnabled() {
        if (AccentMode.isAmbientGlowEnabled() && !mFullscreen) {
            start();
        } else {
            if (mGlow != null) {
                mGlow.setGlowEnabled(false);
            }
            applyMini(Color.TRANSPARENT);
            stop();
        }
    }

    private void stopSampling() {
        mRunning = false;
        mHandler.removeCallbacks(mTick);
    }

    private void applyVisibility() {
        if (mGlow == null) {
            return;
        }
        boolean show = AccentMode.isAmbientGlowEnabled() && !mFullscreen;
        mGlow.setGlowEnabled(show);
    }

    private void sample() {
        if (!AccentMode.isAmbientGlowEnabled() || mFullscreen) {
            refreshEnabled();
            return;
        }
        if (mPlayingCheck != null && !mPlayingCheck.isPlaying()) {
            return;
        }
        if (mCopyInFlight) {
            return;
        }
        TextureView texture = mTexture;
        if (texture == null || !texture.isAvailable()) {
            texture = textureFromMini();
            mTexture = texture;
        }
        if (texture == null || !texture.isShown() || texture.getWidth() <= 0 || texture.getHeight() <= 0) {
            fadeTransparent();
            return;
        }
        Bitmap dest = obtainSample();
        if (dest == null) {
            fadeTransparent();
            return;
        }
        final int generation = mGeneration;
        mCopyInFlight = true;
        PixelCopy.OnPixelCopyFinishedListener listener = result -> {
            if (generation != mGeneration) {
                return;
            }
            mCopyInFlight = false;
            if (result != PixelCopy.SUCCESS || mSample == null || mSample.isRecycled()) {
                fadeTransparent();
                return;
            }
            applySample(mSample);
        };
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                Surface surface = mSurfaceSource != null ? mSurfaceSource.surface() : null;
                if (surface != null && surface.isValid()) {
                    PixelCopy.request(surface, dest, listener, mHandler);
                    return;
                }
            }
            Window window = windowOf(texture);
            if (window == null) {
                mCopyInFlight = false;
                fadeTransparent();
                return;
            }
            int[] loc = new int[2];
            texture.getLocationInWindow(loc);
            Rect src = new Rect(loc[0], loc[1], loc[0] + texture.getWidth(), loc[1] + texture.getHeight());
            PixelCopy.request(window, src, dest, listener, mHandler);
        } catch (RuntimeException e) {
            mCopyInFlight = false;
            fadeTransparent();
        }
    }

    @Nullable
    private Bitmap obtainSample() {
        if (mSample != null && !mSample.isRecycled()
                && mSample.getWidth() == SAMPLE_W && mSample.getHeight() == SAMPLE_H) {
            return mSample;
        }
        if (mSample != null) {
            mSample.recycle();
        }
        try {
            mSample = Bitmap.createBitmap(SAMPLE_W, SAMPLE_H, Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError e) {
            mSample = null;
        }
        return mSample;
    }

    private void applySample(Bitmap frame) {
        if (isMostlyBlack(frame)) {
            fadeTransparent();
            return;
        }
        int color = dominant(frame);
        if (Color.alpha(color) == 0) {
            fadeTransparent();
            return;
        }
        int left = edgeAverage(frame, true, false);
        int right = edgeAverage(frame, false, true);
        int bottom = edgeAverageBottom(frame);
        mLastColor = color;
        sLastColor = color;
        if (mGlow != null) {
            mGlow.setGlowColors(color, left, right, bottom);
        }
        applyMini(color);
    }

    private void fadeTransparent() {
        mLastColor = Color.TRANSPARENT;
        sLastColor = Color.TRANSPARENT;
        if (mGlow != null) {
            mGlow.fadeOut();
        }
        applyMini(Color.TRANSPARENT);
    }

    @Nullable
    private TextureView textureFromMini() {
        if (!(mMiniPlayer instanceof ViewGroup)) {
            return null;
        }
        return findTexture((ViewGroup) mMiniPlayer);
    }

    @Nullable
    private static TextureView findTexture(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof TextureView) {
                return (TextureView) child;
            }
            if (child instanceof ViewGroup) {
                TextureView nested = findTexture((ViewGroup) child);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }

    @Nullable
    private static Window windowOf(View view) {
        Context context = view.getContext();
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                return ((Activity) context).getWindow();
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    private void applyMini(int color) {
        if (!(mMiniPlayer instanceof MaterialCardView)) {
            return;
        }
        MaterialCardView card = (MaterialCardView) mMiniPlayer;
        if (Color.alpha(color) == 0) {
            card.setStrokeColor(0x66FFFFFF);
            return;
        }
        card.setStrokeColor(Color.argb(0xAA, Color.red(color), Color.green(color), Color.blue(color)));
    }

    /** True when the sampled frame has no usable picture colour. */
    public static boolean isMostlyBlack(Bitmap bitmap) {
        long luma = 0;
        int count = 0;
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = bitmap.getPixel(x, y);
                luma += (Color.red(pixel) * 3 + Color.green(pixel) * 4 + Color.blue(pixel)) / 8;
                count++;
            }
        }
        return count == 0 || luma / count < BLACK_LUMA;
    }

    /**
     * Lightweight dominant colour: the most saturated average bucket, not a full Palette pass.
     * A black or empty frame returns transparent instead of the accent colour.
     */
    public static int dominant(Bitmap bitmap) {
        if (isMostlyBlack(bitmap)) {
            return Color.TRANSPARENT;
        }
        long r = 0;
        long g = 0;
        long b = 0;
        int count = 0;
        int bestSat = -1;
        int best = 0;
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = bitmap.getPixel(x, y);
                int pr = Color.red(pixel);
                int pg = Color.green(pixel);
                int pb = Color.blue(pixel);
                r += pr;
                g += pg;
                b += pb;
                count++;
                int max = Math.max(pr, Math.max(pg, pb));
                int min = Math.min(pr, Math.min(pg, pb));
                int sat = max - min;
                if (sat > bestSat && max > 40) {
                    bestSat = sat;
                    best = Color.rgb(pr, pg, pb);
                }
            }
        }
        if (count == 0) {
            return Color.TRANSPARENT;
        }
        int avg = Color.rgb((int) (r / count), (int) (g / count), (int) (b / count));
        return bestSat >= 28 ? best : avg;
    }

    private static int edgeAverage(Bitmap bitmap, boolean left, boolean right) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int x0 = left ? 0 : Math.max(0, width - Math.max(1, width / 6));
        int x1 = right ? width : Math.min(width, Math.max(1, width / 6));
        return averageRect(bitmap, x0, 0, x1, height);
    }

    private static int edgeAverageBottom(Bitmap bitmap) {
        int height = bitmap.getHeight();
        int y0 = Math.max(0, height - Math.max(1, height / 5));
        return averageRect(bitmap, 0, y0, bitmap.getWidth(), height);
    }

    private static int averageRect(Bitmap bitmap, int x0, int y0, int x1, int y1) {
        long r = 0;
        long g = 0;
        long b = 0;
        int count = 0;
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int pixel = bitmap.getPixel(x, y);
                r += Color.red(pixel);
                g += Color.green(pixel);
                b += Color.blue(pixel);
                count++;
            }
        }
        if (count == 0) {
            return Color.TRANSPARENT;
        }
        return Color.rgb((int) (r / count), (int) (g / count), (int) (b / count));
    }
}
