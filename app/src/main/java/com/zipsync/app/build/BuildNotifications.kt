package com.zipsync.app.build

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.zipsync.app.MainActivity
import com.zipsync.app.R
import com.zipsync.app.model.ByteSize
import com.zipsync.app.share.IntentReader

object BuildNotifications {
    const val WATCH_ID = 1
    private const val WATCH = "watching"
    private const val RESULT = "results"

    fun createChannels(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(WATCH, "Build watching", NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(RESULT, "Build results", NotificationManager.IMPORTANCE_DEFAULT),
            ),
        )
    }

    fun watching(context: Context, count: Int, download: BuildRecord? = null): Notification {
        val builder = NotificationCompat.Builder(context, WATCH)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        if (download == null) {
            builder.setContentTitle(if (count > 1) "Watching $count builds" else "Watching build")
                .setContentIntent(open(context, null))
        } else {
            val percent = (download.downloadedBytes * 100 / download.downloadTotal).toInt().coerceIn(0, 100)
            builder.setContentTitle("Downloading ${download.projectName}")
                .setContentText("${ByteSize.format(download.downloadedBytes)} of ${ByteSize.format(download.downloadTotal)} · $percent%")
                .setProgress(100, percent, false)
                .setContentIntent(open(context, download.projectId))
                .addAction(0, "Cancel", cancelDownload(context, download.projectId))
        }
        return builder.build()
    }

    private fun cancelDownload(context: Context, projectId: String): PendingIntent = PendingIntent.getBroadcast(
        context, projectId.hashCode() + 1,
        Intent(context, CancelDownloadReceiver::class.java).putExtra(IntentReader.EXTRA_PROJECT, projectId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /**
     * The install progress of one project, replacing its result notification: installing, updated, or a problem.
     * Muted projects stay quiet unless [always] is set, which is for problems and questions.
     */
    fun stage(
        context: Context, projectId: String, title: String, text: String,
        ongoing: Boolean, always: Boolean = false, content: PendingIntent? = null,
    ) {
        val muted = com.zipsync.app.data.AppStore(context).loadLibrary().find(projectId)?.muted == true
        if (muted && !always) return
        val notification = NotificationCompat.Builder(context, RESULT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setAutoCancel(!ongoing)
            .setContentIntent(content ?: open(context, projectId))
            .apply { if (ongoing) setProgress(0, 0, true) }
            .build()
        context.getSystemService(NotificationManager::class.java).notify(projectId, 2, notification)
    }

    /** Removes the install progress notification of a project. */
    fun clear(context: Context, projectId: String) {
        context.getSystemService(NotificationManager::class.java).cancel(projectId, 2)
    }

    fun result(context: Context, record: BuildRecord) {
        val firstError = record.failure?.errorLines?.firstOrNull { it.isNotBlank() }?.trim()
        val text = when {
            record.state == BuildState.FAILED -> firstError?.let { "Build failed: $it" } ?: "Build failed"
            record.apks.isNotEmpty() -> "Ready to install"
            record.state == BuildState.PASSED -> record.note ?: "Build passed"
            else -> record.note ?: "Build watching stopped"
        }
        val notification = NotificationCompat.Builder(context, RESULT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(record.projectName)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(open(context, record.projectId))
            .apply { if (record.state == BuildState.FAILED && record.failure != null) addAction(0, "Copy error", copyError(context, record.projectId)) }
            .build()
        // Silently does nothing when notifications are not allowed.
        context.getSystemService(NotificationManager::class.java).notify(record.projectId, 2, notification)
    }

    private fun copyError(context: Context, projectId: String): PendingIntent = PendingIntent.getBroadcast(
        context, projectId.hashCode(),
        Intent(context, CopyErrorReceiver::class.java).putExtra(IntentReader.EXTRA_PROJECT, projectId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun open(context: Context, projectId: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        projectId?.let { intent.putExtra(IntentReader.EXTRA_PROJECT, it) }
        return PendingIntent.getActivity(
            context, projectId?.hashCode() ?: 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
