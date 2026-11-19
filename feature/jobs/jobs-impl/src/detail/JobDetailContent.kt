package ke.kotlinke.android254.feature.jobs.impl.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.community.JobResponsibility
import ke.kotlinke.android254.core.domain.community.Seniority
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.jobs.impl.board.JobCardModel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Job detail screen: a top bar, then the job (header, closed note, sections), a loading skeleton or an error
 * message, with the Save and Apply bar at the foot once the job has loaded. There is no Share action.
 *
 * @param state what to show.
 * @param onBack goes back to the board, or null beside the board, where no back arrow shows.
 * @param onToggleSave saves or unsaves the job.
 * @param onApply opens the company's application page.
 * @param onBrowseSimilar goes back to the board filtered to this job's topics.
 * @param onRetry reads the job again after an error.
 * @param onOpenSponsor opens the sponsor's website.
 */
@Composable
internal fun JobDetailContent(
    state: JobDetailUiState,
    onBack: (() -> Unit)?,
    onToggleSave: () -> Unit,
    onApply: () -> Unit,
    onBrowseSimilar: () -> Unit,
    onRetry: () -> Unit,
    onOpenSponsor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.JobsDetailTitle), onBack = onBack) },
        bottomBar = {
            if (state is JobDetailUiState.Loaded) {
                JobDetailActionBar(
                    saved = state.saved,
                    closed = state.closed,
                    onToggleSave = onToggleSave,
                    onApply = onApply,
                )
            }
        },
    ) { padding ->
        when (state) {
            JobDetailUiState.Loading -> {
                JobDetailSkeleton(Modifier.padding(padding).padding(top = Android254Theme.spacing.space16))
            }

            JobDetailUiState.Error -> {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.JobsDetailErrorTitle),
                    body = stringResource(Android254Strings.JobsDetailErrorBody),
                    actionLabel = stringResource(Android254Strings.JobsTryAgain),
                    onAction = onRetry,
                    modifier = Modifier.padding(padding).fillMaxSize(),
                )
            }

            is JobDetailUiState.Loaded -> {
                JobDetailBody(
                    state = state,
                    padding = padding,
                    onBrowseSimilar = onBrowseSimilar,
                    onOpenSponsor = onOpenSponsor,
                )
            }
        }
    }
}

@Composable
private fun JobDetailBody(
    state: JobDetailUiState.Loaded,
    padding: PaddingValues,
    onBrowseSimilar: () -> Unit,
    onOpenSponsor: () -> Unit,
) {
    val spacing = Android254Theme.spacing
    val card = state.card
    val company = card.companyLine.substringBefore(COMPANY_SEPARATOR)
    val seniority = state.seniority?.let { stringResource(it.label()) }
    val closedOn = state.closedOn
    val metaTail =
        if (state.closed && closedOn != null) {
            stringResource(Android254Strings.JobsDetailClosedOn, closedOn.shortLabel())
        } else {
            card.postedAge
        }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                top = padding.calculateTopPadding() + spacing.space16,
                bottom = padding.calculateBottomPadding() + spacing.space24,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
    ) {
        item(key = "header") {
            JobDetailHeader(
                title = card.title,
                company = company,
                logoUrl = card.logoUrl,
                companyLine = card.companyLine,
                verified = card.verified,
                tags = card.tags.take(HEADER_TAGS) + listOfNotNull(seniority),
                highlightedTag = card.highlightedTag,
                metaLine = "${card.salary} · $metaTail",
                jobId = card.id,
            )
        }
        if (state.closed) {
            item(key = "closed") { JobClosedNote(company = company, onBrowseSimilar = onBrowseSimilar) }
        }
        item(key = "about") {
            JobTextSection(title = stringResource(Android254Strings.JobsDetailAboutRole), body = state.description)
        }
        if (state.responsibilities.isNotEmpty()) {
            item(key = "responsibilities") { JobResponsibilitiesSection(state.responsibilities) }
        }
        if (state.topics.isNotEmpty()) {
            item(key = "stack") { JobStackSection(state.topics) }
        }
        if (state.companyAbout != null || state.sponsor != null) {
            item(key = "company") {
                JobCompanySection(
                    company = company,
                    about = state.companyAbout,
                    sponsor = state.sponsor,
                    onOpenSponsor = onOpenSponsor,
                )
            }
        }
    }
}

@Composable
private fun JobDetailActionBar(
    saved: Boolean,
    closed: Boolean,
    onToggleSave: () -> Unit,
    onApply: () -> Unit,
) {
    BottomActionBar(
        secondaryLabel =
            stringResource(
                if (saved) {
                    Android254Strings.JobsDetailSaved
                } else {
                    Android254Strings.JobsDetailSave
                },
            ),
        onSecondary = onToggleSave,
        primaryLabel =
            stringResource(
                if (closed) {
                    Android254Strings.JobsDetailClosedAction
                } else {
                    Android254Strings.JobsDetailApply
                },
            ),
        onPrimary = onApply,
        primaryEnabled = !closed,
        secondaryIcon =
            if (saved) {
                Android254Icons.BookmarkFilled
            } else {
                Android254Icons.Bookmark
            },
        primaryTrailingIcon = Android254Icons.OpenInNew.takeUnless { closed },
    )
}

private fun Seniority.label(): StringResource =
    when (this) {
        Seniority.Junior -> Android254Strings.JobsSeniorityJunior
        Seniority.Mid -> Android254Strings.JobsSeniorityMid
        Seniority.Senior -> Android254Strings.JobsSenioritySenior
        Seniority.Lead -> Android254Strings.JobsSeniorityLead
    }

/** The day and month in capitals, such as "28 JAN". */
private fun LocalDate.shortLabel(): String = "$day ${month.name.take(MONTH_LETTERS)}"

private const val COMPANY_SEPARATOR = " · "
private const val HEADER_TAGS = 2
private const val MONTH_LETTERS = 3

private val previewTopics = listOf("Kotlin", "Jetpack Compose", "KMP", "Coroutines", "Ktor", "SQLDelight").map { Topic(TopicId(it), it) }

private val previewCard =
    JobCardModel(
        id = JobId("kasha"),
        title = "Senior Android Engineer (KMP)",
        companyLine = "Kasha Health · Nairobi, hybrid",
        tags = listOf("Hybrid", "Full-time", "Kotlin"),
        highlightedTag = null,
        salary = "KES 350K – 450K / MO",
        postedAge = "2D AGO",
        logoUrl = null,
        logoInitials = "KH",
        featured = false,
        verified = true,
        closed = false,
    )

private val previewLoaded =
    JobDetailUiState.Loaded(
        card = previewCard,
        seniority = Seniority.Senior,
        description =
            "Scale health delivery across East Africa. You’ll build offline-first features in Kotlin Multiplatform " +
                "for pharmacies with patchy connectivity.",
        responsibilities =
            listOf(
                JobResponsibility("Lead the shared KMP module", "Sync, storage and domain logic for Android and iOS"),
                JobResponsibility("Ship Compose UI", "Own features end to end with design and QA"),
                JobResponsibility("Mentor two engineers", "Code reviews and pairing on architecture"),
            ),
        topics = previewTopics,
        companyAbout = "A Nairobi-based health platform delivering medicines and care to 2 million people across Kenya and Rwanda.",
        sponsor = null,
        closedOn = null,
        closed = false,
        saved = false,
        applyUrl = "https://example.com/apply",
    )

private class JobDetailPreviewProvider : PreviewParameterProvider<JobDetailUiState> {
    override val values: Sequence<JobDetailUiState> =
        sequenceOf(
            previewLoaded,
            previewLoaded.copy(saved = true),
            previewLoaded.copy(
                card = previewCard.copy(featured = true),
                sponsor = SponsorRow("Kasha Health", "https://example.com"),
            ),
            previewLoaded.copy(
                card = previewCard.copy(closed = true),
                closed = true,
                closedOn = LocalDate(2026, 1, 28),
            ),
            JobDetailUiState.Loading,
            JobDetailUiState.Error,
        )
}

@Android254ScreenPreviews
@Composable
private fun JobDetailContentPreview(
    @PreviewParameter(JobDetailPreviewProvider::class) state: JobDetailUiState,
) {
    ScreenPreviewWrapper {
        JobDetailContent(
            state = state,
            onBack = {},
            onToggleSave = {},
            onApply = {},
            onBrowseSimilar = {},
            onRetry = {},
            onOpenSponsor = {},
        )
    }
}

/** The detail beside the board (no back arrow), as at Expanded width. */
@Android254ScreenPreviews
@Composable
private fun JobDetailBesideBoardPreview() {
    ScreenPreviewWrapper {
        JobDetailContent(
            state = previewLoaded,
            onBack = null,
            onToggleSave = {},
            onApply = {},
            onBrowseSimilar = {},
            onRetry = {},
            onOpenSponsor = {},
        )
    }
}
