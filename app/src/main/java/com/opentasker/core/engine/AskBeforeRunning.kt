package com.opentasker.core.engine

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.opentasker.app.R
import com.opentasker.core.model.Profile
import com.opentasker.core.model.Task
import com.opentasker.widget.TaskRunActivity

/**
 * Shortcuts' "Ask Before Running" for automations: when its trigger fires, the automation posts
 * a notification with a Run button instead of running on its own. Kept per automation in app
 * preferences, so the saved automation itself (and its backups) stay unchanged.
 */
object AskBeforeRunning {
    private const val PREFS = "kisayollar_automation_ask"
    private const val KEY = "ask_profile_ids"
    private const val CHANNEL_ID = "kisayollar.automation_ask"
    private const val NOTIFICATION_BASE = 0x4B5300

    fun isOn(context: Context, profileId: Long): Boolean =
        profileId.toString() in prefs(context).getStringSet(KEY, emptySet()).orEmpty()

    fun set(context: Context, profileId: Long, on: Boolean) {
        val current = prefs(context).getStringSet(KEY, emptySet()).orEmpty()
        val next = if (on) current + profileId.toString() else current - profileId.toString()
        prefs(context).edit().putStringSet(KEY, next).apply()
    }

    /** Posts the "Run?" notification; false when notifications are off and nobody could be asked. */
    fun ask(context: Context, profile: Profile, task: Task): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!manager.areNotificationsEnabled()) return false
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.automation_ask_channel), NotificationManager.IMPORTANCE_HIGH),
        )
        val run = PendingIntent.getActivity(
            context,
            profile.id.toInt(),
            Intent(context, TaskRunActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .putExtra(TaskRunActivity.EXTRA_TASK_ID, task.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = android.app.Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(profile.name)
            .setContentText(context.getString(R.string.automation_ask_text, task.name))
            .setContentIntent(run)
            .addAction(android.app.Notification.Action.Builder(null, context.getString(R.string.automation_ask_run), run).build())
            .setAutoCancel(true)
            .setCategory(android.app.Notification.CATEGORY_REMINDER)
            .build()
        manager.notify(NOTIFICATION_BASE + profile.id.toInt(), notification)
        return true
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
