// Runs Content on the watch: charging and on an unmetered network, in the
// foreground where the system allows it, and again later where it does not.
package com.itamapoke.wear.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.itamapoke.wear.R
import com.itamapoke.wear.assets.monsWriteDir
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val WORK = "content"
private const val CHANNEL = "content"
private const val NOTICE_ID = 2
private const val PERCENT = "percent"
private const val TIMEOUT_MS = 30_000
private const val TRIES = 5

enum class Download { Idle, Waiting, Running, Done, Failed }

class DownloadState(val kind: Download, val percent: Int = 0)

class ContentWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Without it the system gives ten minutes at a time; it resumes.
        runCatching { setForeground(foreground()) }
        val root = applicationContext.getExternalFilesDir(null) ?: applicationContext.filesDir
        val content = Content(monsWriteDir(root), SPECIES, ::fetch, ::decode)
        val complete = withContext(Dispatchers.IO) {
            var shown = -1
            content.run(cancelled = { isStopped }) { done, total ->
                val percent = done * 100 / total
                if (percent != shown) {
                    shown = percent
                    setProgressAsync(workDataOf(PERCENT to percent))
                }
            }
        }
        return when {
            complete -> Result.success()
            runAttemptCount < TRIES -> Result.retry()
            else -> Result.failure()
        }
    }

    private fun foreground(): ForegroundInfo {
        applicationContext.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(
                NotificationChannel(CHANNEL, "iTamaPoke", NotificationManager.IMPORTANCE_LOW),
            )
        val notice = NotificationCompat.Builder(applicationContext, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("iTamaPoke")
            .setOngoing(true)
            .build()
        return ForegroundInfo(NOTICE_ID, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    private fun fetch(url: String): ByteArray? {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        try {
            return when (val code = connection.responseCode) {
                HttpURLConnection.HTTP_OK -> connection.inputStream.use { it.readBytes() }
                HttpURLConnection.HTTP_NOT_FOUND -> null
                else -> throw IOException("HTTP $code")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun decode(png: ByteArray): Pixels? {
        // Straight alpha, as the packer's originals are read.
        val options = BitmapFactory.Options().apply { inPremultiplied = false }
        val bitmap = BitmapFactory.decodeByteArray(png, 0, png.size, options) ?: return null
        val argb = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(argb, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return Pixels(bitmap.width, bitmap.height, argb).also { bitmap.recycle() }
    }

    companion object {
        fun state(context: Context): Flow<DownloadState> =
            WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(WORK).map { infos ->
                val info = infos.lastOrNull()
                when (info?.state) {
                    WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> DownloadState(Download.Waiting)
                    WorkInfo.State.RUNNING ->
                        DownloadState(Download.Running, info.progress.getInt(PERCENT, 0))
                    WorkInfo.State.SUCCEEDED -> DownloadState(Download.Done)
                    WorkInfo.State.FAILED -> DownloadState(Download.Failed)
                    else -> DownloadState(Download.Idle)
                }
            }

        fun start(context: Context) {
            val request = OneTimeWorkRequestBuilder<ContentWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresCharging(true)
                        .setRequiredNetworkType(NetworkType.UNMETERED)
                        .build(),
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, request)
        }

        /** What was fetched stays; starting again carries on from there. */
        fun stop(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK)
        }
    }
}
