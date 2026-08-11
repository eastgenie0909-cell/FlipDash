package com.example.flipdash;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.TrafficStats;

import java.time.LocalDate;

public final class TrafficTracker {
    private static final int JOB_ID = 260811;
    private TrafficTracker() {}

    private static long mobileCounter() {
        long rx = TrafficStats.getMobileRxBytes();
        long tx = TrafficStats.getMobileTxBytes();
        if (rx == TrafficStats.UNSUPPORTED || tx == TrafficStats.UNSUPPORTED) return -1L;
        return Math.max(0L, rx) + Math.max(0L, tx);
    }

    private static String periodKey(int cycleDay) {
        LocalDate today = LocalDate.now();
        LocalDate anchor;
        if (today.getDayOfMonth() >= cycleDay) {
            anchor = today.withDayOfMonth(cycleDay);
        } else {
            anchor = today.minusMonths(1).withDayOfMonth(cycleDay);
        }
        return anchor.getYear() + "-" + String.format("%02d", anchor.getMonthValue()) + "-" + String.format("%02d", cycleDay);
    }

    public static synchronized void sample(Context context) {
        if (!Prefs.tracking(context)) return;
        SharedPreferences p = Prefs.p(context);
        long nowCounter = mobileCounter();
        if (nowCounter < 0L) return;

        String currentPeriod = periodKey(Prefs.cycleDay(context));
        String savedPeriod = p.getString("period_key", "");
        long previousCounter = p.getLong("last_mobile_counter", -1L);
        long used = p.getLong("used_bytes", 0L);

        if (!currentPeriod.equals(savedPeriod)) {
            p.edit()
                    .putString("period_key", currentPeriod)
                    .putLong("used_bytes", 0L)
                    .putLong("last_mobile_counter", nowCounter)
                    .putLong("last_sample_ms", System.currentTimeMillis())
                    .apply();
            return;
        }

        if (previousCounter >= 0L && nowCounter >= previousCounter) {
            used += (nowCounter - previousCounter);
        }
        // If nowCounter < previousCounter the phone most likely rebooted; re-baseline here.
        p.edit()
                .putLong("used_bytes", Math.max(0L, used))
                .putLong("last_mobile_counter", nowCounter)
                .putLong("last_sample_ms", System.currentTimeMillis())
                .apply();
    }

    public static synchronized void calibrate(Context context, double usedGb) {
        long bytes = (long) (Math.max(0.0, usedGb) * 1_000_000_000.0);
        long nowCounter = mobileCounter();
        SharedPreferences.Editor e = Prefs.p(context).edit()
                .putLong("used_bytes", bytes)
                .putString("period_key", periodKey(Prefs.cycleDay(context)))
                .putLong("last_sample_ms", System.currentTimeMillis());
        if (nowCounter >= 0L) e.putLong("last_mobile_counter", nowCounter);
        e.apply();
    }

    public static void schedule(Context context) {
        JobScheduler js = context.getSystemService(JobScheduler.class);
        if (js == null) return;
        JobInfo info = new JobInfo.Builder(JOB_ID, new ComponentName(context, TrackerJobService.class))
                .setPeriodic(15 * 60 * 1000L)
                .setPersisted(true)
                .build();
        js.schedule(info);
    }

    public static void cancel(Context context) {
        JobScheduler js = context.getSystemService(JobScheduler.class);
        if (js != null) js.cancel(JOB_ID);
    }
}
