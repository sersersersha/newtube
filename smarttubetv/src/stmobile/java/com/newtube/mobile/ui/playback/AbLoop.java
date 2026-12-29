package com.newtube.mobile.ui.playback;

import androidx.annotation.Nullable;

import com.newtube.mobile.bookmarks.VideoBookmark;

/**
 * A start and an end on the current video. While the loop is on, playback that reaches the end
 * jumps back to the start.
 */
final class AbLoop {
    static final long UNSET = -1;
    /** Shorter stretches chatter: the wrap seek would fire again before playback moved. */
    static final long MIN_SPAN_MS = 1_000;

    private long mStartMs = UNSET;
    private long mEndMs = UNSET;
    private boolean mEnabled;

    long startMs() {
        return mStartMs;
    }

    long endMs() {
        return mEndMs;
    }

    boolean isEnabled() {
        return mEnabled && isReady();
    }

    boolean isReady() {
        return mStartMs >= 0 && mEndMs >= 0 && mEndMs - mStartMs >= MIN_SPAN_MS;
    }

    void setStartMs(long startMs) {
        mStartMs = Math.max(0, startMs);
        if (!isReady()) {
            mEnabled = false;
        }
    }

    void setEndMs(long endMs) {
        mEndMs = Math.max(0, endMs);
        if (!isReady()) {
            mEnabled = false;
        }
    }

    /** @return true when the loop is now on */
    boolean enable() {
        mEnabled = isReady();
        return mEnabled;
    }

    void disable() {
        mEnabled = false;
    }

    void clear() {
        mStartMs = UNSET;
        mEndMs = UNSET;
        mEnabled = false;
    }

    /**
     * Where playback should jump, or {@link #UNSET} when it should keep going.
     * Scrubbing is left alone so a drag past the end does not fight the finger.
     */
    long wrapTargetMs(long positionMs, boolean scrubbing) {
        if (!isEnabled() || scrubbing || positionMs < mEndMs) {
            return UNSET;
        }
        return mStartMs;
    }

    /** True when a newly started loop should jump to its start first. */
    boolean shouldSeekToStart(long positionMs) {
        return isEnabled() && (positionMs < mStartMs || positionMs >= mEndMs);
    }

    @Nullable
    String rangeLabel() {
        if (mStartMs < 0 || mEndMs < 0) {
            return null;
        }
        return VideoBookmark.formatTime(mStartMs) + "–" + VideoBookmark.formatTime(mEndMs);
    }

    /**
     * Clock text to milliseconds: {@code 83}, {@code 1:23}, {@code 1:02:03}. Null when the text
     * is not a time.
     */
    @Nullable
    static Long parseTime(@Nullable String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String[] parts = trimmed.split(":", -1);
        if (parts.length < 1 || parts.length > 3) {
            return null;
        }
        long[] values = new long[parts.length];
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty() || !parts[i].chars().allMatch(Character::isDigit)) {
                return null;
            }
            try {
                values[i] = Long.parseLong(parts[i]);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        long hours = 0;
        long minutes = 0;
        long seconds;
        if (parts.length == 1) {
            seconds = values[0];
        } else if (parts.length == 2) {
            minutes = values[0];
            seconds = values[1];
            if (seconds > 59) {
                return null;
            }
        } else {
            hours = values[0];
            minutes = values[1];
            seconds = values[2];
            if (minutes > 59 || seconds > 59) {
                return null;
            }
        }
        return ((hours * 60 + minutes) * 60 + seconds) * 1_000;
    }

    static long clampToDuration(long timeMs, long durationMs) {
        long clamped = Math.max(0, timeMs);
        if (durationMs > 0) {
            clamped = Math.min(clamped, durationMs);
        }
        return clamped;
    }
}
