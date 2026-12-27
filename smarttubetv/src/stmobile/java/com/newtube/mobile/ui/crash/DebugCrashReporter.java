package com.newtube.mobile.ui.crash;

import android.app.ActivityManager;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Process;

import com.liskovsoft.smartyoutubetv2.tv.BuildConfig;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;

/**
 * Debug-only crash screen. Release builds keep the existing process crash handler.
 */
public final class DebugCrashReporter {
    static final String EXTRA_LOG = "crash_log";
    private static final int MAX_LOG_CHARS = 120_000;

    private DebugCrashReporter() {
    }

    public static boolean isCrashProcess(Context context) {
        String process = processName(context);
        return process != null && process.endsWith(":crash");
    }

    public static void install(Application app) {
        if (!BuildConfig.DEBUG || isCrashProcess(app)) {
            return;
        }
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            boolean shown = false;
            try {
                Intent intent = new Intent(app, DebugCrashActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                intent.putExtra(EXTRA_LOG, format(thread, error));
                app.startActivity(intent);
                // The crash screen runs in :crash, so the main process can die without taking it down.
                Thread.sleep(400);
                shown = true;
            } catch (Throwable ignored) {
                // Fall through to the previous handler if the crash screen itself cannot start.
            }
            if (!shown && previous != null) {
                previous.uncaughtException(thread, error);
                return;
            }
            Process.killProcess(Process.myPid());
            System.exit(10);
        });
    }

    static String format(Thread thread, Throwable error) {
        StringWriter text = new StringWriter();
        text.append(error.getClass().getName());
        if (error.getMessage() != null) {
            text.append(": ").append(error.getMessage());
        }
        text.append("\nThread: ").append(thread.getName()).append("\n\n");
        error.printStackTrace(new PrintWriter(text));
        String log = text.toString();
        if (log.length() > MAX_LOG_CHARS) {
            return log.substring(0, MAX_LOG_CHARS) + "\n… truncated";
        }
        return log;
    }

    private static String processName(Context context) {
        if (Build.VERSION.SDK_INT >= 28) {
            return Application.getProcessName();
        }
        int pid = Process.myPid();
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (manager == null) {
            return null;
        }
        List<ActivityManager.RunningAppProcessInfo> processes = manager.getRunningAppProcesses();
        if (processes == null) {
            return null;
        }
        for (ActivityManager.RunningAppProcessInfo process : processes) {
            if (process.pid == pid) {
                return process.processName;
            }
        }
        return null;
    }
}
