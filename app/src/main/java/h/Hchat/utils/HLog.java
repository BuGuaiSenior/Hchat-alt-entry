package h.Hchat.utils;

import android.util.Log;

import io.github.libxposed.api.XposedInterface;

public final class HLog {
    private static final String TAG = "Hchat";
    private static volatile XposedInterface framework;

    private HLog() {
    }

    public static void bind(XposedInterface instance) {
        framework = instance;
    }

    public static void i(String message) {
        XposedInterface logger = framework;
        if (logger != null) logger.log(Log.INFO, TAG, message, null);
        else Log.i(TAG, message);
    }

    /** 兼容上游分支的可开关调试日志入口。 */
    public static void d(String message) {
        XposedInterface logger = framework;
        if (logger != null) logger.log(Log.DEBUG, TAG, message, null);
        else Log.d(TAG, message);
    }

    public static void d(String message, Throwable throwable) {
        XposedInterface logger = framework;
        if (logger != null) logger.log(Log.DEBUG, TAG, message, throwable);
        else Log.d(TAG, message, throwable);
    }

    public static void e(String message) {
        e(message, null);
    }

    public static void e(String message, Throwable throwable) {
        XposedInterface logger = framework;
        if (logger != null) logger.log(Log.ERROR, TAG, message, throwable);
        else Log.e(TAG, message, throwable);
    }
}
