package com.example.flipdash;

import android.content.Context;
import android.provider.Settings;

import java.net.NetworkInterface;
import java.util.Collections;
import java.util.Locale;

public final class HotspotDetector {
    private HotspotDetector() {}

    public static boolean airplaneOn(Context c) {
        return Settings.Global.getInt(c.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
    }

    public static boolean hotspotLikelyOn(Context c) {
        // Best-effort Samsung/Android checks without ADB, root, Shizuku, or privileged permissions.
        try {
            int state = Settings.Global.getInt(c.getContentResolver(), "wifi_ap_state", -1);
            if (state == 13 || state == 3 || state == 1) return true;
        } catch (Throwable ignored) {}

        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                String n = ni.getName() == null ? "" : ni.getName().toLowerCase(Locale.ROOT);
                if (!ni.isUp() || ni.isLoopback()) continue;
                if (n.equals("ap0") || n.equals("wlan1") || n.startsWith("swlan") ||
                        n.startsWith("softap") || n.contains("tether")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }
}
