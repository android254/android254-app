package ke.kotlinke.android254.feature.people.impl.connect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

private const val NOTE_MAX_LENGTH = 200

@Composable
fun ConnectRequestSheetContent(
    firstName: String,
    sharedTopicsLine: String?,
    note: String,
    onNoteChange: (String) -> Unit,
    sending: Boolean,
    failed: Boolean,
    offline: Boolean,
    onSend: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    BottomSheetContent(
        title = stringResource(Android254Strings.PeopleConnectTitle, firstName),
        onClose = onCancel,
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
        modifier = modifier,
    ) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
        ) {
            if (sharedTopicsLine != null) {
                Text(
                    text = sharedTopicsLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextField(
                value = note,
                onValueChange = onNoteChange,
                label = stringResource(Android254Strings.PeopleConnectNoteLabel),
                modifier = Modifier.fillMaxWidth(),
                supportingText = stringResource(Android254Strings.PeopleConnectNoteSupport),
                singleLine = false,
                minLines = 4,
                maxLength = NOTE_MAX_LENGTH,
                placeholder = stringResource(Android254Strings.PeopleConnectNotePlaceholder),
            )
            Text(
                text = stringResource(Android254Strings.PeopleConnectNotice, firstName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (failed) {
                InlineNote(
                    text = failureText(offline, whenOffline = Android254Strings.PeopleConnectFailedBody),
                    tone = InlineNoteTone.Error,
                )
            }
        }
        Row(
            Modifier.padding(top = spacing.stackGap),
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            Button(
                text = stringResource(Android254Strings.PeopleConnectCancel),
                onClick = onCancel,
                style = ButtonStyle.Outlined,
                modifier = Modifier.weight(1f),
            )
            Button(
                text =
                    if (failed) {
                        stringResource(Android254Strings.PeopleTryAgain)
                    } else {
                        stringResource(Android254Strings.PeopleConnectSend)
                    },
                onClick = onSend,
                enabled = !sending,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

internal data class ConnectRequestSample(
    val note: String,
    val sharedTopicsLine: String?,
    val sending: Boolean,
    val failed: Boolean,
    val offline: Boolean = false,
)

private class ConnectRequestPreviewProvider : PreviewParameterProvider<ConnectRequestSample> {
    private val sharedTopics = "3 topics in common · Kotlin, Compose, KMP"
    private val previewNote = "Loved your coroutines talk. I'd like to swap notes on KMP."

    override val values: Sequence<ConnectRequestSample> =
        sequenceOf(
            ConnectRequestSample(note = "", sharedTopicsLine = sharedTopics, sending = false, failed = false),
            ConnectRequestSample(
                note = previewNote,
                sharedTopicsLine = sharedTopics,
                sending = false,
                failed = false,
            ),
            ConnectRequestSample(
                note = previewNote,
                sharedTopicsLine = sharedTopics,
                sending = true,
                failed = false,
            ),
            ConnectRequestSample(
                note = previewNote,
                sharedTopicsLine = sharedTopics,
                sending = false,
                failed = true,
            ),
            ConnectRequestSample(
                note = previewNote,
                sharedTopicsLine = sharedTopics,
                sending = false,
                failed = true,
                offline = true,
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun ConnectRequestSheetContentPreview(
    @PreviewParameter(ConnectRequestPreviewProvider::class) sample: ConnectRequestSample,
) {
    ComponentPreviewWrapper {
        ConnectRequestSheetContent(
            firstName = "Wanjiru",
            sharedTopicsLine = sample.sharedTopicsLine,
            note = sample.note,
            onNoteChange = {},
            sending = sample.sending,
            failed = sample.failed,
            offline = sample.offline,
            onSend = {},
            onCancel = {},
        )
    }
}
