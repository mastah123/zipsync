package com.zipsync.app.install

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.zipsync.app.build.BuildHub
import com.zipsync.app.build.BuildNotifications
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.share.IntentReader
import java.io.File

/**
 * Installs a downloaded APK through Android's session installer. For an app ZipSync installed itself, on Android 12
 * or newer, Android may update it without asking. In every other case Android asks, and the person confirms.
 */
object AutoInstaller {
    const val EXTRA_NAME = "name"
    const val EXTRA_VERSION = "version"

    fun start(context: Context, record: BuildRecord, path: String) {
        val file = File(path)
        val version = ApkStatus.archive(context, path)
        if (!file.isFile || version == null) {
            fail(context, record.projectId, record.projectName, "The APK is no longer available.")
            return
        }
        if (!context.packageManager.canRequestPackageInstalls()) {
            fail(context, record.projectId, record.projectName, "Allow ZipSync to install apps in Settings.")
            return
        }
        if (VersionCompare.sameOrNewer(ApkStatus.installedVersion(context, version.packageName)?.code, version.code)) {
            return
        }
        val label = version.name?.let { "${record.projectName} $it" } ?: record.projectName
        BuildNotifications.stage(context, record.projectId, record.projectName, "Installing…", ongoing = true)
        BuildHub.change(record.projectId) { it.copy(installRequested = true, prompted = true, deleteAsked = true) }
        try {
            commit(context, file, version.packageName, record, version.name ?: "")
        } catch (e: Exception) {
            fail(context, record.projectId, label, e.message ?: "The install could not start.")
        }
    }

    private fun commit(context: Context, file: File, packageName: String, record: BuildRecord, versionName: String) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(packageName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            file.inputStream().use { input ->
                session.openWrite("base.apk", 0, file.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val intent = Intent(context, InstallResultReceiver::class.java)
                .putExtra(IntentReader.EXTRA_PROJECT, record.projectId)
                .putExtra(EXTRA_NAME, record.projectName)
                .putExtra(EXTRA_VERSION, versionName)
            // Android adds the result to this intent, so it has to be mutable.
            val pending = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            session.commit(pending.intentSender)
        }
    }

    /** Reports the failure and lets the usual "Ready to install" pop-up come back. */
    fun fail(context: Context, projectId: String, name: String, reason: String) {
        BuildHub.change(projectId) { it.copy(prompted = false, deleteAsked = false, installRequested = false, note = "Update failed. $reason") }
        BuildNotifications.stage(context, projectId, name, "Update failed. $reason", ongoing = false, always = true)
    }
}
