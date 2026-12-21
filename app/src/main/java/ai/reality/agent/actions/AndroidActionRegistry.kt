package ai.reality.agent.actions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager.PERMISSION_GRANTED
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import ai.reality.agent.domain.model.ActionKind
import ai.reality.agent.domain.model.PreparedAction
import ai.reality.agent.domain.task.TaskActionExecutor

class AndroidActionRegistry(context: Context) : ai.reality.agent.domain.task.ActionRegistry {
    private val packageManager = context.packageManager
    private val validator = ai.reality.agent.domain.task.SafeActionRegistry()

    override fun validate(request: ai.reality.agent.domain.model.TaskRequest): PreparedAction {
        val action = validator.validate(request)
        if (action.kind == ActionKind.OPEN_APP) {
            val packageName = action.parameters.getValue("packageName")
            require(packageManager.getLaunchIntentForPackage(packageName) != null) {
                "That application is not installed or Android does not permit launching it."
            }
        }
        return action
    }
}

class AndroidTaskExecutor(private val context: Context) : TaskActionExecutor {
    override suspend fun execute(action: PreparedAction): String = when (action.kind) {
        ActionKind.OPEN_APP -> openApp(action.parameters.getValue("packageName"))
        ActionKind.OPEN_WEBSITE -> openWebsite(action.parameters.getValue("url"))
        ActionKind.CREATE_REMINDER -> scheduleReminder(
            action.parameters.getValue("title"),
            action.parameters.getValue("atEpochMillis").toLong(),
        )
    }

    private fun openApp(packageName: String): String {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: throw IllegalStateException("Application is not installed.")
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return "Opened application."
    }

    private fun openWebsite(url: String): String {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) == null) {
            throw IllegalStateException("No browser is available to open this website.")
        }
        context.startActivity(intent)
        return "Opened website."
    }

    private fun scheduleReminder(title: String, atMillis: Long): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PERMISSION_GRANTED
        ) {
            throw IllegalStateException("Notification permission is required to show reminders.")
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction("ai.reality.agent.REMINDER.${title.hashCode()}.$atMillis")
            .putExtra(ReminderReceiver.EXTRA_TITLE, title)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (title.hashCode() xor atMillis.hashCode()),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent)
        return "Reminder scheduled."
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Reminders", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("REALITY AI AGENT reminder")
            .setContentText(intent.getStringExtra(EXTRA_TITLE).orEmpty())
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(intent.getStringExtra(EXTRA_TITLE).hashCode(), notification)
    }

    companion object {
        const val EXTRA_TITLE = "reminder_title"
        private const val CHANNEL_ID = "reality_reminders"
    }
}
