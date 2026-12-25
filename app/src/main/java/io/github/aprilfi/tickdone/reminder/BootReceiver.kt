package io.github.aprilfi.tickdone.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.aprilfi.tickdone.TickDoneApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as TickDoneApp
        CoroutineScope(Dispatchers.IO).launch {
            app.repository.rescheduleAllReminders()
        }
    }
}
