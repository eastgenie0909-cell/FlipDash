package com.example.flipdash;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (Prefs.tracking(context)) {
            TrafficTracker.schedule(context);
            TrafficTracker.sample(context);
        }
    }
}
