package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.ClipEntity
import com.example.util.ClipUtils

object UploadReminderScheduler {

    fun syncReminder(
        context: Context,
        clip: ClipEntity,
        enabled: Boolean,
        leadMinutes: Int
    ) {
        if (!enabled || !clip.isReadyWithSchedule) {
            cancelReminder(context, clip.id)
            return
        }
        val scheduledEpoch = ClipUtils.parseScheduledEpochMillis(clip.scheduledAt) ?: run {
            cancelReminder(context, clip.id)
            return
        }
        val triggerAt = scheduledEpoch - (leadMinutes * 60_000L)
        val now = System.currentTimeMillis()
        if (scheduledEpoch <= now) {
            cancelReminder(context, clip.id)
            return
        }
        // If already within the lead window, trigger soon (5s) so clipper still gets alerted once.
        val effectiveTrigger = if (triggerAt <= now) now + 5_000L else triggerAt

        UploadReminderReceiver.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, clip)

        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                effectiveTrigger,
                pendingIntent
            )
        }
    }

    fun cancelReminder(context: Context, clipId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, UploadReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            clipId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun syncAll(
        context: Context,
        clips: List<ClipEntity>,
        enabled: Boolean,
        leadMinutes: Int
    ) {
        clips.forEach { syncReminder(context, it, enabled, leadMinutes) }
    }

    private fun buildPendingIntent(context: Context, clip: ClipEntity): PendingIntent {
        val intent = Intent(context, UploadReminderReceiver::class.java).apply {
            putExtra(UploadReminderReceiver.EXTRA_CLIP_ID, clip.id)
            putExtra(UploadReminderReceiver.EXTRA_HOOK, clip.hook)
            putExtra(UploadReminderReceiver.EXTRA_PLATFORM, clip.platformEnum.label)
            putExtra(
                UploadReminderReceiver.EXTRA_SCHEDULE_LABEL,
                ClipUtils.formatScheduledDisplay(clip.scheduledAt)
            )
        }
        return PendingIntent.getBroadcast(
            context,
            clip.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
