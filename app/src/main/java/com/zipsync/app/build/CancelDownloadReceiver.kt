package com.zipsync.app.build

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zipsync.app.share.IntentReader

/** The "Cancel" button of the download notification. */
class CancelDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra(IntentReader.EXTRA_PROJECT)?.let(BuildHub::requestCancel)
    }
}
