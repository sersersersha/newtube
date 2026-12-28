package com.newtube.mobile.ui.playback;

import android.app.Activity;
import android.content.Context;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDialog;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsAnimationCompat;
import androidx.core.view.WindowInsetsCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.bookmarks.VideoBookmark;
import com.newtube.mobile.bookmarks.VideoBookmarkStore;

import java.util.List;

/**
 * The small menu that asks what a bookmark is about. Docked above the keyboard like the comment
 * composer, so it works over the portrait watch page and over the fullscreen video.
 */
final class BookmarkComposer {
    interface Callback {
        void onSaved(@NonNull String note);

        void onClosed();
    }

    private final AppCompatDialog mDialog;
    private final View mRoot;
    private final EditText mInput;
    private final TextView mSave;
    private final Callback mCallback;
    private final int mBottomPadding;
    private boolean mSaved;
    private boolean mClosedReported;
    private boolean mImeAnimating;

    BookmarkComposer(@NonNull Activity activity, long positionMs, @NonNull Callback callback) {
        mCallback = callback;
        mDialog = new AppCompatDialog(activity, R.style.MobileCommentComposer);
        Context context = mDialog.getContext();
        com.newtube.mobile.ui.common.ThemeMode.applyPalette(context);
        mRoot = LayoutInflater.from(context).inflate(R.layout.mobile_bookmark_composer, null, false);
        mInput = mRoot.findViewById(R.id.bookmark_composer_input);
        mSave = mRoot.findViewById(R.id.bookmark_composer_save);
        mBottomPadding = mRoot.getPaddingBottom();

        TextView time = mRoot.findViewById(R.id.bookmark_composer_time);
        time.setText(activity.getString(R.string.mobile_bookmark_at, VideoBookmark.formatTime(positionMs)));

        mInput.setFilters(new InputFilter[] {new InputFilter.LengthFilter(VideoBookmarkStore.MAX_NOTE_LENGTH)});
        mInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateSave();
            }
        });
        mRoot.findViewById(R.id.bookmark_composer_cancel).setOnClickListener(v -> dismiss());
        mSave.setOnClickListener(v -> save());
        updateSave();

        mDialog.setContentView(mRoot, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        mDialog.setCanceledOnTouchOutside(true);
        mDialog.setOnShowListener(d -> showKeyboard());
        mDialog.setOnDismissListener(d -> reportClosed());
        Window window = mDialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.BOTTOM);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
        installImeInsets();
    }

    void show() {
        mDialog.show();
    }

    boolean isShowing() {
        return mDialog.isShowing();
    }

    void dismiss() {
        reportClosed();
        if (mDialog.isShowing()) {
            mDialog.dismiss();
        }
    }

    private void save() {
        String text = mInput.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }
        mSaved = true;
        mCallback.onSaved(text);
        dismiss();
    }

    private void reportClosed() {
        if (!mClosedReported) {
            mClosedReported = true;
            if (!mSaved) {
                mCallback.onClosed();
            }
        }
    }

    private void updateSave() {
        boolean ready = !mInput.getText().toString().trim().isEmpty();
        mSave.setEnabled(ready);
        mSave.setAlpha(ready ? 1f : 0.5f);
    }

    private void showKeyboard() {
        mInput.requestFocus();
        mInput.post(() -> {
            InputMethodManager imm = (InputMethodManager) mInput.getContext()
                    .getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(mInput, InputMethodManager.SHOW_IMPLICIT);
            }
        });
    }

    private void installImeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(mRoot, (v, insets) -> {
            if (!mImeAnimating) {
                applyInsets(insets);
            }
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.setWindowInsetsAnimationCallback(mRoot,
                new WindowInsetsAnimationCompat.Callback(WindowInsetsAnimationCompat.Callback.DISPATCH_MODE_STOP) {
                    @Override
                    public void onPrepare(@NonNull WindowInsetsAnimationCompat animation) {
                        if ((animation.getTypeMask() & WindowInsetsCompat.Type.ime()) != 0) {
                            mImeAnimating = true;
                        }
                    }

                    @NonNull
                    @Override
                    public WindowInsetsCompat onProgress(@NonNull WindowInsetsCompat insets,
                                                         @NonNull List<WindowInsetsAnimationCompat> running) {
                        if (mImeAnimating) {
                            applyInsets(insets);
                        }
                        return insets;
                    }

                    @Override
                    public void onEnd(@NonNull WindowInsetsAnimationCompat animation) {
                        if ((animation.getTypeMask() & WindowInsetsCompat.Type.ime()) != 0) {
                            mImeAnimating = false;
                            ViewCompat.requestApplyInsets(mRoot);
                        }
                    }
                });
    }

    private void applyInsets(WindowInsetsCompat insets) {
        int ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
        int bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
        int bottom = mBottomPadding + Math.max(ime, bars);
        if (mRoot.getPaddingBottom() != bottom) {
            mRoot.setPadding(mRoot.getPaddingLeft(), mRoot.getPaddingTop(), mRoot.getPaddingRight(), bottom);
        }
    }
}
