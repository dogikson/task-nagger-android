package com.example.tasknagger.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.tasknagger.data.AppDatabase
import java.util.Calendar

class ReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        // Тихие часы: с 23:00 до 08:00 не тревожим
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (hour >= 23 || hour < 8) return Result.success()

        val db = AppDatabase.getInstance(context)
        val pending = db.taskDao().getPendingTasks()

        if (pending.isNotEmpty()) {
            sendNotification(pending.size, pending.take(3).map { it.title })
        }

        return Result.success()
    }

    private fun sendNotification(count: Int, preview: List<String>) {
        val channelId = "task_nagger_channel"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Напоминания о задачах",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val text = preview.joinToString("\n") { "• $it" } +
                if (count > 3) "\n...и ещё ${count - 3}" else ""

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Не сделано задач: $count")
            .setContentText("Пора закрыть хвосты!")
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(1001, notification)
    }
}
