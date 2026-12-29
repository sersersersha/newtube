package com.newtube.mobile.ui.playback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AbLoopTest {

    @Test
    public void parseClockTimes() {
        assertEquals(Long.valueOf(83_000), AbLoop.parseTime("83"));
        assertEquals(Long.valueOf(83_000), AbLoop.parseTime("1:23"));
        assertEquals(Long.valueOf(3_723_000), AbLoop.parseTime("1:02:03"));
        assertEquals(Long.valueOf(5_000), AbLoop.parseTime(" 0:05 "));
    }

    @Test
    public void rejectsBadTimes() {
        assertNull(AbLoop.parseTime(null));
        assertNull(AbLoop.parseTime(""));
        assertNull(AbLoop.parseTime("1:60"));
        assertNull(AbLoop.parseTime("1:60:00"));
        assertNull(AbLoop.parseTime("a:12"));
        assertNull(AbLoop.parseTime("1:2:3:4"));
        assertNull(AbLoop.parseTime("-1"));
    }

    @Test
    public void wrapsOnlyWhenEnabledAndPastTheEnd() {
        AbLoop loop = new AbLoop();
        loop.setStartMs(10_000);
        loop.setEndMs(20_000);
        assertEquals(AbLoop.UNSET, loop.wrapTargetMs(20_000, false));

        assertTrue(loop.enable());
        assertEquals(AbLoop.UNSET, loop.wrapTargetMs(19_999, false));
        assertEquals(10_000, loop.wrapTargetMs(20_000, false));
        assertEquals(AbLoop.UNSET, loop.wrapTargetMs(20_000, true));
    }

    @Test
    public void refusesAShortOrBackwardsRange() {
        AbLoop loop = new AbLoop();
        loop.setStartMs(10_000);
        loop.setEndMs(10_500);
        assertFalse(loop.enable());
        loop.setEndMs(9_000);
        assertFalse(loop.enable());
        loop.setEndMs(11_000);
        assertTrue(loop.enable());
        assertEquals("0:10–0:11", loop.rangeLabel());
    }

    @Test
    public void startingOutsideTheRangeSeeksToStart() {
        AbLoop loop = new AbLoop();
        loop.setStartMs(10_000);
        loop.setEndMs(20_000);
        loop.enable();
        assertTrue(loop.shouldSeekToStart(5_000));
        assertTrue(loop.shouldSeekToStart(20_000));
        assertFalse(loop.shouldSeekToStart(10_000));
        assertFalse(loop.shouldSeekToStart(15_000));
    }

    @Test
    public void clampsToTheVideoDuration() {
        assertEquals(0, AbLoop.clampToDuration(-5, 60_000));
        assertEquals(60_000, AbLoop.clampToDuration(90_000, 60_000));
        assertEquals(12_000, AbLoop.clampToDuration(12_000, 0));
    }
}
