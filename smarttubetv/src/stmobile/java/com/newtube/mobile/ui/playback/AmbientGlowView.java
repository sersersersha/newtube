package com.newtube.mobile.ui.playback;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * Soft radial ambient glow plus a dark vignette drawn behind the player controls.
 */
public class AmbientGlowView extends View {
    private final Paint mGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mVignette = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int mColor = 0x66FF0033;
    private boolean mEnabled = true;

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
    }

    public void setGlowColor(int color) {
        mColor = color;
        rebuildShaders();
        invalidate();
    }

    public void setGlowEnabled(boolean enabled) {
        mEnabled = enabled;
        setVisibility(enabled ? VISIBLE : GONE);
        invalidate();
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
        float cx = w / 2f;
        float cy = h / 2f;
        float radius = Math.max(w, h) * 0.72f;
        int glow = Color.argb(0x66, Color.red(mColor), Color.green(mColor), Color.blue(mColor));
        mGlow.setShader(new RadialGradient(cx, cy, radius,
                new int[] {glow, Color.argb(0x22, Color.red(mColor), Color.green(mColor), Color.blue(mColor)), Color.TRANSPARENT},
                new float[] {0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        mVignette.setShader(new RadialGradient(cx, cy, Math.max(w, h) * 0.78f,
                new int[] {Color.TRANSPARENT, Color.TRANSPARENT, 0x99000000},
                new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!mEnabled) {
            return;
        }
        canvas.drawRect(0, 0, getWidth(), getHeight(), mGlow);
        canvas.drawRect(0, 0, getWidth(), getHeight(), mVignette);
    }
}
