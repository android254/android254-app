package ke.kotlinke.android254.feature.jobs.impl.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.ui.components.SearchField
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.jobs.impl.forYouCardKey
import ke.kotlinke.android254.feature.jobs.impl.listCardKey
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * The Job board body: the search field and chips, then either a message (loading, no results, error, offline) or the
 * "For your topics" section and the full list with the promo card after the third job. It's one list with no scaffold,
 * because it sits in the Community scaffold.
 *
 * @param state the board state.
 * @param jobs the full list.
 * @param message what replaces the lists, or null when they show.
 * @param onEvent receives what the viewer does.
 */
@Composable
internal fun JobBoardContent(
    state: JobBoardUiState,
    jobs: LazyPagingItems<JobCardModel>,
    message: BoardMessage?,
    onEvent: (JobBoardEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val chipsState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // The card that was opened. Only it carries the shared-element keys, and it keeps them for the way back.
    var openedCard by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = spacing.screenMargin, vertical = spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        item(key = "search") {
            SearchField(
                query = state.query,
                onQueryChange = { onEvent(JobBoardEvent.QueryChanged(it)) },
                placeholder = stringResource(Android254Strings.JobsSearchPlaceholder),
                onFilters = { scope.launch { chipsState.animateScrollToItem(0) } },
                appliedFilters = state.filterCount,
                modifier = Modifier.fillMaxWidth().clearTouchAutoFocus(),
            )
        }
        item(key = "chips") {
            FilterChipRow(
                filters = state.filters,
                listState = chipsState,
                onToggleEmploymentType = { onEvent(JobBoardEvent.ToggleEmploymentType(it)) },
                onToggleWorkMode = { onEvent(JobBoardEvent.ToggleWorkMode(it)) },
                bleed = spacing.screenMargin,
            )
        }
        if (message != null) {
            boardMessageItems(
                message = message,
                onClear = { onEvent(JobBoardEvent.ClearSearchAndFilters) },
                onRetry = { onEvent(JobBoardEvent.Retry) },
            )
        } else {
            forYouItems(
                forYou = state.forYou,
                myTopics = state.myTopics,
                savedIds = state.savedIds,
                onSeeAll = { onEvent(JobBoardEvent.SeeAllForYou) },
                onUpdateTopics = { onEvent(JobBoardEvent.UpdateTopics) },
                onToggleSave = { onEvent(JobBoardEvent.ToggleSave(it)) },
                openedCard = openedCard,
                onOpen = {
                    openedCard = forYouCardKey(it)
                    onEvent(JobBoardEvent.OpenJob(it))
                },
            )
            item(key = "list-header") {
                OpenRolesHeader(count = state.openRolesCount)
            }
            items(count = jobs.itemCount, key = jobs.itemKey { it.id.value }) { index ->
                val card = jobs[index]
                if (card != null) {
                    JobListEntry(
                        card = card,
                        saved = card.id in state.savedIds,
                        promoAfter = shouldShowPromoAfter(index),
                        shared = openedCard == listCardKey(card.id),
                        onToggleSave = { onEvent(JobBoardEvent.ToggleSave(card.id)) },
                        onOpen = {
                            openedCard = listCardKey(card.id)
                            onEvent(JobBoardEvent.OpenJob(card.id))
                        },
                        onPostRole = { onEvent(JobBoardEvent.PostRole) },
                    )
                }
            }
            appendFooterItem(jobs.loadState.append, onRetry = { jobs.retry() })
        }
    }
}

private const val REMOTE_OK = "Remote OK"
private const val FULL_TIME = "Full-time"

private data class JobBoardSample(
    val state: JobBoardUiState,
    val jobs: List<JobCardModel>,
    val message: BoardMessage?,
)

private val previewTopics =
    listOf(
        Topic(TopicId("compose"), "Compose"),
        Topic(TopicId("kmp"), "KMP"),
        Topic(TopicId("coroutines"), "Coroutines"),
    )

private val twigaCard =
    JobCardModel(
        id = JobId("twiga"),
        title = "Android engineer, Compose",
        companyLine = "Twiga Tech · Remote (Kenya)",
        tags = listOf(REMOTE_OK, FULL_TIME, "Kotlin"),
        highlightedTag = REMOTE_OK,
        salary = "KES 280K – 360K / MO",
        postedAge = "1D AGO",
        logoUrl = null,
        logoInitials = "TT",
        featured = false,
        verified = false,
        closed = false,
    )

private val previewJobs =
    listOf(
        JobCardModel(
            id = JobId("kasha"),
            title = "Senior Android Engineer (KMP)",
            companyLine = "Kasha Health · Nairobi, hybrid",
            tags = listOf("Hybrid", FULL_TIME, "KMP"),
            highlightedTag = null,
            salary = "KES 350K – 450K / MO",
            postedAge = "2D AGO",
            logoUrl = null,
            logoInitials = "KH",
            featured = true,
            verified = true,
            closed = false,
        ),
        JobCardModel(
            id = JobId("lead"),
            title = "Mobile tech lead",
            companyLine = "Twiga Tech · Nairobi, on-site",
            tags = listOf("On-site", FULL_TIME, "Architecture"),
            highlightedTag = null,
            salary = "COMPETITIVE",
            postedAge = "4H AGO",
            logoUrl = null,
            logoInitials = "TT",
            featured = false,
            verified = false,
            closed = false,
        ),
        twigaCard.copy(id = JobId("amini"), title = "Junior Android developer", companyLine = "Amini FinTech · Remote, Kenya"),
        twigaCard.copy(id = JobId("bitpesa"), title = "Staff mobile architect", companyLine = "BitPesa Global · Remote, Africa"),
    )

private val defaultState =
    JobBoardUiState(
        filters = JobFilters(employmentTypes = setOf(EmploymentType.FullTime)),
        savedIds = setOf(JobId("twiga")),
        myTopics = previewTopics,
        forYou = ForYouState.Jobs(listOf(twigaCard)),
        openRolesCount = 48,
    )

private class JobBoardPreviewProvider : PreviewParameterProvider<JobBoardSample> {
    override val values =
        sequenceOf(
            JobBoardSample(defaultState, previewJobs, null),
            JobBoardSample(defaultState.copy(forYou = ForYouState.NoMatches), previewJobs, null),
            JobBoardSample(defaultState.copy(forYou = ForYouState.Hidden), emptyList(), BoardMessage.Loading),
            JobBoardSample(
                defaultState.copy(query = "Flutter", forYou = ForYouState.Hidden),
                emptyList(),
                BoardMessage.NoResults(NoResultsTitle.TypeAndQuery(EmploymentType.FullTime, "Flutter")),
            ),
            JobBoardSample(defaultState.copy(forYou = ForYouState.Hidden), emptyList(), BoardMessage.Error(unreachable = true)),
            JobBoardSample(defaultState.copy(forYou = ForYouState.Hidden), emptyList(), BoardMessage.Error(unreachable = false)),
            JobBoardSample(defaultState.copy(forYou = ForYouState.Hidden, offline = true), emptyList(), BoardMessage.Offline),
        )
}

@Android254ScreenPreviews
@Composable
private fun JobBoardContentPreview(
    @PreviewParameter(JobBoardPreviewProvider::class) sample: JobBoardSample,
) {
    ScreenPreviewWrapper {
        JobBoardContent(
            state = sample.state,
            jobs = flowOf(PagingData.from(sample.jobs)).collectAsLazyPagingItems(),
            message = sample.message,
            onEvent = {},
        )
    }
}
