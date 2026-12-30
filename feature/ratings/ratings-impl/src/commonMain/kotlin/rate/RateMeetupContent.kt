package ke.kotlinke.android254.feature.ratings.impl.rate

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ratings.models.MAX_RATING_COMMENT_LENGTH
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingDomain
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.RatingFaces
import ke.kotlinke.android254.core.ui.components.SegmentedButton
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel.RateMeetupEvent
import ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel.RateMeetupPhase
import ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel.RateMeetupUiState
import ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel.TalkRow
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 3
private const val TALK_COMMENT_LINES = 2
private const val COMMENT_LINES = 4
private const val SHORT_LINE = 0.5f

@Composable
internal fun RateMeetupContent(
    state: RateMeetupUiState,
    onEvent: (RateMeetupEvent) -> Unit,
    onClose: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.RateTitle),
                onBack = onClose,
                navigationIcon = Android254Icons.Close,
                navigationDescription = stringResource(Android254Strings.TopBarClose),
            )
        },
        bottomBar = {
            if (state.phase == RateMeetupPhase.Form) {
                RateMeetupActionBar(state, onEvent)
            }
        },
    ) { padding ->
        val spacing = Android254Theme.spacing
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space8)),
            verticalArrangement = Arrangement.spacedBy(spacing.space32),
        ) {
            when (state.phase) {
                RateMeetupPhase.Loading -> RateMeetupSkeleton()
                RateMeetupPhase.Failed -> RateMeetupError(offline = state.offline, onRetry = { onEvent(RateMeetupEvent.RetryClicked) })
                RateMeetupPhase.Closed -> RatingsClosed(onBackToHome)
                RateMeetupPhase.Form -> RateMeetupForm(state, onEvent)
                RateMeetupPhase.Thanks -> RateMeetupThanks(firstName = state.firstName, speakers = state.thankedSpeakers, onBackToHome = onBackToHome)
            }
        }
    }
}

@Composable
private fun RateMeetupActionBar(
    state: RateMeetupUiState,
    onEvent: (RateMeetupEvent) -> Unit,
) {
    BottomActionBar(
        secondaryLabel = stringResource(Android254Strings.RateSkip),
        onSecondary = { onEvent(RateMeetupEvent.SkipClicked) },
        primaryLabel =
            when {
                state.sending -> stringResource(Android254Strings.RateSending)
                state.ratingCount == 0 -> stringResource(Android254Strings.RateSendFeedback)
                else -> pluralStringResource(Android254Strings.RateSend, state.ratingCount, state.ratingCount)
            },
        onPrimary = { onEvent(RateMeetupEvent.SendClicked) },
        primaryEnabled = state.canSend,
        primaryTrailingIcon = null,
        secondaryStyle = ButtonStyle.Text,
        secondaryEnabled = !state.sending,
    )
}

@Composable
private fun RateMeetupForm(
    state: RateMeetupUiState,
    onEvent: (RateMeetupEvent) -> Unit,
) {
    val enabled = !state.sending
    RateMeetupHeader(state.eventTitle)
    state.talks.forEach { talk -> TalkRating(talk, enabled, onEvent) }
    RatingRow(
        meta = stringResource(Android254Strings.RateMeetupMeta),
        title = stringResource(Android254Strings.RateMeetupTitle),
        stars = state.meetup.stars,
        enabled = enabled,
        onRate = { onEvent(RateMeetupEvent.MeetupRated(it)) },
    )
    TextField(
        value = state.meetup.comment.orEmpty(),
        onValueChange = { onEvent(RateMeetupEvent.CommentChanged(it)) },
        label = stringResource(Android254Strings.RateCommentLabel),
        placeholder = stringResource(Android254Strings.RateCommentPlaceholder),
        supportingText = stringResource(Android254Strings.RateCommentNote),
        singleLine = false,
        minLines = COMMENT_LINES,
        maxLength = MAX_RATING_COMMENT_LENGTH,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    FirstMeetupQuestion(answer = state.meetup.firstMeetup, onAnswer = { onEvent(RateMeetupEvent.FirstMeetupAnswered(it)) })
}

@Composable
private fun RateMeetupHeader(eventTitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
        Text(
            text = eventTitle.uppercase(),
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(Android254Strings.RateHeading),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(Android254Strings.RateBody),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TalkRating(
    talk: TalkRow,
    enabled: Boolean,
    onEvent: (RateMeetupEvent) -> Unit,
) {
    val who = talk.speakerNames.joinToString().ifEmpty { stringResource(Android254Strings.RateOrganisers) }
    Column {
        RatingRow(
            meta = "${talk.time} · $who",
            title = talk.title,
            stars = talk.stars,
            enabled = enabled,
            onRate = { onEvent(RateMeetupEvent.TalkRated(talk.sessionId, it)) },
        )
        AnimatedVisibility(visible = talk.stars != null) {
            TextField(
                value = talk.comment,
                onValueChange = { onEvent(RateMeetupEvent.TalkCommentChanged(talk.sessionId, it)) },
                label = stringResource(Android254Strings.RateTalkCommentLabel),
                placeholder = stringResource(Android254Strings.RateTalkCommentPlaceholder),
                supportingText = stringResource(Android254Strings.RateTalkCommentNote),
                singleLine = false,
                minLines = TALK_COMMENT_LINES,
                maxLength = MAX_RATING_COMMENT_LENGTH,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().padding(top = Android254Theme.spacing.space12),
            )
        }
    }
}

@Composable
private fun RatingRow(
    meta: String,
    title: String,
    stars: Int?,
    enabled: Boolean,
    onRate: (Int?) -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
        Text(
            text = meta.uppercase(),
            style = Android254Theme.monoTypography.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        RatingFaces(stars = stars, onRate = onRate, enabled = enabled, modifier = Modifier.padding(top = spacing.space4))
    }
}

@Composable
private fun FirstMeetupQuestion(
    answer: Boolean?,
    onAnswer: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        Text(
            text = stringResource(Android254Strings.RateFirstMeetup),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        SegmentedButton(
            options = listOf(stringResource(Android254Strings.RateYes), stringResource(Android254Strings.RateNo)),
            selectedIndex =
                when (answer) {
                    true -> 0
                    false -> 1
                    null -> null
                },
            onSelect = { onAnswer(it == 0) },
        )
    }
}

@Composable
private fun RateMeetupSkeleton() {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    repeat(SKELETON_ROWS) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
            Skeleton(Modifier.fillMaxWidth(SHORT_LINE).height(sizes.skeletonLineSmall))
            Skeleton(Modifier.fillMaxWidth().height(sizes.skeletonLineLarge))
            Skeleton(Modifier.fillMaxWidth().height(sizes.ratingFaceTile), shape = Android254Theme.shapes.tile)
        }
    }
}

@Composable
private fun RateMeetupError(
    offline: Boolean,
    onRetry: () -> Unit,
) {
    StateMessage(
        type = StateMessageType.Error,
        title = stringResource(Android254Strings.RateErrorTitle),
        body = failureText(offline, whenOffline = Android254Strings.RateErrorOffline),
        actionLabel = stringResource(Android254Strings.RateTryAgain),
        onAction = onRetry,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RatingsClosed(onBackToHome: () -> Unit) {
    StateMessage(
        type = StateMessageType.Empty,
        title = stringResource(Android254Strings.RateClosedTitle),
        body = stringResource(Android254Strings.RateClosedBody),
        icon = Android254Icons.Schedule,
        actionLabel = stringResource(Android254Strings.RateBackHome),
        onAction = onBackToHome,
        modifier = Modifier.fillMaxWidth(),
    )
}

private val previewForm =
    RateMeetupUiState(
        phase = RateMeetupPhase.Form,
        eventTitle = "Nairobi meetup: January 2027",
        talks =
            listOf(
                TalkRow("talk-1", "09:15", listOf("Amina Yusuf"), "Compose previews that earn their place", stars = 4, comment = ""),
                TalkRow("talk-2", "10:00", listOf("Faith Achieng", "Joseph Mutua"), "Testing shared Kotlin code", stars = null, comment = ""),
                TalkRow("talk-3", "10:45", emptyList(), "Lightning talks & open Q&A", stars = null, comment = ""),
            ),
        firstName = "Njeri",
    )

private class RateMeetupPreviewProvider : PreviewParameterProvider<RateMeetupUiState> {
    override val values =
        sequenceOf(
            previewForm,
            previewForm.copy(talks = previewForm.talks.map { it.copy(stars = null) }),
            previewForm.copy(talks = emptyList(), meetup = MeetupRatingDomain(stars = 5, comment = "A mic for the back row.", firstMeetup = false)),
            previewForm.copy(sending = true),
            previewForm.copy(phase = RateMeetupPhase.Thanks),
            previewForm.copy(phase = RateMeetupPhase.Thanks, talks = emptyList(), firstName = null),
            previewForm.copy(phase = RateMeetupPhase.Closed),
            RateMeetupUiState(),
            RateMeetupUiState(phase = RateMeetupPhase.Failed, offline = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun RateMeetupContentPreview(
    @PreviewParameter(RateMeetupPreviewProvider::class) state: RateMeetupUiState,
) {
    ScreenPreviewWrapper {
        RateMeetupContent(state = state, onEvent = {}, onClose = {}, onBackToHome = {})
    }
}
