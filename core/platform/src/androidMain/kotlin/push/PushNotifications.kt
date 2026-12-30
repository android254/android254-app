package ke.kotlinke.android254.core.platform.push

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

const val PUSH_NOTIFICATION_ID = "notificationId"
const val PUSH_TARGET = "target"

private const val EVENTS_CHANNEL_ID = "events"
private const val ICON_METADATA = "com.google.firebase.messaging.default_notification_icon"

internal fun createEventsChannel(
    context: Context,
    name: String,
) {
    val channel = NotificationChannel(EVENTS_CHANNEL_ID, name, NotificationManager.IMPORTANCE_HIGH)
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

internal fun showPush(
    context: Context,
    title: String?,
    body: String?,
    data: Map<String, String>,
) {
    val notificationId = data[PUSH_NOTIFICATION_ID] ?: return
    val notification =
        Notification
            .Builder(context, EVENTS_CHANNEL_ID)
            .setSmallIcon(notificationIcon(context))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(openIntent(context, notificationId, data))
            .setAutoCancel(true)
            .build()
    // Firebase shows a background push under the same tag and ID, so one that is sent twice shows once.
    context.getSystemService(NotificationManager::class.java).notify(notificationId, 0, notification)
}

internal fun openIntent(
    context: Context,
    notificationId: String,
    data: Map<String, String>,
): PendingIntent? {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
    data.forEach { (key, value) -> intent.putExtra(key, value) }
    return PendingIntent.getActivity(
        context,
        notificationId.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

internal fun notificationIcon(context: Context): Int {
    val info = context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
    return info.metaData?.getInt(ICON_METADATA)?.takeIf { it != 0 } ?: info.icon
}
