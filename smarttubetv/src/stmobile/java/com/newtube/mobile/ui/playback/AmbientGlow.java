package com.newtube.mobile.ui.playback;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

import com.google.android.material.card.MaterialCardView;
import com.newtube.mobile.ui.common.AccentMode;

/**
 * Samples the playing TextureView every 2.5 s and paints a soft ambient glow. The interval is
 * deliberately low so the copy stays off the frame path.
 */
public final class AmbientGlow {
    static final long INTERVAL_MS = 2500L;
    private static final int SAMPLE = 24;

    private static volatile int sLastColor = AccentMode.colorOnPlayer();

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    @Nullable private final AmbientGlowView mGlow;
    @Nullable private final View mMiniPlayer;
    @Nullable private TextureView mTexture;
    private boolean mRunning;
    private int mLastColor = AccentMode.colorOnPlayer();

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
        if (!AccentMode.isAmbientGlowEnabled()) {
            card.setStrokeColor(0x66FFFFFF);
            return;
        }
        int color = sLastColor;
        card.setStrokeColor(Color.argb(0xAA, Color.red(color), Color.green(color), Color.blue(color)));
    }

    public void setTexture(@Nullable TextureView texture) {
        mTexture = texture;
    }

    public void start() {
        boolean on = AccentMode.isAmbientGlowEnabled();
        if (mGlow != null) {
            mGlow.setGlowEnabled(on);
        }
        applyMini(on ? mLastColor : Color.TRANSPARENT);
        if (!on) {
            stop();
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
        mRunning = false;
        mHandler.removeCallbacks(mTick);
    }

    public void refreshEnabled() {
        if (AccentMode.isAmbientGlowEnabled()) {
            start();
        } else {
            if (mGlow != null) {
                mGlow.setGlowEnabled(false);
            }
            applyMini(Color.TRANSPARENT);
            stop();
        }
    }

    private void sample() {
        if (!AccentMode.isAmbientGlowEnabled()) {
            refreshEnabled();
            return;
        }
        TextureView texture = mTexture;
        if (texture == null || !texture.isAvailable()) {
            texture = textureFromMini();
            mTexture = texture;
        }
        if (texture == null || !texture.isAvailable()) {
            applyMiniStroke(mMiniPlayer);
            return;
        }
        Bitmap frame;
        try {
            frame = texture.getBitmap(SAMPLE, SAMPLE);
        } catch (RuntimeException e) {
            return;
        }
        if (frame == null) {
            return;
        }
        int color = dominant(frame);
        frame.recycle();
        mLastColor = color;
        sLastColor = color;
        if (mGlow != null) {
            mGlow.setGlowColor(color);
        }
        applyMini(color);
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

    private void applyMini(int color) {
        if (!(mMiniPlayer instanceof MaterialCardView)) {
            return;
        }
        MaterialCardView card = (MaterialCardView) mMiniPlayer;
        if (color == Color.TRANSPARENT) {
            card.setStrokeColor(0x66FFFFFF);
            return;
        }
        card.setStrokeColor(Color.argb(0xAA, Color.red(color), Color.green(color), Color.blue(color)));
    }

    /** Lightweight dominant colour: the most saturated average bucket, not a full Palette pass. */
    public static int dominant(Bitmap bitmap) {
        long r = 0;
        long g = 0;
        long b = 0;
        int count = 0;
        int bestSat = -1;
        int best = 0xFF808080;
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
            return AccentMode.colorOnPlayer();
        }
        int avg = Color.rgb((int) (r / count), (int) (g / count), (int) (b / count));
        // Prefer a vivid sample when the frame has one; otherwise the average keeps greys calm.
        return bestSat >= 28 ? best : avg;
    }
}
