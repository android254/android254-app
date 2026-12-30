package ke.kotlinke.android254.feature.ratings.impl.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ratings.models.CommentStatusDomain
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.components.title
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackAnswer
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackBar
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackComment
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackEvent
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackHeader
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackPhase
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackResults
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackTalk
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackUiState
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 3
private const val SHORT_MONTH_LETTERS = 3

@Composable
internal fun FeedbackContent(
    state: FeedbackUiState,
    onEvent: (FeedbackEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title =
        when (state.forTalk) {
            true -> stringResource(Android254Strings.FeedbackTalkBarTitle)
            false -> stringResource(Android254Strings.FeedbackMeetupBarTitle)
        }
    Android254Scaffold(modifier = modifier, topBar = { TopBar(title = title, onBack = onBack) }) { padding ->
        val spacing = Android254Theme.spacing
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space8)),
            verticalArrangement = Arrangement.spacedBy(spacing.space24),
        ) {
            when (state.phase) {
                FeedbackPhase.Loading -> {
                    FeedbackSkeleton()
                }

                FeedbackPhase.Failed -> {
                    FeedbackError(offline = state.offline, onRetry = { onEvent(FeedbackEvent.RetryClicked) })
                }

                FeedbackPhase.NotEnough -> {
                    state.header?.let { FeedbackTitle(it) }
                    NotEnoughRatings(state.forTalk)
                    TalksSection(state.talks, onEvent)
                }

                FeedbackPhase.Ready -> {
                    state.header?.let { FeedbackTitle(it) }
                    state.results?.let { results ->
                        FeedbackNumbers(results)
                        FeedbackBars(results)
                        FeedbackComments(results.comments, state.savingCommentId, onEvent)
                        InlineNote(text = noteFor(state.forTalk, results.screening), icon = Android254Icons.Lock)
                    }
                    TalksSection(state.talks, onEvent)
                }
            }
        }
    }
}

@Composable
private fun noteFor(
    forTalk: Boolean,
    screening: Boolean,
): String =
    when {
        screening -> stringResource(Android254Strings.FeedbackNoteScreening)
        forTalk -> stringResource(Android254Strings.FeedbackNoteTalk)
        else -> stringResource(Android254Strings.FeedbackNoteMeetup)
    }

@Composable
private fun FeedbackTitle(header: FeedbackHeader) {
    val month = header.date.month.title()
    val parts =
        listOfNotNull(
            stringResource(Android254Strings.FeedbackMeetupName, month),
            "${header.date.day} ${month.take(SHORT_MONTH_LETTERS)} ${header.date.year}",
            header.minutes?.let { stringResource(Android254Strings.FeedbackMinutes, it) },
        )
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
        Text(
            text = parts.joinToString(" · ").uppercase(),
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = header.title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun TalksSection(
    talks: List<FeedbackTalk>,
    onEvent: (FeedbackEvent) -> Unit,
) {
    if (talks.isEmpty()) {
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        SectionHeader(title = stringResource(Android254Strings.FeedbackTalksTitle))
        Text(
            text = stringResource(Android254Strings.FeedbackTalksNote),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        talks.forEach { talk ->
            TalkCard(talk, onClick = { onEvent(FeedbackEvent.TalkClicked(talk.sessionId)) })
        }
    }
}

@Composable
private fun TalkCard(
    talk: FeedbackTalk,
    onClick: () -> Unit,
) {
    Android254Card(Modifier.fillMaxWidth(), onClick = onClick, elevated = false) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(talk.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = talk.speakers.ifEmpty { stringResource(Android254Strings.RateOrganisers) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(painterResource(Android254Icons.ChevronRight), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NotEnoughRatings(forTalk: Boolean) {
    StateMessage(
        type = StateMessageType.Empty,
        title =
            when (forTalk) {
                true -> stringResource(Android254Strings.FeedbackEmptyTalkTitle)
                false -> stringResource(Android254Strings.FeedbackEmptyMeetupTitle)
            },
        body = stringResource(Android254Strings.FeedbackEmptyBody),
        icon = Android254Icons.StarFilled,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun FeedbackError(
    offline: Boolean,
    onRetry: () -> Unit,
) {
    StateMessage(
        type = StateMessageType.Error,
        title = stringResource(Android254Strings.FeedbackErrorTitle),
        body = failureText(offline, whenOffline = Android254Strings.RateErrorOffline),
        actionLabel = stringResource(Android254Strings.RateTryAgain),
        onAction = onRetry,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun FeedbackSkeleton() {
    Skeleton(Modifier.fillMaxWidth().height(Android254Theme.sizes.fieldMultilineMinHeight), shape = Android254Theme.shapes.card)
    repeat(SKELETON_ROWS) { SkeletonListItem() }
}

private val previewResults =
    FeedbackResults(
        average = "4.6",
        ratingCount = 58,
        attendedCount = 131,
        firstMeetupCount = null,
        bars =
            listOf(
                FeedbackBar(FeedbackAnswer.LovedIt, people = 40, share = 0.69f),
                FeedbackBar(FeedbackAnswer.Good, people = 13, share = 0.22f),
                FeedbackBar(FeedbackAnswer.Okay, people = 4, share = 0.07f),
                FeedbackBar(FeedbackAnswer.Meh, people = 1, share = 0.02f),
            ),
        comments =
            listOf(
                FeedbackComment("1", "The foldable demo made it click. Would love the repo link pinned in the app.", status = null),
                FeedbackComment("2", "Great pace. Maybe skip the basics next time.", status = null),
            ),
    )

private val previewTalk =
    FeedbackUiState(
        forTalk = true,
        phase = FeedbackPhase.Ready,
        header = FeedbackHeader("Compose previews that earn their place", LocalDate(2027, 1, 23), minutes = 30),
        results = previewResults,
    )

private class FeedbackPreviewProvider : PreviewParameterProvider<FeedbackUiState> {
    override val values =
        sequenceOf(
            previewTalk,
            previewTalk.copy(
                results =
                    previewResults.copy(
                        comments =
                            listOf(
                                FeedbackComment("1", "The foldable demo made it click.", CommentStatusDomain.Pending),
                                FeedbackComment("2", "Great pace.", CommentStatusDomain.Approved),
                                FeedbackComment("3", "Something unkind.", CommentStatusDomain.Hidden),
                            ),
                    ),
                savingCommentId = "1",
            ),
            previewTalk.copy(
                forTalk = false,
                header = FeedbackHeader("Nairobi meetup: January 2027", LocalDate(2027, 1, 23), minutes = null),
                results = previewResults.copy(firstMeetupCount = 12, comments = emptyList()),
                talks = listOf(FeedbackTalk("1", "Compose previews that earn their place", "Amina Yusuf"), FeedbackTalk("2", "Open Q&A", "")),
            ),
            previewTalk.copy(phase = FeedbackPhase.NotEnough),
            FeedbackUiState(forTalk = true),
            FeedbackUiState(forTalk = true, phase = FeedbackPhase.Failed, offline = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun FeedbackContentPreview(
    @PreviewParameter(FeedbackPreviewProvider::class) state: FeedbackUiState,
) {
    ScreenPreviewWrapper {
        FeedbackContent(state = state, onEvent = {}, onBack = {})
    }
}
