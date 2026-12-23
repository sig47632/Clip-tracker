package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

class UploadReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val clipId = intent.getStringExtra(EXTRA_CLIP_ID) ?: return
        val hook = intent.getStringExtra(EXTRA_HOOK).orEmpty().ifBlank { "Clip siap upload" }
        val platform = intent.getStringExtra(EXTRA_PLATFORM).orEmpty().ifBlank { "Sosmed" }
        val scheduleLabel = intent.getStringExtra(EXTRA_SCHEDULE_LABEL).orEmpty()

        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            clipId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = buildString {
            append(hook)
            if (scheduleLabel.isNotBlank()) {
                append(" • Jadwal $scheduleLabel")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Waktunya upload ke $platform!")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(clipId.hashCode(), notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "windah_upload_reminders"
        const val EXTRA_CLIP_ID = "extra_clip_id"
        const val EXTRA_HOOK = "extra_hook"
        const val EXTRA_PLATFORM = "extra_platform"
        const val EXTRA_SCHEDULE_LABEL = "extra_schedule_label"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.notification_channel_name),
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = context.getString(R.string.notification_channel_desc)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}
