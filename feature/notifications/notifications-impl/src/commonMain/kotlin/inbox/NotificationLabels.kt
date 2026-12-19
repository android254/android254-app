package ke.kotlinke.android254.feature.notifications.impl.inbox

import androidx.compose.runtime.Composable
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsFilter
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource

internal fun NotificationCategoryDomain.icon(): DrawableResource =
    when (this) {
        NotificationCategoryDomain.Events -> Android254Icons.Event
        NotificationCategoryDomain.Talks -> Android254Icons.Campaign
        NotificationCategoryDomain.Mentorship -> Android254Icons.School
        NotificationCategoryDomain.Content -> Android254Icons.PlayCircle
        NotificationCategoryDomain.Community -> Android254Icons.TrendingUp
    }

@Composable
internal fun NotificationCategoryDomain.label(): String =
    stringResource(
        when (this) {
            NotificationCategoryDomain.Events -> Android254Strings.NotificationsCategoryEvents
            NotificationCategoryDomain.Talks -> Android254Strings.NotificationsCategoryTalks
            NotificationCategoryDomain.Mentorship -> Android254Strings.NotificationsCategoryMentorship
            NotificationCategoryDomain.Content -> Android254Strings.NotificationsCategoryContent
            NotificationCategoryDomain.Community -> Android254Strings.NotificationsCategoryCommunity
        },
    )

@Composable
internal fun NotificationGroup.label(): String =
    stringResource(
        when (this) {
            NotificationGroup.Today -> Android254Strings.NotificationsToday
            NotificationGroup.EarlierThisWeek -> Android254Strings.NotificationsEarlierThisWeek
            NotificationGroup.Earlier -> Android254Strings.NotificationsEarlier
        },
    )

@Composable
internal fun NotificationAge.label(): String =
    when (unit) {
        NotificationAgeUnit.Now -> stringResource(Android254Strings.NotificationsAgeNow)
        NotificationAgeUnit.Minutes -> stringResource(Android254Strings.NotificationsAgeMinutes, count.toString())
        NotificationAgeUnit.Hours -> stringResource(Android254Strings.NotificationsAgeHours, count.toString())
        NotificationAgeUnit.Days -> stringResource(Android254Strings.NotificationsAgeDays, count.toString())
        NotificationAgeUnit.Weeks -> stringResource(Android254Strings.NotificationsAgeWeeks, count.toString())
    }

@Composable
internal fun NotificationsFilter.label(): String =
    stringResource(
        when (this) {
            NotificationsFilter.All -> Android254Strings.NotificationsFilterAll
            NotificationsFilter.Events -> Android254Strings.NotificationsFilterEvents
            NotificationsFilter.Talks -> Android254Strings.NotificationsFilterTalks
            NotificationsFilter.Mentors -> Android254Strings.NotificationsFilterMentors
        },
    )

@Composable
internal fun NotificationsFilter.emptyTitle(): String =
    stringResource(
        when (this) {
            NotificationsFilter.All -> Android254Strings.NotificationsEmptyTitle
            NotificationsFilter.Events -> Android254Strings.NotificationsEmptyEventsTitle
            NotificationsFilter.Talks -> Android254Strings.NotificationsEmptyTalksTitle
            NotificationsFilter.Mentors -> Android254Strings.NotificationsEmptyMentorsTitle
        },
    )

@Composable
internal fun NotificationsFilter.emptyBody(): String =
    stringResource(
        when (this) {
            NotificationsFilter.All -> Android254Strings.NotificationsEmptyBody
            NotificationsFilter.Events -> Android254Strings.NotificationsEmptyEventsBody
            NotificationsFilter.Talks -> Android254Strings.NotificationsEmptyTalksBody
            NotificationsFilter.Mentors -> Android254Strings.NotificationsEmptyMentorsBody
        },
    )
