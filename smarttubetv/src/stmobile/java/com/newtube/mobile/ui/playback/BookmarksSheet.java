package com.newtube.mobile.ui.playback;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.bookmarks.VideoBookmark;

import java.util.ArrayList;
import java.util.List;

/**
 * Bookmarks of the video that is playing. A tap seeks to that moment; the bin deletes it.
 * "Add bookmark" hands back to the player, which opens the note menu at the current time.
 */
final class BookmarksSheet {
    interface Listener {
        void onAddClicked();

        void onBookmarkClicked(@NonNull VideoBookmark bookmark);

        void onBookmarkDeleted(@NonNull VideoBookmark bookmark);
    }

    private BookmarksSheet() {
    }

    static BottomSheetDialog create(@NonNull Activity activity, @NonNull List<VideoBookmark> bookmarks,
                                    int maxHeightPx, @NonNull Listener listener) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View content = LayoutInflater.from(activity).inflate(R.layout.sheet_mobile_bookmarks, null);
        dialog.setContentView(content);

        if (maxHeightPx > 0) {
            dialog.getBehavior().setMaxHeight(maxHeightPx);
        }

        content.findViewById(R.id.bookmarks_sheet_add).setOnClickListener(v -> {
            dialog.dismiss();
            listener.onAddClicked();
        });

        RecyclerView list = content.findViewById(R.id.bookmarks_sheet_list);
        TextView empty = content.findViewById(R.id.bookmarks_sheet_empty);
        list.setLayoutManager(new LinearLayoutManager(activity));
        BookmarkAdapter adapter = new BookmarkAdapter(new ArrayList<>(bookmarks), listener, dialog, empty, list);
        list.setAdapter(adapter);
        adapter.refreshEmptyState();

        return dialog;
    }

    private static class BookmarkAdapter extends RecyclerView.Adapter<BookmarkHolder> {
        private final List<VideoBookmark> mBookmarks;
        private final Listener mListener;
        private final BottomSheetDialog mDialog;
        private final TextView mEmpty;
        private final RecyclerView mList;

        BookmarkAdapter(List<VideoBookmark> bookmarks, Listener listener, BottomSheetDialog dialog,
                        TextView empty, RecyclerView list) {
            mBookmarks = bookmarks;
            mListener = listener;
            mDialog = dialog;
            mEmpty = empty;
            mList = list;
        }

        void refreshEmptyState() {
            boolean none = mBookmarks.isEmpty();
            mEmpty.setVisibility(none ? View.VISIBLE : View.GONE);
            mList.setVisibility(none ? View.GONE : View.VISIBLE);
        }

        @NonNull
        @Override
        public BookmarkHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mobile_bookmark, parent, false);
            return new BookmarkHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull BookmarkHolder holder, int position) {
            holder.bind(mBookmarks.get(position), mListener, mDialog, () -> {
                int index = holder.getBindingAdapterPosition();
                if (index >= 0 && index < mBookmarks.size()) {
                    mBookmarks.remove(index);
                    notifyItemRemoved(index);
                    refreshEmptyState();
                }
            });
        }

        @Override
        public int getItemCount() {
            return mBookmarks.size();
        }
    }

    private static class BookmarkHolder extends RecyclerView.ViewHolder {
        private final TextView mNote;
        private final TextView mTime;
        private final ImageButton mDelete;

        BookmarkHolder(@NonNull View itemView) {
            super(itemView);
            mNote = itemView.findViewById(R.id.bookmark_note);
            mTime = itemView.findViewById(R.id.bookmark_time);
            mDelete = itemView.findViewById(R.id.bookmark_delete);
        }

        void bind(VideoBookmark bookmark, Listener listener, BottomSheetDialog dialog, Runnable onRemoved) {
            mNote.setText(bookmark.note);
            mTime.setText(VideoBookmark.formatTime(bookmark.positionMs));
            itemView.setOnClickListener(v -> {
                listener.onBookmarkClicked(bookmark);
                dialog.dismiss();
            });
            mDelete.setOnClickListener(v -> {
                listener.onBookmarkDeleted(bookmark);
                onRemoved.run();
            });
        }
    }
}
