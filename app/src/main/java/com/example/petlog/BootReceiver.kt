package com.example.petlog

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {

            val dbHelper = PetDatabaseHelper(context)

            try {
                val schedules = dbHelper.getAllCareSchedules()

                for (schedule in schedules) {
                    ReminderScheduler.scheduleReminder(
                        context,
                        schedule
                    )
                }
            } finally {
                dbHelper.close()
            }
        }
    }
}
