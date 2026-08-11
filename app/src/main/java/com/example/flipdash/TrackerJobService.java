package com.example.flipdash;

import android.app.job.JobParameters;
import android.app.job.JobService;

public class TrackerJobService extends JobService {
    @Override public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            TrafficTracker.sample(getApplicationContext());
            jobFinished(params, false);
        }).start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) {
        return true;
    }
}
