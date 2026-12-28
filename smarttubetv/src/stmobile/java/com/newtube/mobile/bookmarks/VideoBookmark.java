package com.newtube.mobile.bookmarks;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;
import java.util.UUID;

/**
 * One saved moment in a video: the video, the timestamp, and the note the person typed.
 */
public final class VideoBookmark {
    public final String id;
    public final String videoId;
    public final String videoTitle;
    public final long positionMs;
    public final String note;
    public final long createdAt;

    public VideoBookmark(@NonNull String id, @NonNull String videoId, @Nullable String videoTitle,
                         long positionMs, @NonNull String note, long createdAt) {
        this.id = id;
        this.videoId = videoId;
        this.videoTitle = videoTitle != null ? videoTitle : "";
        this.positionMs = Math.max(0, positionMs);
        this.note = note;
        this.createdAt = createdAt;
    }

    static VideoBookmark create(@NonNull String videoId, @Nullable String videoTitle,
                                long positionMs, @NonNull String note) {
        return new VideoBookmark(UUID.randomUUID().toString(), videoId, videoTitle, positionMs, note,
                System.currentTimeMillis());
    }

    JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("id", id);
        json.put("videoId", videoId);
        json.put("videoTitle", videoTitle);
        json.put("positionMs", positionMs);
        json.put("note", note);
        json.put("createdAt", createdAt);
        return json;
    }

    @Nullable
    static VideoBookmark fromJson(@Nullable JSONObject json) {
        if (json == null) {
            return null;
        }
        String id = json.optString("id", "");
        String videoId = json.optString("videoId", "");
        String note = json.optString("note", "");
        if (id.isEmpty() || videoId.isEmpty() || note.isEmpty()) {
            return null;
        }
        return new VideoBookmark(id, videoId, json.optString("videoTitle", ""),
                json.optLong("positionMs", 0), note, json.optLong("createdAt", 0));
    }

    /** YouTube's clock: "4:26:52", "2:18", "0:05". */
    @NonNull
    public static String formatTime(long timeMs) {
        long totalSeconds = Math.max(0, (timeMs + 500) / 1000);
        long seconds = totalSeconds % 60;
        long minutes = (totalSeconds / 60) % 60;
        long hours = totalSeconds / 3600;
        if (hours > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.US, "%d:%02d", minutes, seconds);
    }
}
