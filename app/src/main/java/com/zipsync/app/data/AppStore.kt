package com.zipsync.app.data

import com.zipsync.app.model.ProjectSort
import com.zipsync.app.model.ThemeMode
import com.zipsync.app.git.GitIdentity
import android.content.Context

class AppStore(context: Context) {
    private val prefs = context.getSharedPreferences("zipship", Context.MODE_PRIVATE)

    var setupDone: Boolean
        get() = prefs.getBoolean(KEY_SETUP, false)
        set(value) = prefs.edit().putBoolean(KEY_SETUP, value).apply()

    var downloadOnMobile: Boolean
        get() = prefs.getBoolean(KEY_MOBILE, false)
        set(value) = prefs.edit().putBoolean(KEY_MOBILE, value).apply()

    /** Re-run a failed build once by itself when the failure looks like a network problem. */
    var autoRerun: Boolean
        get() = prefs.getBoolean(KEY_RERUN, true)
        set(value) = prefs.edit().putBoolean(KEY_RERUN, value).apply()

    /** How many downloaded builds to keep per project. */
    var keepBuilds: Int
        get() = prefs.getInt(KEY_KEEP, 3).coerceIn(1, 10)
        set(value) = prefs.edit().putInt(KEY_KEEP, value.coerceIn(1, 10)).apply()

    /** Show a notification when Android needs a tap to confirm an automatic update. */
    var confirmAlert: Boolean
        get() = prefs.getBoolean(KEY_CONFIRM, false)
        set(value) = prefs.edit().putBoolean(KEY_CONFIRM, value).apply()

    /** What to delete on GitHub after a build: "off", "artifacts" or "runs". */
    var cleanupMode: String
        get() = prefs.getString(KEY_CLEANUP, "off") ?: "off"
        set(value) = prefs.edit().putString(KEY_CLEANUP, value).apply()

    /** How many recent passing builds the cleanup leaves on GitHub. */
    var cleanupKeep: Int
        get() = prefs.getInt(KEY_CLEANUP_KEEP, 3)
        set(value) = prefs.edit().putInt(KEY_CLEANUP_KEEP, value.coerceIn(1, 20)).apply()

    /** Also delete the repository's Actions caches in the clean-up after a build. */
    var cleanCaches: Boolean
        get() = prefs.getBoolean(KEY_CLEAN_CACHES, false)
        set(value) = prefs.edit().putBoolean(KEY_CLEAN_CACHES, value).apply()

    /** Warn when artifacts on GitHub use this many megabytes. */
    var storageWarnMb: Int
        get() = prefs.getInt(KEY_STORAGE_WARN, 1024).coerceIn(100, 20_000)
        set(value) = prefs.edit().putInt(KEY_STORAGE_WARN, value.coerceIn(100, 20_000)).apply()

    /** Which artifacts to download: "signed", "debug" or "both". */
    var artifactMode: String
        get() = prefs.getString(KEY_ARTIFACTS, "signed") ?: "signed"
        set(value) = prefs.edit().putString(KEY_ARTIFACTS, value).apply()

    /** Pick up interrupted builds, pushes and downloads by itself when the network returns. */
    var autoRecheck: Boolean
        get() = prefs.getBoolean(KEY_RECHECK, true)
        set(value) = prefs.edit().putBoolean(KEY_RECHECK, value).apply()

    /** Vibration and a short sound when a push or a build finishes. */
    var feedback: Boolean
        get() = prefs.getBoolean(KEY_FEEDBACK, true)
        set(value) = prefs.edit().putBoolean(KEY_FEEDBACK, value).apply()

    /** True once a zip has been pushed from ZipSync; part of the first-use checklist. */
    var firstImportDone: Boolean
        get() = prefs.getBoolean(KEY_FIRST_IMPORT, false)
        set(value) = prefs.edit().putBoolean(KEY_FIRST_IMPORT, value).apply()

    var checklistHidden: Boolean
        get() = prefs.getBoolean(KEY_CHECKLIST_HIDDEN, false)
        set(value) = prefs.edit().putBoolean(KEY_CHECKLIST_HIDDEN, value).apply()

    var lockEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOCK, false)
        set(value) = prefs.edit().putBoolean(KEY_LOCK, value).apply()

    var themeMode: ThemeMode
        get() = ThemeMode.fromName(prefs.getString(KEY_THEME, null))
        set(value) = prefs.edit().putString(KEY_THEME, value.name).apply()

    var projectSort: ProjectSort
        get() = ProjectSort.fromName(prefs.getString(KEY_SORT, null))
        set(value) = prefs.edit().putString(KEY_SORT, value.name).apply()

    /** When each project was last opened, in epoch milliseconds, for the Recently used sort. */
    var openedAt: Map<String, Long>
        get() = ProjectSort.decodeOpened(prefs.getString(KEY_OPENED, null))
        set(value) = prefs.edit().putString(KEY_OPENED, ProjectSort.encodeOpened(value)).apply()

    val hasIdentity: Boolean get() = prefs.contains(KEY_AUTHOR_EMAIL)

    /** The account that commits are attributed to; ZipSync until the token has been checked. */
    var identity: GitIdentity
        get() {
            val name = prefs.getString(KEY_AUTHOR_NAME, null)
            val email = prefs.getString(KEY_AUTHOR_EMAIL, null)
            return if (name != null && email != null) GitIdentity(name, email) else GitIdentity.DEFAULT
        }
        set(value) = prefs.edit().putString(KEY_AUTHOR_NAME, value.name).putString(KEY_AUTHOR_EMAIL, value.email).apply()

    /** When the GitHub token expires, in epoch milliseconds. 0 means no expiry date. */
    var tokenExpiresAt: Long
        get() = prefs.getLong(KEY_TOKEN_EXPIRES, 0L)
        set(value) = prefs.edit().putLong(KEY_TOKEN_EXPIRES, value).putBoolean(KEY_TOKEN_EXPIRY_KNOWN, true).apply()

    val tokenExpiryKnown: Boolean get() = prefs.getBoolean(KEY_TOKEN_EXPIRY_KNOWN, false)

    fun clearTokenExpiry() = prefs.edit().remove(KEY_TOKEN_EXPIRES).remove(KEY_TOKEN_EXPIRY_KNOWN).apply()

    fun clearIdentity() = prefs.edit().remove(KEY_AUTHOR_NAME).remove(KEY_AUTHOR_EMAIL).apply()

    fun loadLibrary(): ProjectLibrary {
        val text = prefs.getString(KEY_LIBRARY, null) ?: return ProjectLibrary()
        return runCatching { LibraryCodec.decode(text) }.getOrElse {
            // Keep the unreadable data so it is not silently overwritten.
            prefs.edit().putString("$KEY_LIBRARY.corrupt", text).apply()
            ProjectLibrary()
        }
    }

    fun saveLibrary(library: ProjectLibrary) {
        prefs.edit().putString(KEY_LIBRARY, LibraryCodec.encode(library)).apply()
    }

    private companion object {
        const val KEY_LIBRARY = "library"
        const val KEY_SETUP = "setupDone"
        const val KEY_MOBILE = "downloadOnMobile"
        const val KEY_SORT = "projectSort"
        const val KEY_OPENED = "openedAt"
        const val KEY_RERUN = "autoRerun"
        const val KEY_KEEP = "keepBuilds"
        const val KEY_CLEANUP = "cleanupMode"
        const val KEY_CLEANUP_KEEP = "cleanupKeep"
        const val KEY_CLEAN_CACHES = "cleanCaches"
        const val KEY_STORAGE_WARN = "storageWarnMb"
        const val KEY_CONFIRM = "confirmAlert"
        const val KEY_ARTIFACTS = "artifactMode"
        const val KEY_RECHECK = "autoRecheck"
        const val KEY_FEEDBACK = "feedback"
        const val KEY_FIRST_IMPORT = "firstImportDone"
        const val KEY_CHECKLIST_HIDDEN = "checklistHidden"
        const val KEY_THEME = "themeMode"
        const val KEY_LOCK = "lockEnabled"
        const val KEY_TOKEN_EXPIRES = "tokenExpiresAt"
        const val KEY_TOKEN_EXPIRY_KNOWN = "tokenExpiryKnown"
        const val KEY_AUTHOR_NAME = "authorName"
        const val KEY_AUTHOR_EMAIL = "authorEmail"
    }
}
