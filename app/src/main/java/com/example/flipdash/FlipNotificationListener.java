package com.example.flipdash;

import android.app.Notification;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class FlipNotificationListener extends NotificationListenerService {
    private static volatile FlipNotificationListener instance;

    public static final class Item {
        public final String app;
        public final String title;
        public final String text;
        public final long when;

        Item(String app, String title, String text, long when) {
            this.app = app;
            this.title = title;
            this.text = text;
            this.when = when;
        }
    }

    @Override public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
    }

    @Override public void onListenerDisconnected() {
        if (instance == this) instance = null;
        super.onListenerDisconnected();
    }

    @Override public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    public static boolean accessEnabled(Context context) {
        String flat = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
        return flat != null && flat.contains(context.getPackageName());
    }

    public static List<Item> snapshot(Context context) {
        FlipNotificationListener s = instance;
        if (s == null) return new ArrayList<>();
        try {
            StatusBarNotification[] active = s.getActiveNotifications();
            if (active == null) return new ArrayList<>();
            Arrays.sort(active, Comparator.comparingLong(StatusBarNotification::getPostTime).reversed());
            List<Item> out = new ArrayList<>();
            for (StatusBarNotification sbn : active) {
                if (out.size() >= 8) break;
                Notification n = sbn.getNotification();
                if (n == null) continue;
                CharSequence t = n.extras.getCharSequence(Notification.EXTRA_TITLE);
                CharSequence body = n.extras.getCharSequence(Notification.EXTRA_TEXT);
                if ((t == null || t.length() == 0) && (body == null || body.length() == 0)) continue;
                out.add(new Item(
                        appName(context, sbn.getPackageName()),
                        t == null ? "" : t.toString(),
                        body == null ? "" : body.toString(),
                        sbn.getPostTime()));
            }
            return out;
        } catch (Throwable ignored) {
            return new ArrayList<>();
        }
    }

    private static String appName(Context context, String pkg) {
        try {
            PackageManager pm = context.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence label = pm.getApplicationLabel(ai);
            return label == null ? pkg : label.toString();
        } catch (Throwable ignored) {
            return pkg;
        }
    }
}
