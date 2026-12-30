package ke.kotlinke.android254.feature.events.impl.session

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.events.impl.session.viewmodel.SessionDetailEvent
import ke.kotlinke.android254.feature.events.impl.session.viewmodel.SessionDetailUiState
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SessionDetailContent(
    state: SessionDetailUiState,
    onEvent: (SessionDetailEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.SessionDetailTitle),
                onBack = onBack,
                actions = {
                    if (state is SessionDetailUiState.Content) {
                        IconButton(
                            icon = Android254Icons.Share,
                            contentDescription = stringResource(Android254Strings.SessionDetailShare),
                            onClick = { onEvent(SessionDetailEvent.ShareClicked) },
                        )
                        IconButton(
                            icon =
                                if (state.saved) {
                                    Android254Icons.BookmarkFilled
                                } else {
                                    Android254Icons.Bookmark
                                },
                            contentDescription =
                                stringResource(
                                    if (state.saved) {
                                        Android254Strings.SessionDetailSaved
                                    } else {
                                        Android254Strings.SessionDetailSave
                                    },
                                ),
                            onClick = { onEvent(SessionDetailEvent.SaveToggled) },
                            selected = state.saved,
                        )
                    }
                },
            )
        },
    ) { padding ->
        when (state) {
            SessionDetailUiState.Loading -> {
                SessionDetailSkeleton(Modifier.padding(padding))
            }

            is SessionDetailUiState.Error -> {
                Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    StateMessage(
                        type = StateMessageType.Error,
                        title = stringResource(Android254Strings.SessionDetailErrorTitle),
                        body = failureText(state.offline, whenOffline = Android254Strings.SessionDetailErrorBody),
                        actionLabel = stringResource(Android254Strings.SessionDetailTryAgain),
                        onAction = { onEvent(SessionDetailEvent.Retry) },
                    )
                }
            }

            is SessionDetailUiState.Content -> {
                SessionDetailLoaded(state, onEvent, Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun SessionDetailLoaded(
    state: SessionDetailUiState.Content,
    onEvent: (SessionDetailEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(PaddingValues(vertical = spacing.space16)),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
    ) {
        val session = state.session
        SessionDetailHeader(
            session = session,
            phase = state.phase,
            number = state.number,
            eventCancelled = state.eventCancelled,
            modifier = Modifier.padding(horizontal = spacing.screenMargin),
        )
        if (state.saveCount > 0) {
            InlineNote(
                text = pluralStringResource(Android254Strings.SessionDetailSaveCount, state.saveCount, state.saveCount),
                icon = Android254Icons.Bookmark,
                modifier = Modifier.padding(horizontal = spacing.screenMargin),
            )
        }
        if (session.speakers.isNotEmpty()) {
            SpeakersSection(session.speakers, onSpeakerClick = { onEvent(SessionDetailEvent.SpeakerClicked(it)) })
        }
        if (session.description.isNotBlank()) {
            AboutSection(session.description)
        }
        if (session.takeaways.isNotEmpty()) {
            TakeawaysSection(session.takeaways)
        }
        if (session.resources.isNotEmpty()) {
            ResourcesSection(session.resources, onResourceClick = { onEvent(SessionDetailEvent.ResourceClicked(it)) })
        }
    }
}

@Composable
private fun SessionDetailSkeleton(modifier: Modifier = Modifier) {
    val spacing = Android254Theme.spacing
    val loadingLabel = stringResource(Android254Strings.SessionDetailLoading)
    Column(
        modifier
            .fillMaxSize()
            .clearAndSetSemantics { contentDescription = loadingLabel }
            .padding(top = spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenMargin)
                .border(Android254Theme.sizes.outlineBorder, MaterialTheme.colorScheme.outlineVariant, Android254Theme.shapes.card)
                .padding(spacing.space16),
            verticalArrangement = Arrangement.spacedBy(spacing.space12),
        ) {
            Skeleton(Modifier.fillMaxWidth(SKELETON_NARROW).height(spacing.space12))
            Skeleton(Modifier.fillMaxWidth(SKELETON_WIDE).height(spacing.space24))
            Skeleton(Modifier.fillMaxWidth(SKELETON_MEDIUM).height(spacing.space16))
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                repeat(SKELETON_CIRCLES) { Skeleton(Modifier.size(spacing.space32), shape = Android254Theme.shapes.pill) }
            }
            Skeleton(Modifier.fillMaxWidth().height(spacing.space48), shape = Android254Theme.shapes.pill)
        }
        Column {
            repeat(SKELETON_ROWS) { SkeletonListItem() }
        }
    }
}

private const val SKELETON_NARROW = 0.3f
private const val SKELETON_WIDE = 0.8f
private const val SKELETON_MEDIUM = 0.5f
private const val SKELETON_CIRCLES = 3
private const val SKELETON_ROWS = 3

private val fullSession =
    previewSession.copy(
        speakers = previewSpeakers,
        takeaways = previewTakeaways,
        resources = previewResources,
    )

private class SessionDetailPreviewProvider : PreviewParameterProvider<SessionDetailUiState> {
    private val content = SessionDetailUiState.Content(previewSession, Phase.Upcoming, number = 1)

    override val values: Sequence<SessionDetailUiState> =
        sequenceOf(
            content,
            content.copy(phase = Phase.Live),
            content.copy(phase = Phase.Ended),
            content.copy(eventCancelled = true),
            content.copy(saved = true),
            content.copy(saveCount = 1),
            SessionDetailUiState.Content(fullSession, Phase.Upcoming, number = 1, saveCount = 12),
            SessionDetailUiState.Loading,
            SessionDetailUiState.Error(offline = true),
            SessionDetailUiState.Error(offline = false),
            SessionDetailUiState.Content(fullSession, Phase.Live, number = 1),
            SessionDetailUiState.Content(previewSession.copy(topics = emptyList()), Phase.Upcoming),
        )
}

@Android254ScreenPreviews
@Composable
private fun SessionDetailContentPreview(
    @PreviewParameter(SessionDetailPreviewProvider::class) state: SessionDetailUiState,
) {
    ScreenPreviewWrapper {
        SessionDetailContent(state = state, onEvent = {}, onBack = {})
    }
}
