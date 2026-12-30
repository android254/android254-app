package ke.kotlinke.android254.feature.organise.impl.updates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.events.models.EVENT_UPDATE_MAX_LENGTH
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.components.UpdateCard
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.organise.impl.loadFailedBody
import ke.kotlinke.android254.feature.organise.impl.updates.viewmodel.MeetupUpdatesEvent
import ke.kotlinke.android254.feature.organise.impl.updates.viewmodel.MeetupUpdatesUiState
import ke.kotlinke.android254.feature.organise.impl.updates.viewmodel.SentUpdate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 3
private const val TEXT_LINES = 4

@Composable
internal fun MeetupUpdatesContent(
    state: MeetupUpdatesUiState,
    onEvent: (MeetupUpdatesEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(
        modifier = modifier.imePadding(),
        topBar = { TopBar(title = stringResource(Android254Strings.UpdatesTitle), onBack = onBack) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space16),
            verticalArrangement = Arrangement.spacedBy(spacing.space24),
        ) {
            when {
                state.loading -> {
                    repeat(SKELETON_ROWS) { SkeletonListItem() }
                }

                state.failed -> {
                    StateMessage(
                        type = StateMessageType.Error,
                        title = stringResource(Android254Strings.OrganiseUpdatesError),
                        body = loadFailedBody(state.offline),
                        actionLabel = stringResource(Android254Strings.OrganiseTryAgain),
                        onAction = { onEvent(MeetupUpdatesEvent.RetryClicked) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                else -> {
                    UpdateForm(state = state, onEvent = onEvent)
                    SentUpdates(state.sent)
                }
            }
        }
    }
    if (state.confirming) {
        ConfirmDialog(
            title = stringResource(Android254Strings.OrganiseUpdatesConfirmTitle),
            body =
                when (state.audienceCount) {
                    0 -> stringResource(Android254Strings.OrganiseUpdatesConfirmNobody)
                    else -> pluralStringResource(Android254Strings.OrganiseUpdatesConfirmBody, state.audienceCount, state.audienceCount)
                },
            confirmLabel = stringResource(Android254Strings.OrganiseUpdatesConfirm),
            dismissLabel = stringResource(Android254Strings.OrganiseNotNow),
            onConfirm = { onEvent(MeetupUpdatesEvent.SendConfirmed) },
            onDismiss = { onEvent(MeetupUpdatesEvent.SendDismissed) },
        )
    }
}

@Composable
private fun UpdateForm(
    state: MeetupUpdatesUiState,
    onEvent: (MeetupUpdatesEvent) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        TextField(
            value = state.text,
            onValueChange = { onEvent(MeetupUpdatesEvent.TextChanged(it)) },
            label = stringResource(Android254Strings.OrganiseUpdatesLabel),
            supportingText = stringResource(Android254Strings.OrganiseUpdatesNotePeople),
            singleLine = false,
            minLines = TEXT_LINES,
            enabled = !state.sending,
            maxLength = EVENT_UPDATE_MAX_LENGTH,
            placeholder = stringResource(Android254Strings.OrganiseUpdatesPlaceholder),
        )
        Button(
            text =
                when (state.sending) {
                    true -> stringResource(Android254Strings.OrganiseUpdatesSending)
                    false -> stringResource(Android254Strings.OrganiseUpdatesSend)
                },
            onClick = { onEvent(MeetupUpdatesEvent.SendClicked) },
            enabled = state.canSend,
        )
    }
}

@Composable
private fun SentUpdates(sent: List<SentUpdate>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(title = stringResource(Android254Strings.OrganiseUpdatesEarlier))
        if (sent.isEmpty()) {
            Text(
                text = stringResource(Android254Strings.OrganiseUpdatesNone),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        sent.forEach { UpdateCard(text = it.text, sentAt = it.sentAt) }
    }
}

private class MeetupUpdatesPreviewProvider : PreviewParameterProvider<MeetupUpdatesUiState> {
    private val sent =
        listOf(
            SentUpdate("upd_2", "Tea is ready next to reception.", "23 Jan, 10:40 AM"),
            SentUpdate("upd_1", "We’ve moved to Hall B, on the second floor.", "23 Jan, 9:14 AM"),
        )

    private val written = MeetupUpdatesUiState(loading = false, audienceCount = 42, text = "The Wi-Fi password changed.", sent = sent)

    override val values =
        sequenceOf(
            MeetupUpdatesUiState(loading = false, audienceCount = 42),
            written,
            written.copy(sending = true),
            written.copy(confirming = true),
            MeetupUpdatesUiState(),
            MeetupUpdatesUiState(loading = false, failed = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun MeetupUpdatesContentPreview(
    @PreviewParameter(MeetupUpdatesPreviewProvider::class) state: MeetupUpdatesUiState,
) {
    ScreenPreviewWrapper {
        MeetupUpdatesContent(state = state, onEvent = {}, onBack = {})
    }
}
