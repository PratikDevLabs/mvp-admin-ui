package com.mvp.admin;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class TimeUtil {

    private TimeUtil() {}

    public static String formatMs(long ms) {
        if (ms <= 0) return "—";
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date(ms));
    }

    public static long nowMs() {
        return System.currentTimeMillis();
    }
}
