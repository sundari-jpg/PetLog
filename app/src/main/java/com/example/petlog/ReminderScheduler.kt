package com.example.petlog

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Locale

object ReminderScheduler {

    fun scheduleReminder(
        context: Context,
        schedule: CareSchedule
    ) {
        try {
            val dateTime = "${schedule.scheduleDate} ${schedule.scheduleTime}"

            val formatter = SimpleDateFormat(
                "yyyy-MM-dd HH:mm",
                Locale.US
            )

            formatter.isLenient = false

            val reminderTime = formatter.parse(dateTime)?.time
                ?: return

            if (reminderTime <= System.currentTimeMillis()) {
                return
            }

            val alarmManager = context.getSystemService(
                Context.ALARM_SERVICE
            ) as AlarmManager

            val intent = Intent(
                context,
                ReminderReceiver::class.java
            ).apply {
                putExtra("SCHEDULE_ID", schedule.id)
                putExtra("SCHEDULE_TITLE", schedule.title)
                putExtra("PET_NAME", schedule.petName)
                putExtra("SCHEDULE_TIME", schedule.scheduleTime)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                schedule.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime,
                    pendingIntent
                )
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelReminder(
        context: Context,
        scheduleId: Int
    ) {
        val intent = Intent(
            context,
            ReminderReceiver::class.java
        )

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            scheduleId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}
