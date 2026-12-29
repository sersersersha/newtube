package com.newtube.mobile.ui.playback;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.bookmarks.VideoBookmark;

/**
 * Sets the start and end of a looping stretch. Now writes the playhead into that field.
 */
final class AbLoopSheet {
    interface Host {
        long currentPositionMs();

        long durationMs();

        @NonNull
        AbLoop loop();

        void onLoopStarted();

        void onLoopStopped();

        void onLoopCleared();
    }

    private AbLoopSheet() {
    }

    static BottomSheetDialog create(@NonNull Activity activity, @NonNull Host host) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View content = LayoutInflater.from(activity).inflate(R.layout.sheet_mobile_ab_loop, null);
        dialog.setContentView(content);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }

        AbLoop loop = host.loop();
        EditText startField = content.findViewById(R.id.ab_loop_start);
        EditText endField = content.findViewById(R.id.ab_loop_end);
        TextView error = content.findViewById(R.id.ab_loop_error);
        TextView toggle = content.findViewById(R.id.ab_loop_toggle);

        if (loop.startMs() >= 0) {
            startField.setText(VideoBookmark.formatTime(loop.startMs()));
        } else {
            startField.setText(VideoBookmark.formatTime(host.currentPositionMs()));
        }
        if (loop.endMs() >= 0) {
            endField.setText(VideoBookmark.formatTime(loop.endMs()));
        }
        bindToggle(toggle, loop.isEnabled());

        content.findViewById(R.id.ab_loop_start_now).setOnClickListener(v ->
                startField.setText(VideoBookmark.formatTime(host.currentPositionMs())));
        content.findViewById(R.id.ab_loop_end_now).setOnClickListener(v ->
                endField.setText(VideoBookmark.formatTime(host.currentPositionMs())));

        content.findViewById(R.id.ab_loop_clear).setOnClickListener(v -> {
            host.onLoopCleared();
            dialog.dismiss();
        });

        Runnable applyToggle = () -> {
            if (loop.isEnabled()) {
                host.onLoopStopped();
                dialog.dismiss();
                return;
            }
            Long startMs = AbLoop.parseTime(startField.getText().toString());
            Long endMs = AbLoop.parseTime(endField.getText().toString());
            if (startMs == null || endMs == null) {
                showError(error, activity.getString(R.string.mobile_ab_loop_bad_time));
                return;
            }
            long durationMs = host.durationMs();
            startMs = AbLoop.clampToDuration(startMs, durationMs);
            endMs = AbLoop.clampToDuration(endMs, durationMs);
            loop.setStartMs(startMs);
            loop.setEndMs(endMs);
            if (!loop.enable()) {
                showError(error, activity.getString(R.string.mobile_ab_loop_bad_range));
                return;
            }
            host.onLoopStarted();
            dialog.dismiss();
        };
        toggle.setOnClickListener(v -> applyToggle.run());
        endField.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                applyToggle.run();
                return true;
            }
            return false;
        });

        return dialog;
    }

    private static void bindToggle(TextView toggle, boolean looping) {
        toggle.setText(looping ? R.string.mobile_ab_loop_stop_loop : R.string.mobile_ab_loop_start_loop);
    }

    private static void showError(TextView error, String message) {
        error.setText(message);
        error.setVisibility(View.VISIBLE);
    }
}
