package ke.kotlinke.android254.feature.jobs.impl.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import androidx.paging.LoadState
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.JobCard
import ke.kotlinke.android254.core.ui.components.PromoCard
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.motion.SharedMorphKind
import ke.kotlinke.android254.core.ui.motion.sharedMorph
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.jobs.impl.forYouCardKey
import ke.kotlinke.android254.feature.jobs.impl.jobLogoKey
import ke.kotlinke.android254.feature.jobs.impl.jobTitleKey
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_CARDS = 3
private const val SKELETON_TITLE_WIDTH = 0.8f
private const val SKELETON_SUBTITLE_WIDTH = 0.65f
private const val SKELETON_OVERLINE_WIDTH = 0.4f
private const val TOPIC_SEPARATOR = " · "
private const val MESSAGE_KEY = "message"

/** The Filter chips for employment type and work mode, in a row that scrolls and bleeds [bleed] past each side of its parent. */
@Composable
internal fun FilterChipRow(
    filters: JobFilters,
    listState: LazyListState,
    onToggleEmploymentType: (EmploymentType) -> Unit,
    onToggleWorkMode: (WorkMode) -> Unit,
    bleed: Dp,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val employmentChips =
        listOf(
            EmploymentType.FullTime to stringResource(Android254Strings.JobsEmploymentFullTime),
            EmploymentType.PartTime to stringResource(Android254Strings.JobsEmploymentPartTime),
            EmploymentType.Contract to stringResource(Android254Strings.JobsEmploymentContract),
            EmploymentType.Internship to stringResource(Android254Strings.JobsEmploymentInternship),
        )
    val workModeChips =
        listOf(
            WorkMode.Remote to stringResource(Android254Strings.JobsWorkModeRemote),
            WorkMode.Hybrid to stringResource(Android254Strings.JobsWorkModeHybrid),
            WorkMode.Onsite to stringResource(Android254Strings.JobsWorkModeOnsite),
        )
    LazyRow(
        state = listState,
        modifier = modifier.bleedHorizontally(bleed),
        contentPadding = PaddingValues(horizontal = bleed),
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        employmentChips.forEach { (type, label) ->
            item(key = type.name) {
                Chip(
                    label = label,
                    onClick = { onToggleEmploymentType(type) },
                    style = ChipStyle.Filter,
                    selected = type in filters.employmentTypes,
                )
            }
        }
        workModeChips.forEach { (mode, label) ->
            item(key = mode.name) {
                Chip(
                    label = label,
                    onClick = { onToggleWorkMode(mode) },
                    style = ChipStyle.Filter,
                    selected = mode in filters.workModes,
                )
            }
        }
    }
}

/** Lets a child be [bleed] wider on each side than the padding its parent gives it. */
private fun Modifier.bleedHorizontally(bleed: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = bleed.roundToPx() * 2
        val placeable = measurable.measure(constraints.offset(horizontal = extra))
        layout(constraints.maxWidth, placeable.height) {
            placeable.place(-extra / 2, 0)
        }
    }

/** The "For your topics" section, or nothing for [ForYouState.Hidden]. */
internal fun LazyListScope.forYouItems(
    forYou: ForYouState,
    myTopics: List<Topic>,
    savedIds: Set<JobId>,
    onSeeAll: () -> Unit,
    onUpdateTopics: () -> Unit,
    onToggleSave: (JobId) -> Unit,
    openedCard: String?,
    onOpen: (JobId) -> Unit,
) {
    if (forYou == ForYouState.Hidden) {
        return
    }
    item(key = "for-you-header") {
        SectionHeader(
            overline = myTopics.joinToString(TOPIC_SEPARATOR) { it.name.uppercase() },
            title = stringResource(Android254Strings.JobsForYouTitle),
            actionLabel = stringResource(Android254Strings.JobsForYouSeeAll),
            onAction = onSeeAll,
        )
    }
    when (forYou) {
        ForYouState.Hidden -> {}

        ForYouState.Loading -> {
            item(key = "for-you-loading") { JobCardSkeleton() }
        }

        is ForYouState.Jobs -> {
            items(forYou.jobs, key = { forYouCardKey(it.id) }) { card ->
                JobCardItem(
                    card = card,
                    shared = openedCard == forYouCardKey(card.id),
                    saved = card.id in savedIds,
                    onToggleSave = { onToggleSave(card.id) },
                    onOpen = { onOpen(card.id) },
                )
            }
        }

        ForYouState.NoMatches -> {
            item(key = "for-you-none") {
                Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
                    InlineNote(
                        title = stringResource(Android254Strings.JobsForYouNoneTitle),
                        text = stringResource(Android254Strings.JobsForYouNoneBody, topicNames(myTopics.map { it.name })),
                    )
                    Button(
                        text = stringResource(Android254Strings.JobsUpdateTopics),
                        onClick = onUpdateTopics,
                        style = ButtonStyle.Text,
                    )
                }
            }
        }
    }
}

/** "A", "A or B" or "A, B or C". */
@Composable
private fun topicNames(names: List<String>): String =
    if (names.size < 2) {
        names.firstOrNull().orEmpty()
    } else {
        stringResource(Android254Strings.JobsTopicsOr, names.dropLast(1).joinToString(", "), names.last())
    }

/** The "KENYA & REMOTE" overline and the open roles count. */
@Composable
internal fun OpenRolesHeader(
    count: Int?,
    modifier: Modifier = Modifier,
) {
    SectionHeader(
        overline = stringResource(Android254Strings.JobsListOverline),
        title =
            if (count != null) {
                stringResource(Android254Strings.JobsOpenRoles, count)
            } else {
                stringResource(Android254Strings.JobsOpenRolesUnknown)
            },
        modifier = modifier,
    )
}

/** A job card, followed by the hiring promo when [promoAfter]. */
@Composable
internal fun JobListEntry(
    card: JobCardModel,
    saved: Boolean,
    promoAfter: Boolean,
    shared: Boolean,
    onToggleSave: () -> Unit,
    onOpen: () -> Unit,
    onPostRole: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.stackGap)) {
        JobCardItem(card = card, saved = saved, shared = shared, onToggleSave = onToggleSave, onOpen = onOpen)
        if (promoAfter) {
            PromoCard(
                overline = stringResource(Android254Strings.JobsPromoOverline).uppercase(),
                title = stringResource(Android254Strings.JobsPromoTitle),
                body = stringResource(Android254Strings.JobsPromoBody),
                actionLabel = stringResource(Android254Strings.JobsPromoAction),
                onAction = onPostRole,
                icon = Android254Icons.Work,
                badge = {
                    StatusBadge(
                        label = stringResource(Android254Strings.JobsPromoBadge),
                        tone = StatusBadgeTone.Warning,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun JobCardItem(
    card: JobCardModel,
    saved: Boolean,
    shared: Boolean,
    onToggleSave: () -> Unit,
    onOpen: () -> Unit,
) {
    JobCard(
        title = card.title,
        companyLine = card.companyLine,
        tags = card.tags,
        highlightedTag = card.highlightedTag,
        salary = card.salary,
        postedAge = card.postedAge,
        saved = saved,
        onToggleSave = onToggleSave,
        onClick = onOpen,
        logoUrl = card.logoUrl,
        logoInitials = card.logoInitials,
        featuredLabel =
            if (card.featured) {
                stringResource(Android254Strings.JobsFeaturedLabel)
            } else {
                null
            },
        verified = card.verified,
        // Only the card that was opened carries the keys: the same job can sit in both sections.
        logoModifier = Modifier.sharedMorph(jobLogoKey(card.id).takeIf { shared }, SharedMorphKind.Bounds),
        titleModifier = Modifier.sharedMorph(jobTitleKey(card.id).takeIf { shared }, SharedMorphKind.Text),
    )
}

/** The list's footer while the next page loads, or a retry when it failed. */
internal fun LazyListScope.appendFooterItem(
    append: LoadState,
    onRetry: () -> Unit,
) {
    when (append) {
        is LoadState.Loading -> {
            item(key = "append-loading") { JobCardSkeleton() }
        }

        is LoadState.Error -> {
            item(key = "append-error") {
                Button(
                    text = stringResource(Android254Strings.JobsTryAgain),
                    onClick = onRetry,
                    style = ButtonStyle.Text,
                )
            }
        }

        is LoadState.NotLoading -> {}
    }
}

/** What replaces the lists: skeleton cards while loading, or a centred message. */
internal fun LazyListScope.boardMessageItems(
    message: BoardMessage,
    onClear: () -> Unit,
    onRetry: () -> Unit,
) {
    when (message) {
        BoardMessage.Loading -> {
            items(SKELETON_CARDS, key = { "skeleton-$it" }) { JobCardSkeleton() }
        }

        is BoardMessage.NoResults -> {
            item(key = MESSAGE_KEY) {
                StateMessage(
                    type = StateMessageType.Empty,
                    title = noResultsTitle(message.title),
                    body = stringResource(Android254Strings.JobsNoResultsBody),
                    icon = Android254Icons.Search,
                    actionLabel = stringResource(Android254Strings.JobsNoResultsAction),
                    onAction = onClear,
                )
            }
        }

        is BoardMessage.Error -> {
            item(key = MESSAGE_KEY) {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.JobsErrorTitle),
                    body = failureText(message.unreachable, whenOffline = Android254Strings.JobsErrorBody),
                    actionLabel = stringResource(Android254Strings.JobsTryAgain),
                    onAction = onRetry,
                )
            }
        }

        BoardMessage.Offline -> {
            item(key = MESSAGE_KEY) {
                StateMessage(
                    type = StateMessageType.Offline,
                    title = stringResource(Android254Strings.JobsOfflineTitle),
                    body = stringResource(Android254Strings.JobsOfflineBody),
                    actionLabel = stringResource(Android254Strings.JobsTryAgain),
                    onAction = onRetry,
                )
            }
        }
    }
}

@Composable
private fun noResultsTitle(title: NoResultsTitle): String =
    when (title) {
        is NoResultsTitle.TypeAndQuery -> {
            val type =
                when (title.type) {
                    EmploymentType.FullTime -> stringResource(Android254Strings.JobsEmploymentFullTime)
                    EmploymentType.PartTime -> stringResource(Android254Strings.JobsEmploymentPartTime)
                    EmploymentType.Contract -> stringResource(Android254Strings.JobsEmploymentContract)
                    EmploymentType.Internship -> stringResource(Android254Strings.JobsEmploymentInternship)
                }
            stringResource(Android254Strings.JobsNoResultsTitleTypeQuery, type.lowercase(), title.query)
        }

        is NoResultsTitle.Query -> {
            stringResource(Android254Strings.JobsNoResultsTitleQuery, title.query)
        }

        NoResultsTitle.Filters -> {
            stringResource(Android254Strings.JobsNoResultsTitleFilters)
        }
    }

/** A loading placeholder shaped like a job card. */
@Composable
private fun JobCardSkeleton() {
    val spacing = Android254Theme.spacing
    Android254Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.space12)) {
            Skeleton(Modifier.fillMaxWidth(SKELETON_OVERLINE_WIDTH).height(spacing.space12))
            Skeleton(Modifier.fillMaxWidth(SKELETON_TITLE_WIDTH).height(spacing.space20))
            Skeleton(Modifier.fillMaxWidth(SKELETON_SUBTITLE_WIDTH).height(spacing.space12))
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap)) {
                repeat(SKELETON_CARDS) { Skeleton(Modifier.size(spacing.space32), shape = CircleShape) }
            }
            Skeleton(Modifier.fillMaxWidth().height(spacing.space40), shape = Android254Theme.shapes.pill)
        }
    }
}
