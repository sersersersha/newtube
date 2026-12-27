package com.newtube.mobile.ui.playback;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

/**
 * Portrait bias lighting drawn behind the video box. The player rectangle itself stays
 * covered by the opaque video area; this view only blooms into the page under and around it.
 */
public class AmbientGlowView extends View {
    private static final long COLOR_MS = 700L;

    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBloom = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ArgbEvaluator mEvaluator = new ArgbEvaluator();
    private int mPageColor = Color.BLACK;
    private int mColor = Color.TRANSPARENT;
    private int mLeft = Color.TRANSPARENT;
    private int mRight = Color.TRANSPARENT;
    private int mBottom = Color.TRANSPARENT;
    private int mVideoBottom;
    private boolean mEnabled = true;
    @Nullable private ValueAnimator mAnimator;

    public AmbientGlowView(Context context) {
        super(context);
        init();
    }

    public AmbientGlowView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public AmbientGlowView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        mPageColor = resolvePageColor();
    }

    public void setVideoBottom(int videoBottom) {
        if (mVideoBottom == videoBottom) {
            return;
        }
        mVideoBottom = videoBottom;
        rebuildShaders();
        invalidate();
    }

    public void setGlowColor(int color) {
        setGlowColors(color, color, color, color);
    }

    public void setGlowColors(int center, int left, int right, int bottom) {
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
        final int from = mColor;
        final int fromLeft = mLeft;
        final int fromRight = mRight;
        final int fromBottom = mBottom;
        if (from == center && fromLeft == left && fromRight == right && fromBottom == bottom) {
            return;
        }
        mAnimator = ValueAnimator.ofFloat(0f, 1f);
        mAnimator.setDuration(COLOR_MS);
        mAnimator.setInterpolator(new DecelerateInterpolator());
        mAnimator.addUpdateListener(animation -> {
            float t = (float) animation.getAnimatedValue();
            mColor = (int) mEvaluator.evaluate(t, from, center);
            mLeft = (int) mEvaluator.evaluate(t, fromLeft, left);
            mRight = (int) mEvaluator.evaluate(t, fromRight, right);
            mBottom = (int) mEvaluator.evaluate(t, fromBottom, bottom);
            rebuildShaders();
            invalidate();
        });
        mAnimator.start();
    }

    public void fadeOut() {
        setGlowColors(Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT);
    }

    public void setGlowEnabled(boolean enabled) {
        mEnabled = enabled;
        setVisibility(enabled ? VISIBLE : GONE);
        if (!enabled) {
            if (mAnimator != null) {
                mAnimator.cancel();
                mAnimator = null;
            }
            mColor = Color.TRANSPARENT;
            mLeft = Color.TRANSPARENT;
            mRight = Color.TRANSPARENT;
            mBottom = Color.TRANSPARENT;
        }
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildShaders();
    }

    private void rebuildShaders() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        int origin = mVideoBottom > 0 ? Math.min(mVideoBottom, h) : Math.round(h * 0.28f);
        float radius = Math.max(w, h - origin) * 0.95f;
        int glow = withAlpha(mColor, 0x8A);
        int soft = withAlpha(mColor, 0x33);
        mBloom.setShader(new RadialGradient(w / 2f, origin, Math.max(1f, radius),
                new int[] {glow, soft, Color.TRANSPARENT},
                new float[] {0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
        mFill.setShader(new LinearGradient(0, origin, 0, h,
                new int[] {withAlpha(mBottom, 0x55), withAlpha(mColor, 0x22), Color.TRANSPARENT},
                new float[] {0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!mEnabled) {
            return;
        }
        canvas.drawColor(mPageColor);
        if (Color.alpha(mColor) == 0 && Color.alpha(mBottom) == 0) {
            return;
        }
        int w = getWidth();
        int h = getHeight();
        int origin = mVideoBottom > 0 ? Math.min(mVideoBottom, h) : 0;
        canvas.drawRect(0, origin, w, h, mFill);
        canvas.drawRect(0, origin, w, h, mBloom);
        // Soft side blooms just under the player, still behind the opaque video box.
        float side = Math.max(1f, w * 0.42f);
        Paint edge = mBloom;
        edge.setShader(new RadialGradient(0, origin, side,
                new int[] {withAlpha(mLeft, 0x66), Color.TRANSPARENT},
                null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, origin, w / 2f, h, edge);
        edge.setShader(new RadialGradient(w, origin, side,
                new int[] {withAlpha(mRight, 0x66), Color.TRANSPARENT},
                null, Shader.TileMode.CLAMP));
        canvas.drawRect(w / 2f, origin, w, h, edge);
        rebuildShaders();
    }

    private int resolvePageColor() {
        TypedValue value = new TypedValue();
        if (getContext().getTheme().resolveAttribute(
                com.liskovsoft.smartyoutubetv2.tv.R.attr.newtubeColorBackground, value, true)) {
            if (value.resourceId != 0) {
                return getContext().getColor(value.resourceId);
            }
            return value.data;
        }
        return Color.BLACK;
    }

    private static int withAlpha(int color, int alpha) {
        int scaled = Math.round(alpha * (Color.alpha(color) / 255f));
        return Color.argb(scaled, Color.red(color), Color.green(color), Color.blue(color));
    }
}
