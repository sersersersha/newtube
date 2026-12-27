package com.newtube.mobile.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;

import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE, application = Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class LiquidGlassTagTest {

    @Test
    public void installedTagUsesAnApplicationResourceId() {
        View view = new View(RuntimeEnvironment.getApplication());
        view.setTag(R.id.liquid_glass_installed, Boolean.TRUE);
        assertEquals(Boolean.TRUE, view.getTag(R.id.liquid_glass_installed));
        assertTrue((R.id.liquid_glass_installed >>> 24) >= 2);
    }
}
