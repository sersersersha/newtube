package com.newtube.mobile.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;

import com.newtube.mobile.ui.playback.AmbientGlow;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE, application = Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class AccentModeTest {

    @Before
    public void resetPrefs() {
        Context context = RuntimeEnvironment.getApplication();
        SharedPreferences prefs = context.getSharedPreferences("newtube_appearance", Context.MODE_PRIVATE);
        prefs.edit().clear().commit();
        AccentMode.init(context);
    }

    @Test
    public void defaultsAreRedAndAmbientGlowOn() {
        assertEquals(AccentMode.RED, AccentMode.get());
        assertEquals(0xFFFF0033, AccentMode.color());
        assertTrue(AccentMode.isAmbientGlowEnabled());
        assertTrue(AccentMode.isLiquidGlassPlayerEnabled());
        assertFalse(AccentMode.isCompactFeedGridEnabled());
    }

    @Test
    public void accentAndGlowPersistAcrossInit() {
        Context context = RuntimeEnvironment.getApplication();
        AccentMode.set(context, AccentMode.PURPLE);
        AccentMode.setAmbientGlowEnabled(context, false);
        AccentMode.setLiquidGlassPlayerEnabled(context, false);
        AccentMode.setCompactFeedGridEnabled(context, true);

        AccentMode.init(context);
        assertEquals(AccentMode.PURPLE, AccentMode.get());
        assertEquals(0xFF8B5CF6, AccentMode.color());
        assertFalse(AccentMode.isAmbientGlowEnabled());
        assertFalse(AccentMode.isLiquidGlassPlayerEnabled());
        assertTrue(AccentMode.isCompactFeedGridEnabled());
    }

    @Test
    @Config(qualifiers = "notnight")
    public void whiteAccentStaysReadableOnLightPages() {
        Context context = RuntimeEnvironment.getApplication();
        AccentMode.set(context, AccentMode.WHITE);
        assertEquals(0xFFFFFFFF, AccentMode.color());
        assertEquals(0xFFFFFFFF, AccentMode.colorOnPlayer());
        assertEquals(0xFF0F0F0F, AccentMode.colorOnPage(context));
    }

    @Test
    public void unknownAccentFallsBackToRed() {
        assertEquals(AccentMode.RED, AccentMode.sanitize(99));
        assertEquals(AccentMode.WHITE, AccentMode.sanitize(AccentMode.WHITE));
    }

    @Test
    public void paleAccentsUseDarkInk() {
        assertEquals(0xFF0F0F0F, AccentMode.onAccent(0xFFFFFFFF));
        assertEquals(0xFFFFFFFF, AccentMode.onAccent(0xFFFF0033));
    }

    @Test
    public void dominantColourPrefersASaturatedSample() {
        Bitmap frame = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888);
        frame.eraseColor(Color.rgb(20, 20, 20));
        frame.setPixel(1, 1, Color.rgb(220, 30, 40));
        int dominant = AmbientGlow.dominant(frame);
        assertEquals(220, Color.red(dominant));
        assertTrue(Color.red(dominant) > Color.green(dominant));
        frame.recycle();
    }

    @Test
    public void blackFrameDoesNotFallBackToAccent() {
        Bitmap frame = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888);
        frame.eraseColor(Color.BLACK);
        assertEquals(Color.TRANSPARENT, AmbientGlow.dominant(frame));
        frame.recycle();
    }
}
