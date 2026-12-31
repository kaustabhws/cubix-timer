package com.aricneto.twistytimer.database;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

public final class BackupJob extends JobService {
    private static final int JOB = 1408;
    private Thread task;

    public static void schedule(Context context, boolean enabled) {
        JobScheduler scheduler = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (enabled) {
            scheduler.schedule(new JobInfo.Builder(JOB, new ComponentName(context, BackupJob.class))
                    .setRequiresDeviceIdle(true)
                    .setPeriodic(86400000L).setPersisted(true).build());
        } else {
            scheduler.cancel(JOB);
        }
    }

    @Override public boolean onStartJob(JobParameters params) {
        task = new Thread(() -> {
            boolean retry = false;
            try {
                PracticeExchange.sync(this);
            } catch (Exception failure) {
                android.util.Log.w("BackupJob", "Folder unavailable", failure);
                retry = true;
            }
            if (!Thread.currentThread().isInterrupted()) jobFinished(params, retry);
        });
        task.start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) {
        if (task != null) task.interrupt();
        return true;
    }
}
