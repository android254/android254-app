package ke.kotlinke.android254.feature.notifications.impl.inbox

import androidx.navigation3.runtime.NavKey
import androidx.paging.PagingData
import androidx.paging.insertSeparators
import androidx.paging.map
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.notifications.Notification
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.core.domain.notifications.models.category
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.feature.notifications.api.NotificationDestinations
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlin.time.Instant

private const val DAYS_IN_EARLIER_THIS_WEEK = 6
private const val DAYS_IN_A_WEEK = 7L

sealed interface NotificationRow {
    data class Header(
        val group: NotificationGroup,
    ) : NotificationRow

    data class Item(
        val id: NotificationId,
        val category: NotificationCategoryDomain,
        val title: String,
        val body: String,
        val age: NotificationAge,
        val unread: Boolean,
        val group: NotificationGroup,
        val key: NavKey?,
    ) : NotificationRow
}

enum class NotificationGroup { Today, EarlierThisWeek, Earlier }

enum class NotificationAgeUnit { Now, Minutes, Hours, Days, Weeks }

data class NotificationAge(
    val unit: NotificationAgeUnit,
    val count: Long = 0,
)

fun notificationGroup(
    createdAt: Instant,
    now: Instant,
): NotificationGroup {
    val today = now.toEatDate()
    val date = createdAt.toEatDate()
    return when {
        date >= today -> NotificationGroup.Today
        date >= today.minus(DAYS_IN_EARLIER_THIS_WEEK, DateTimeUnit.DAY) -> NotificationGroup.EarlierThisWeek
        else -> NotificationGroup.Earlier
    }
}

fun notificationAge(
    createdAt: Instant,
    now: Instant,
): NotificationAge {
    val age = now - createdAt
    return when {
        age.inWholeMinutes < 1 -> NotificationAge(NotificationAgeUnit.Now)
        age.inWholeHours < 1 -> NotificationAge(NotificationAgeUnit.Minutes, age.inWholeMinutes)
        age.inWholeDays < 1 -> NotificationAge(NotificationAgeUnit.Hours, age.inWholeHours)
        age.inWholeDays < DAYS_IN_A_WEEK -> NotificationAge(NotificationAgeUnit.Days, age.inWholeDays)
        else -> NotificationAge(NotificationAgeUnit.Weeks, age.inWholeDays / DAYS_IN_A_WEEK)
    }
}

internal fun Notification.toRow(
    now: Instant,
    destinations: NotificationDestinations,
): NotificationRow.Item =
    NotificationRow.Item(
        id = id,
        category = type.category,
        title = title,
        body = body,
        age = notificationAge(createdAt, now),
        unread = !isRead,
        group = notificationGroup(createdAt, now),
        key = destinations.keyFor(target),
    )

internal fun PagingData<Notification>.toRows(
    now: Instant,
    destinations: NotificationDestinations,
): PagingData<NotificationRow> =
    map { it.toRow(now, destinations) }
        .insertSeparators<NotificationRow.Item, NotificationRow> { before, after ->
            when {
                after == null || before?.group == after.group -> null
                else -> NotificationRow.Header(after.group)
            }
        }
