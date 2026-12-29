package ke.kotlinke.android254.feature.notifications.impl.inbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.NotificationItem
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsEvent
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsFilter
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsUiState
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsContent(
    state: NotificationsUiState,
    notifications: LazyPagingItems<NotificationRow>,
    message: InboxMessage?,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onEvent: (NotificationsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.NotificationsTitle), onBack = onBack) },
    ) { padding ->
        when {
            state.loading -> {}

            state.guest -> {
                NotificationsGuest(
                    onSignInClick = { onEvent(NotificationsEvent.SignInClicked) },
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            }

            else -> {
                PullToRefreshBox(
                    isRefreshing = refreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize().padding(padding),
                ) {
                    NotificationsList(
                        filter = state.filter,
                        newCount = state.unreadCount.takeIf { state.showsMarkAllRead },
                        notifications = notifications,
                        message = message,
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationsList(
    filter: NotificationsFilter,
    newCount: Int?,
    notifications: LazyPagingItems<NotificationRow>,
    message: InboxMessage?,
    onEvent: (NotificationsEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    val margin = rememberWideLayout().sideMargin()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = spacing.space8),
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        item(key = "filters") {
            NotificationFilterRow(
                selected = filter,
                onPick = { onEvent(NotificationsEvent.FilterPicked(it)) },
                margin = margin,
            )
        }
        if (message != null) {
            inboxMessageItems(message = message, onRetry = { notifications.retry() })
        } else {
            items(
                count = notifications.itemCount,
                key = notifications.itemKey { it.lazyKey },
            ) { index ->
                when (val row = notifications[index]) {
                    is NotificationRow.Header -> {
                        NotificationGroupHeader(
                            group = row.group,
                            newCount = newCount.takeIf { index == 0 },
                            onMarkAllRead = { onEvent(NotificationsEvent.MarkAllReadClicked) },
                            margin = margin,
                        )
                    }

                    is NotificationRow.Item -> {
                        NotificationItem(
                            category = row.category.label(),
                            icon = row.category.icon(),
                            title = row.title,
                            body = row.body,
                            age = row.age.label(),
                            unread = row.unread,
                            horizontalPadding = margin,
                            onClick =
                                if (row.unread || row.key != null) {
                                    { onEvent(NotificationsEvent.NotificationClicked(row)) }
                                } else {
                                    null
                                },
                        )
                    }

                    null -> {
                        SkeletonListItem()
                    }
                }
            }
            appendItems(append = notifications.loadState.append, onRetry = { notifications.retry() })
        }
    }
}

private val NotificationRow.lazyKey: String
    get() =
        when (this) {
            is NotificationRow.Header -> "header-${group.name}"
            is NotificationRow.Item -> "item-${id.value}"
        }

@Composable
private fun NotificationFilterRow(
    selected: NotificationsFilter,
    onPick: (NotificationsFilter) -> Unit,
    margin: Dp,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = margin),
        horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.inlineGap),
    ) {
        items(NotificationsFilter.entries, key = { it.name }) { filter ->
            Chip(
                label = filter.label(),
                onClick = { onPick(filter) },
                style = ChipStyle.Filter,
                selected = filter == selected,
            )
        }
    }
}

@Composable
private fun NotificationGroupHeader(
    group: NotificationGroup,
    newCount: Int?,
    onMarkAllRead: () -> Unit,
    margin: Dp,
) {
    val spacing = Android254Theme.spacing
    SectionHeader(
        title = group.label(),
        overline = newCount?.let { stringResource(Android254Strings.NotificationsNewCount, it.toString()) },
        actionLabel = newCount?.let { stringResource(Android254Strings.NotificationsMarkAllRead) },
        onAction = onMarkAllRead,
        modifier = Modifier.padding(start = margin, end = margin, top = spacing.space16, bottom = spacing.space4),
    )
}

private fun LazyListScope.inboxMessageItems(
    message: InboxMessage,
    onRetry: () -> Unit,
) {
    when (message) {
        InboxMessage.Loading -> {
            items(SKELETON_ROWS, key = { "skeleton-$it" }) { SkeletonListItem() }
        }

        is InboxMessage.Error -> {
            item(key = "error") {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.NotificationsErrorTitle),
                    body = failureText(message.offline, whenOffline = Android254Strings.NotificationsErrorBody),
                    actionLabel = stringResource(Android254Strings.NotificationsTryAgain),
                    onAction = onRetry,
                )
            }
        }

        is InboxMessage.Empty -> {
            item(key = "empty") {
                StateMessage(
                    type = StateMessageType.Empty,
                    title = message.filter.emptyTitle(),
                    body = message.filter.emptyBody(),
                    icon = Android254Icons.Notifications,
                )
            }
        }
    }
}

private fun LazyListScope.appendItems(
    append: LoadState,
    onRetry: () -> Unit,
) {
    when (append) {
        is LoadState.Loading -> {
            item(key = "append-loading") { SkeletonListItem() }
        }

        is LoadState.Error -> {
            item(key = "append-error") {
                Button(
                    text = stringResource(Android254Strings.NotificationsTryAgain),
                    onClick = onRetry,
                    style = ButtonStyle.Text,
                )
            }
        }

        is LoadState.NotLoading -> {}
    }
}

@Composable
private fun NotificationsGuest(
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        StateMessage(
            type = StateMessageType.Empty,
            title = stringResource(Android254Strings.NotificationsGuestTitle),
            body = stringResource(Android254Strings.NotificationsGuestBody),
            icon = Android254Icons.Notifications,
            actionLabel = stringResource(Android254Strings.NotificationsGuestAction),
            onAction = onSignInClick,
        )
    }
}

private data class NotificationsSample(
    val state: NotificationsUiState,
    val rows: List<NotificationRow> = emptyList(),
    val message: InboxMessage? = null,
)

private fun previewItem(
    category: NotificationCategoryDomain,
    title: String,
    body: String,
    age: NotificationAge,
    unread: Boolean,
    group: NotificationGroup,
) = NotificationRow.Item(
    id = NotificationId(title),
    category = category,
    title = title,
    body = body,
    age = age,
    unread = unread,
    group = group,
    key = null,
)

private val previewRows =
    listOf(
        NotificationRow.Header(NotificationGroup.Today),
        previewItem(
            category = NotificationCategoryDomain.Talks,
            title = "Your talk was accepted",
            body = "“Demystifying KSP in Compose” is in for Meetup #79. Review the speaker checklist before Friday.",
            age = NotificationAge(NotificationAgeUnit.Hours, 2),
            unread = true,
            group = NotificationGroup.Today,
        ),
        previewItem(
            category = NotificationCategoryDomain.Events,
            title = "Meetup in 3 days",
            body = "January Android254 & Kotlin Meetup, Sun 24 Jan at iHub Nairobi, 9:30 AM. See you there.",
            age = NotificationAge(NotificationAgeUnit.Hours, 4),
            unread = true,
            group = NotificationGroup.Today,
        ),
        previewItem(
            category = NotificationCategoryDomain.Mentorship,
            title = "Speaker mentor assigned",
            body = "Amani Kimani (Android GDE) will review your slides and help you prepare.",
            age = NotificationAge(NotificationAgeUnit.Hours, 5),
            unread = true,
            group = NotificationGroup.Today,
        ),
        NotificationRow.Header(NotificationGroup.EarlierThisWeek),
        previewItem(
            category = NotificationCategoryDomain.Content,
            title = "Recording available: Compose Multiplatform",
            body = "The recording and slides from Meetup #78 are now in Content.",
            age = NotificationAge(NotificationAgeUnit.Days, 2),
            unread = false,
            group = NotificationGroup.EarlierThisWeek,
        ),
        previewItem(
            category = NotificationCategoryDomain.Community,
            title = "KMP is trending this week",
            body = "12 members picked it up as a topic.",
            age = NotificationAge(NotificationAgeUnit.Days, 3),
            unread = false,
            group = NotificationGroup.EarlierThisWeek,
        ),
    )

private val previewReadRows =
    previewRows.map { row ->
        when (row) {
            is NotificationRow.Header -> row
            is NotificationRow.Item -> row.copy(unread = false)
        }
    }

private val previewState = NotificationsUiState(loading = false, unreadCount = 3)

private class NotificationsPreviewProvider : PreviewParameterProvider<NotificationsSample> {
    override val values: Sequence<NotificationsSample> =
        sequenceOf(
            NotificationsSample(previewState, previewRows),
            NotificationsSample(previewState.copy(unreadCount = 0), previewReadRows),
            NotificationsSample(previewState.copy(unreadCount = 0), message = InboxMessage.Loading),
            NotificationsSample(previewState.copy(unreadCount = 0), message = InboxMessage.Empty(NotificationsFilter.All)),
            NotificationsSample(
                previewState.copy(filter = NotificationsFilter.Mentors),
                message = InboxMessage.Empty(NotificationsFilter.Mentors),
            ),
            NotificationsSample(previewState.copy(unreadCount = 0), message = InboxMessage.Error(offline = true)),
            NotificationsSample(previewState.copy(unreadCount = 0), message = InboxMessage.Error(offline = false)),
            NotificationsSample(NotificationsUiState(loading = false, guest = true)),
        )
}

@Android254ScreenPreviews
@Composable
private fun NotificationsContentPreview(
    @PreviewParameter(NotificationsPreviewProvider::class) sample: NotificationsSample,
) {
    ScreenPreviewWrapper {
        NotificationsContent(
            state = sample.state,
            notifications = flowOf(PagingData.from(sample.rows)).collectAsLazyPagingItems(),
            message = sample.message,
            refreshing = false,
            onRefresh = {},
            onEvent = {},
            onBack = {},
        )
    }
}

@Android254WidePreviews
@Composable
private fun NotificationsContentWidePreview() {
    ScreenPreviewWrapper {
        NotificationsContent(
            state = previewState,
            notifications = flowOf(PagingData.from(previewRows)).collectAsLazyPagingItems(),
            message = null,
            refreshing = false,
            onRefresh = {},
            onEvent = {},
            onBack = {},
        )
    }
}
