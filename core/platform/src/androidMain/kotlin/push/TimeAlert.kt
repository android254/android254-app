package ke.kotlinke.android254.core.platform.push

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import org.jetbrains.compose.resources.getString
import org.json.JSONException
import org.json.JSONObject

internal const val PUSH_TYPE = "type"
internal const val PUSH_TITLE = "title"
internal const val PUSH_BODY = "body"
internal const val TIME_ALERT_TYPE = "TIME_ALERT"
internal const val TIME_ALERT_ADD_MINUTES = "addMinutes"

private const val TIME_ALERTS_CHANNEL_ID = "time-alerts"
private const val RESULT_SHOWN_FOR_MILLIS = 10_000L
private val VIBRATION = longArrayOf(0, 400, 200, 400, 200, 400)
private val MINUTES_TO_ADD = listOf(5, 10)

internal data class TimeAlert(
    val eventId: String,
    val alertId: String,
    val canStartNext: Boolean,
    val data: Map<String, String>,
)

internal data class TimeAlertLabels(
    val channel: String,
    val add: Map<Int, String>,
    val added: Map<Int, String>,
    val startNext: String,
    val started: String,
    val saving: String,
    val settled: String,
    val failed: String,
)

internal suspend fun timeAlertLabels(): TimeAlertLabels =
    TimeAlertLabels(
        channel = getString(Android254Strings.TimeAlertChannel),
        add = MINUTES_TO_ADD.associateWith { getString(Android254Strings.TimeAlertAdd, it) },
        added = MINUTES_TO_ADD.associateWith { getString(Android254Strings.TimeAlertAdded, it) },
        startNext = getString(Android254Strings.TimeAlertStartNext),
        started = getString(Android254Strings.TimeAlertStarted),
        saving = getString(Android254Strings.TimeAlertSaving),
        settled = getString(Android254Strings.TimeAlertSettled),
        failed = getString(Android254Strings.TimeAlertFailed),
    )

internal fun timeAlertOf(data: Map<String, String>): TimeAlert? {
    if (data[PUSH_TYPE] != TIME_ALERT_TYPE || data[PUSH_NOTIFICATION_ID] == null) {
        return null
    }
    return try {
        val target = JSONObject(data[PUSH_TARGET].orEmpty())
        TimeAlert(
            eventId = target.getString("id"),
            alertId = target.getString("alertId"),
            canStartNext = target.optBoolean("canStartNext"),
            data = data,
        )
    } catch (_: JSONException) {
        null
    }
}

internal fun showTimeAlert(
    context: Context,
    alert: TimeAlert,
    labels: TimeAlertLabels,
) {
    val notification = builder(context, alert, labels, alert.data[PUSH_BODY])
    alert.answers(labels).forEach { (label, minutes) -> notification.addAction(action(context, alert, label, minutes)) }
    show(context, alert, notification)
}

internal fun showTimeAlertStatus(
    context: Context,
    alert: TimeAlert,
    labels: TimeAlertLabels,
    status: String,
    finished: Boolean,
) {
    val notification = builder(context, alert, labels, status).setOnlyAlertOnce(true)
    if (finished) {
        notification.setTimeoutAfter(RESULT_SHOWN_FOR_MILLIS)
    }
    show(context, alert, notification)
}

internal fun showTimeAlertFailure(
    context: Context,
    alert: TimeAlert,
    labels: TimeAlertLabels,
) {
    val notification = builder(context, alert, labels, labels.failed).setOnlyAlertOnce(true)
    alert.answers(labels).forEach { (label, minutes) -> notification.addAction(action(context, alert, label, minutes)) }
    show(context, alert, notification)
}

private fun TimeAlert.answers(labels: TimeAlertLabels): List<Pair<String, Int?>> = labels.add.map { (minutes, label) -> label to minutes } + listOfNotNull((labels.startNext to null).takeIf { canStartNext })

private fun builder(
    context: Context,
    alert: TimeAlert,
    labels: TimeAlertLabels,
    text: String?,
): Notification.Builder {
    val channel = NotificationChannel(TIME_ALERTS_CHANNEL_ID, labels.channel, NotificationManager.IMPORTANCE_HIGH)
    channel.enableVibration(true)
    channel.vibrationPattern = VIBRATION
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    return Notification
        .Builder(context, TIME_ALERTS_CHANNEL_ID)
        .setSmallIcon(notificationIcon(context))
        .setContentTitle(alert.data[PUSH_TITLE])
        .setContentText(text)
        .setStyle(Notification.BigTextStyle().bigText(text))
        .setCategory(Notification.CATEGORY_REMINDER)
        .setContentIntent(openIntent(context, alert.data.getValue(PUSH_NOTIFICATION_ID), alert.data))
        .setAutoCancel(true)
}

private fun show(
    context: Context,
    alert: TimeAlert,
    notification: Notification.Builder,
) {
    context.getSystemService(NotificationManager::class.java).notify(alert.data.getValue(PUSH_NOTIFICATION_ID), 0, notification.build())
}

private fun action(
    context: Context,
    alert: TimeAlert,
    label: String,
    minutes: Int?,
): Notification.Action {
    val intent = Intent(context, TimeAlertReceiver::class.java)
    alert.data.forEach { (key, value) -> intent.putExtra(key, value) }
    minutes?.let { intent.putExtra(TIME_ALERT_ADD_MINUTES, it) }
    val pending =
        PendingIntent.getBroadcast(
            context,
            "${alert.data[PUSH_NOTIFICATION_ID]}:$minutes".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    return Notification.Action.Builder(Icon.createWithResource(context, notificationIcon(context)), label, pending).build()
}
