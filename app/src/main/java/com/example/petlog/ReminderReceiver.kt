package com.example.petlog

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        val scheduleId = intent.getIntExtra("SCHEDULE_ID", 0)
        val title = intent.getStringExtra("SCHEDULE_TITLE") ?: "Perawatan"
        val petName = intent.getStringExtra("PET_NAME") ?: "Hewan"
        val scheduleTime = intent.getStringExtra("SCHEDULE_TIME") ?: ""

        NotificationHelper.createNotificationChannel(context)

        NotificationHelper.showReminder(
            context = context,
            scheduleId = scheduleId,
            title = title,
            petName = petName,
            scheduleTime = scheduleTime
        )
    }
}
