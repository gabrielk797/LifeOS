package com.lifeos.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lifeos.app.data.LifeDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                LifeDatabase.get(context).dao().futureReminders(System.currentTimeMillis())
                    .forEach { ReminderScheduler.schedule(context, it) }
            } finally { pending.finish() }
        }
    }
}
