package com.example.flipdash;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private static final String NAME = "flipdash";
    private Prefs() {}

    public static SharedPreferences p(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static boolean tracking(Context c) { return p(c).getBoolean("tracking", true); }
    public static boolean flip180(Context c) { return p(c).getBoolean("flip180", true); }
    public static double quotaGb(Context c) { return Double.longBitsToDouble(p(c).getLong("quota", Double.doubleToLongBits(20.0))); }
    public static int cycleDay(Context c) { return p(c).getInt("cycle_day", 1); }
    public static long usedBytes(Context c) { return p(c).getLong("used_bytes", 0L); }
    public static String bgUri(Context c) { return p(c).getString("bg_uri", null); }
    public static int widgetId(Context c) { return p(c).getInt("widget_id", -1); }

    public static void setTracking(Context c, boolean v) { p(c).edit().putBoolean("tracking", v).apply(); }
    public static void setFlip180(Context c, boolean v) { p(c).edit().putBoolean("flip180", v).apply(); }
    public static void setQuotaGb(Context c, double v) { p(c).edit().putLong("quota", Double.doubleToLongBits(v)).apply(); }
    public static void setCycleDay(Context c, int v) { p(c).edit().putInt("cycle_day", Math.max(1, Math.min(28, v))).apply(); }
    public static void setBgUri(Context c, String uri) { p(c).edit().putString("bg_uri", uri).apply(); }
    public static void setWidgetId(Context c, int id) { p(c).edit().putInt("widget_id", id).apply(); }
}
