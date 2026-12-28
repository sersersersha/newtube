package com.newtube.mobile.bookmarks;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE, application = Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class VideoBookmarkStoreTest {

    private Context mContext;

    @Before
    public void resetStore() {
        mContext = RuntimeEnvironment.getApplication();
        SharedPreferences prefs = mContext.getSharedPreferences(VideoBookmarkStore.PREFS, Context.MODE_PRIVATE);
        prefs.edit().clear().commit();
        VideoBookmarkStore.resetForTest();
    }

    @Test
    public void addStoresNoteAndTimestamp() {
        VideoBookmark saved = VideoBookmarkStore.instance(mContext)
                .add("abc123", "A video", 83_000, "  chorus  ");
        assertNotNull(saved);
        assertEquals("chorus", saved.note);
        assertEquals(83_000, saved.positionMs);
        assertEquals("A video", saved.videoTitle);

        List<VideoBookmark> forVideo = VideoBookmarkStore.instance(mContext).forVideo("abc123");
        assertEquals(1, forVideo.size());
        assertEquals("chorus", forVideo.get(0).note);
    }

    @Test
    public void blankNoteIsRefused() {
        assertNull(VideoBookmarkStore.instance(mContext).add("abc123", "A video", 1_000, "   "));
        assertEquals(0, VideoBookmarkStore.instance(mContext).count());
    }

    @Test
    public void forVideoSortsByTimestamp() {
        VideoBookmarkStore store = VideoBookmarkStore.instance(mContext);
        store.add("abc123", "A video", 90_000, "later");
        store.add("abc123", "A video", 10_000, "early");
        store.add("other", "Other", 5_000, "elsewhere");

        List<VideoBookmark> list = store.forVideo("abc123");
        assertEquals(2, list.size());
        assertEquals("early", list.get(0).note);
        assertEquals("later", list.get(1).note);
    }

    @Test
    public void removeAndClear() {
        VideoBookmarkStore store = VideoBookmarkStore.instance(mContext);
        VideoBookmark first = store.add("abc123", "A video", 1_000, "one");
        store.add("abc123", "A video", 2_000, "two");
        assertTrue(store.remove(first.id));
        assertEquals(1, store.count());
        store.clear();
        assertEquals(0, store.count());
    }

    @Test
    public void survivesReloadFromPrefs() {
        VideoBookmarkStore.instance(mContext).add("abc123", "A video", 12_000, "keep me");
        VideoBookmarkStore.resetForTest();
        List<VideoBookmark> list = VideoBookmarkStore.instance(mContext).forVideo("abc123");
        assertEquals(1, list.size());
        assertEquals("keep me", list.get(0).note);
        assertEquals(12_000, list.get(0).positionMs);
    }

    @Test
    public void formatTimeMatchesThePlayerClock() {
        assertEquals("0:05", VideoBookmark.formatTime(5_000));
        assertEquals("2:18", VideoBookmark.formatTime(138_000));
        assertEquals("1:00:00", VideoBookmark.formatTime(3_600_000));
    }

    @Test
    public void groupedByVideoKeepsPlaybackOrder() {
        VideoBookmarkStore store = VideoBookmarkStore.instance(mContext);
        store.add("b", "Second", 20_000, "b2");
        store.add("a", "First", 30_000, "a2");
        store.add("a", "First", 5_000, "a1");

        List<VideoBookmarkStore.VideoGroup> groups = store.groupedByVideo();
        assertEquals(2, groups.size());
        VideoBookmarkStore.VideoGroup first = groups.get(0).videoId.equals("a") ? groups.get(0) : groups.get(1);
        VideoBookmarkStore.VideoGroup second = groups.get(0).videoId.equals("b") ? groups.get(0) : groups.get(1);
        assertEquals("a", first.videoId);
        assertEquals("a1", first.bookmarks.get(0).note);
        assertEquals("a2", first.bookmarks.get(1).note);
        assertEquals("b", second.videoId);
        assertEquals("b2", second.bookmarks.get(0).note);
    }
}
