package com.newtube.mobile.bookmarks;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bookmarks saved on this phone. One JSON list in SharedPreferences, newest last on disk and
 * newest first when listed. The store is process-wide so the player and Settings see the same
 * list without a restart.
 */
public final class VideoBookmarkStore {
    static final String PREFS = "newtube_bookmarks";
    static final String KEY_LIST = "bookmarks";
    static final int MAX_BOOKMARKS = 500;
    public static final int MAX_NOTE_LENGTH = 200;

    private static volatile VideoBookmarkStore sInstance;

    private final SharedPreferences mPrefs;
    private final List<VideoBookmark> mItems = new ArrayList<>();

    public static VideoBookmarkStore instance(@NonNull Context context) {
        if (sInstance == null) {
            synchronized (VideoBookmarkStore.class) {
                if (sInstance == null) {
                    sInstance = new VideoBookmarkStore(context.getApplicationContext());
                }
            }
        }
        return sInstance;
    }

    /** Drops the process singleton so a unit test can start from empty prefs. */
    static void resetForTest() {
        synchronized (VideoBookmarkStore.class) {
            sInstance = null;
        }
    }

    private VideoBookmarkStore(Context context) {
        mPrefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        load();
    }

    @NonNull
    public synchronized List<VideoBookmark> all() {
        List<VideoBookmark> copy = new ArrayList<>(mItems);
        Collections.sort(copy, NEWEST_FIRST);
        return copy;
    }

    @NonNull
    public synchronized List<VideoBookmark> forVideo(@Nullable String videoId) {
        List<VideoBookmark> matches = new ArrayList<>();
        if (TextUtils.isEmpty(videoId)) {
            return matches;
        }
        for (VideoBookmark item : mItems) {
            if (videoId.equals(item.videoId)) {
                matches.add(item);
            }
        }
        Collections.sort(matches, BY_POSITION);
        return matches;
    }

    public synchronized int count() {
        return mItems.size();
    }

    public synchronized int countForVideo(@Nullable String videoId) {
        return forVideo(videoId).size();
    }

    /**
     * Saves a bookmark at {@code positionMs}. The note is trimmed; blank notes are refused.
     *
     * @return the saved bookmark, or null when the video or note is missing
     */
    @Nullable
    public synchronized VideoBookmark add(@Nullable String videoId, @Nullable String videoTitle,
                                          long positionMs, @Nullable String note) {
        String trimmed = note != null ? note.trim() : "";
        if (TextUtils.isEmpty(videoId) || trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            trimmed = trimmed.substring(0, MAX_NOTE_LENGTH);
        }
        VideoBookmark bookmark = VideoBookmark.create(videoId, videoTitle, positionMs, trimmed);
        mItems.add(bookmark);
        while (mItems.size() > MAX_BOOKMARKS) {
            mItems.remove(0);
        }
        save();
        return bookmark;
    }

    public synchronized boolean remove(@Nullable String id) {
        if (TextUtils.isEmpty(id)) {
            return false;
        }
        for (int i = 0; i < mItems.size(); i++) {
            if (id.equals(mItems.get(i).id)) {
                mItems.remove(i);
                save();
                return true;
            }
        }
        return false;
    }

    public synchronized void clear() {
        if (mItems.isEmpty()) {
            return;
        }
        mItems.clear();
        save();
    }

    /**
     * Bookmarks grouped by video, videos ordered by their newest bookmark. Each group's list is
     * in playback order.
     */
    @NonNull
    public synchronized List<VideoGroup> groupedByVideo() {
        Map<String, List<VideoBookmark>> groups = new LinkedHashMap<>();
        for (VideoBookmark item : all()) {
            List<VideoBookmark> group = groups.get(item.videoId);
            if (group == null) {
                group = new ArrayList<>();
                groups.put(item.videoId, group);
            }
            group.add(item);
        }
        List<VideoGroup> result = new ArrayList<>();
        for (Map.Entry<String, List<VideoBookmark>> entry : groups.entrySet()) {
            List<VideoBookmark> bookmarks = entry.getValue();
            Collections.sort(bookmarks, BY_POSITION);
            String title = bookmarks.get(0).videoTitle;
            for (VideoBookmark bookmark : bookmarks) {
                if (!TextUtils.isEmpty(bookmark.videoTitle)) {
                    title = bookmark.videoTitle;
                    break;
                }
            }
            result.add(new VideoGroup(entry.getKey(), title, bookmarks));
        }
        return result;
    }

    private void load() {
        mItems.clear();
        String raw = mPrefs.getString(KEY_LIST, "[]");
        if (raw == null || raw.isEmpty()) {
            return;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject json = array.optJSONObject(i);
                VideoBookmark bookmark = VideoBookmark.fromJson(json);
                if (bookmark != null) {
                    mItems.add(bookmark);
                }
            }
        } catch (JSONException ignored) {
            mItems.clear();
        }
    }

    private void save() {
        JSONArray array = new JSONArray();
        try {
            for (VideoBookmark item : mItems) {
                array.put(item.toJson());
            }
        } catch (JSONException ignored) {
            return;
        }
        mPrefs.edit().putString(KEY_LIST, array.toString()).apply();
    }

    private static final Comparator<VideoBookmark> NEWEST_FIRST = (a, b) -> {
        int byTime = Long.compare(b.createdAt, a.createdAt);
        return byTime != 0 ? byTime : a.id.compareTo(b.id);
    };

    private static final Comparator<VideoBookmark> BY_POSITION = (a, b) -> {
        int byPos = Long.compare(a.positionMs, b.positionMs);
        return byPos != 0 ? byPos : Long.compare(a.createdAt, b.createdAt);
    };

    /** One video's bookmarks, as Settings lists them. */
    public static final class VideoGroup {
        public final String videoId;
        public final String videoTitle;
        public final List<VideoBookmark> bookmarks;

        VideoGroup(String videoId, String videoTitle, List<VideoBookmark> bookmarks) {
            this.videoId = videoId;
            this.videoTitle = videoTitle;
            this.bookmarks = bookmarks;
        }
    }
}
