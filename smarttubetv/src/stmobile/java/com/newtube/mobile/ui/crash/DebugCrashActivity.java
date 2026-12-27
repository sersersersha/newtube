package com.newtube.mobile.ui.crash;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.liskovsoft.smartyoutubetv2.tv.BuildConfig;

/**
 * Scrollable crash log for debug builds. Opened by {@link DebugCrashReporter}.
 */
public class DebugCrashActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!BuildConfig.DEBUG) {
            finish();
            return;
        }

        String log = getIntent() != null ? getIntent().getStringExtra(DebugCrashReporter.EXTRA_LOG) : null;
        if (log == null || log.isEmpty()) {
            log = "No crash details were recorded.";
        }
        final String crashLog = log;

        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("NewTube Glass crashed");
        title.setTextSize(20);
        title.setPadding(0, 0, 0, pad);

        TextView body = new TextView(this);
        body.setText(crashLog);
        body.setTextIsSelectable(true);
        body.setTextSize(13);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(body);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);

        Button copy = new Button(this);
        copy.setText("Copy Log");
        copy.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("NewTube Glass crash", crashLog));
                Toast.makeText(this, "Crash log copied", Toast.LENGTH_SHORT).show();
            }
        });

        root.addView(title);
        root.addView(scroll, scrollParams);
        root.addView(copy);
        setContentView(root);
    }
}
