package ke.kotlinke.android254.feature.home.impl.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ratings.models.RatingPromptDomain
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.LogoTopBar
import ke.kotlinke.android254.core.ui.components.NotificationsButton
import ke.kotlinke.android254.core.ui.components.RatePromptCard
import ke.kotlinke.android254.core.ui.layout.WideLayout
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEvent
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeUiState
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.stringResource

internal const val EXPANDED_MAIN_WEIGHT = 1.6f

@Composable
internal fun HomeContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
    wideLayout: WideLayout = rememberWideLayout(),
    hasUnreadNotifications: Boolean = false,
    onOpenNotifications: () -> Unit = {},
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            LogoTopBar(title = stringResource(Android254Strings.HomeTitle)) {
                NotificationsButton(hasUnread = hasUnreadNotifications, onClick = onOpenNotifications)
            }
        },
    ) { padding ->
        val spacing = Android254Theme.spacing
        val nothingShown = state.chapterName == null && state.nextMeetup == null
        when {
            state.failed && state.nextMeetup == null -> {
                HomeError(
                    offline = state.unreachable,
                    onRetry = { onEvent(HomeEvent.RetryClicked) },
                    modifier = Modifier.padding(padding).padding(horizontal = wideLayout.sideMargin()),
                )
                return@Android254Scaffold
            }

            state.loading && nothingShown -> {
                HomeLoading(
                    Modifier
                        .padding(padding)
                        .padding(PaddingValues(horizontal = wideLayout.sideMargin(), vertical = spacing.space16)),
                )
                return@Android254Scaffold
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(horizontal = wideLayout.sideMargin(), vertical = spacing.space16)),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
        ) {
            val eventDay = state.eventDay
            val ratePrompt: @Composable () -> Unit = {
                state.ratePrompt?.let { prompt ->
                    RatePromptCard(month = prompt.month, closesOn = prompt.closesOn, onRate = { onEvent(HomeEvent.RateClicked) })
                }
            }
            if (eventDay != null) {
                HomeEventDayBody(
                    eventDay = eventDay,
                    updates = state.updates,
                    ratePrompt = ratePrompt,
                    firstName = state.greeting.firstName,
                    offline = state.offline,
                    wideLayout = wideLayout,
                    onEvent = onEvent,
                )
            } else {
                HomeHeaderSection(
                    chapterName = state.chapterName,
                    greeting = state.greeting,
                    onChapterSwitcherClick = { onEvent(HomeEvent.ChapterSwitcherClicked) },
                )
                ratePrompt()
                if (wideLayout == WideLayout.Expanded) {
                    ExpandedHomeBody(state, onEvent)
                } else {
                    CompactHomeBody(state, onEvent)
                }
            }
        }
    }
    state.chapterSheet?.let { sheet ->
        HomeChapterSheet(
            sheet = sheet,
            onDismissRequest = { onEvent(HomeEvent.ChapterSheetDismissed) },
            onHomeChapterPick = { onEvent(HomeEvent.HomeChapterPicked(it)) },
            onFollowToggle = { onEvent(HomeEvent.FollowToggled(it)) },
            onStartChapterClick = { onEvent(HomeEvent.StartChapterClicked) },
        )
    }
}

@Composable
private fun CompactHomeBody(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    MeetupOrEmpty(state, onEvent)
    HomeShortcuts(state, onEvent, columns = 2)
    if (state.trendingTopics.isNotEmpty()) {
        TrendingTopicsSection(topics = state.trendingTopics)
    }
}

@Composable
private fun ExpandedHomeBody(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.space24)) {
        Column(Modifier.weight(EXPANDED_MAIN_WEIGHT), verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
            MeetupOrEmpty(state, onEvent)
            state.openingSession?.let { session ->
                OpeningSessionSection(session = session, onClick = { onEvent(HomeEvent.MeetupClicked) })
            }
            if (state.trendingTopics.isNotEmpty()) {
                TrendingTopicsSection(topics = state.trendingTopics)
            }
        }
        HomeShortcuts(state, onEvent, columns = 1, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MeetupOrEmpty(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val meetup = state.nextMeetup
    when {
        meetup != null -> {
            NextMeetupSection(
                meetup = meetup,
                isOrganiser = state.isOrganiser,
                roleKnown = state.roleKnown,
                onMeetupClick = { onEvent(HomeEvent.MeetupClicked) },
                onAllEventsClick = { onEvent(HomeEvent.AllEventsClicked) },
            )
        }

        !state.loading -> {
            NoMeetupSection(
                onBrowseEventsClick = { onEvent(HomeEvent.AllEventsClicked) },
                onAllEventsClick = { onEvent(HomeEvent.AllEventsClicked) },
            )
        }
    }
}

@Composable
private fun HomeShortcuts(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    columns: Int,
    modifier: Modifier = Modifier,
) {
    ShortcutsSection(
        openRoles = state.openRoles,
        columns = columns,
        onJobsClick = { onEvent(HomeEvent.JobsClicked) },
        onPeopleClick = { onEvent(HomeEvent.PeopleClicked) },
        onQuickConnectClick = { onEvent(HomeEvent.QuickConnectClicked) },
        onSubmitTalkClick = { onEvent(HomeEvent.SubmitTalkClicked) },
        modifier = modifier.fillMaxWidth(),
    )
}

private class HomeStatePreviewProvider : PreviewParameterProvider<HomeUiState> {
    override val values: Sequence<HomeUiState> =
        sequenceOf(
            HomePreviewData.state,
            HomePreviewData.state.copy(isOrganiser = true),
            HomePreviewData.state.copy(ratePrompt = RatingPromptDomain(EventId("january"), Month.JANUARY, DayOfWeek.FRIDAY)),
            HomePreviewData.state.copy(trendingTopics = emptyList(), openRoles = null),
            HomePreviewData.state.copy(
                nextMeetup = null,
                greeting = HomePreviewData.state.greeting.copy(newMember = true),
            ),
            HomeUiState(),
            HomeUiState(loading = false, failed = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun HomeContentPreview(
    @PreviewParameter(HomeStatePreviewProvider::class) state: HomeUiState,
) {
    ScreenPreviewWrapper {
        HomeContent(state = state, onEvent = {})
    }
}

@Android254WidePreviews
@Composable
private fun HomeContentWidePreview() {
    ScreenPreviewWrapper {
        HomeContent(state = HomePreviewData.state, onEvent = {})
    }
}
