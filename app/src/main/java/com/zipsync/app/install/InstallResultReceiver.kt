package com.zipsync.app.install

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.zipsync.app.build.ApkCleaner
import com.zipsync.app.data.AppStore
import com.zipsync.app.build.BuildHub
import com.zipsync.app.build.BuildNotifications
import com.zipsync.app.share.IntentReader

/** Receives the result of an automatic install and tells the person how it went. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val projectId = intent.getStringExtra(IntentReader.EXTRA_PROJECT) ?: return
        val name = intent.getStringExtra(AutoInstaller.EXTRA_NAME) ?: "App"
        val version = intent.getStringExtra(AutoInstaller.EXTRA_VERSION).orEmpty()
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        when (status) {
            InstallStatusText.PENDING_USER_ACTION -> askToConfirm(context, intent, projectId, name)
            InstallStatusText.SUCCESS -> {
                // An automatic update cleans up after itself: the APK is deleted without asking.
                BuildHub.record(projectId)?.let { record ->
                    ApkCleaner.deleteFiles(record.apks)
                    BuildHub.change(projectId) {
                        it.copy(apks = emptyList(), deleteAsked = true, prompted = true, installRequested = false, note = if (version.isBlank()) "Updated." else "Updated to $version.")
                    }
                }
                InstallEvents.installed()
                BuildNotifications.stage(context, projectId, name, if (version.isBlank()) "Updated" else "Updated to $version", ongoing = false)
            }
            else -> AutoInstaller.fail(context, projectId, name, InstallStatusText.failure(status, message))
        }
    }

    /** Android wants a tap: open its confirmation screen, and keep a notification in case it can't open from here. */
    @Suppress("DEPRECATION")
    private fun askToConfirm(context: Context, result: Intent, projectId: String, name: String) {
        val confirm = (if (Build.VERSION.SDK_INT >= 33) result.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else result.getParcelableExtra(Intent.EXTRA_INTENT))
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (confirm == null) {
            AutoInstaller.fail(context, projectId, name, "Android did not give a way to confirm.")
            return
        }
        if (AppStore(context).confirmAlert) {
            val tap = PendingIntent.getActivity(context, projectId.hashCode(), confirm, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            BuildNotifications.stage(context, projectId, name, "Tap to confirm the update", ongoing = false, always = true, content = tap)
        } else {
            BuildNotifications.clear(context, projectId)
        }
        runCatching { context.startActivity(confirm) }
    }
}
