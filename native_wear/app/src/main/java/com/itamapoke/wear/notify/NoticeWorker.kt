// The one notice of an absence: scheduled on leaving, dropped on coming back.
package com.itamapoke.wear.notify

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.itamapoke.wear.R
import com.itamapoke.wear.ui.MainActivity
import java.time.LocalTime
import java.util.concurrent.TimeUnit

private const val WORK = "notice"
private const val CHANNEL = "care"
private const val NOTICE_ID = 1
private const val TEXT = "text"

/** It runs without the game: the words were decided when it was scheduled. */
class NoticeWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    @SuppressLint("MissingPermission")  // areNotificationsEnabled() covers it
    override fun doWork(): Result {
        val manager = NotificationManagerCompat.from(applicationContext)
        if (!manager.areNotificationsEnabled()) return Result.success()
        // The system may run it long after its time: not in the quiet hours.
        val wait = quietDelay(LocalTime.now().let { it.hour * 60 + it.minute })
        if (wait > 0) {
            schedule(applicationContext, wait, inputData.getString(TEXT).orEmpty())
            return Result.success()
        }
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "iTamaPoke", NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            applicationContext, 0,
            Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            NOTICE_ID,
            NotificationCompat.Builder(applicationContext, CHANNEL)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle("iTamaPoke")
                .setContentText(inputData.getString(TEXT))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
        return Result.success()
    }

    companion object {
        fun schedule(context: Context, delayMinutes: Int, text: String) {
            val request = OneTimeWorkRequestBuilder<NoticeWorker>()
                .setInitialDelay(delayMinutes.toLong(), TimeUnit.MINUTES)
                .setInputData(workDataOf(TEXT to text))
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, request)
        }

        /** Drops the pending notice and any one already on screen. */
        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK)
            NotificationManagerCompat.from(context).cancel(NOTICE_ID)
        }
    }
}
