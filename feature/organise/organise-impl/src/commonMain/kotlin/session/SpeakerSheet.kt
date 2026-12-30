package ke.kotlinke.android254.feature.organise.impl.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.organiser.models.SessionSpeakerDomain
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SearchField
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionFormEvent
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionSpeaker
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 3

internal data class SpeakerMatch(
    val id: MemberId,
    val name: String,
    val supporting: String,
    val avatarUrl: String?,
)

internal sealed interface SpeakerResults {
    data object Idle : SpeakerResults

    data object Loading : SpeakerResults

    data object Failed : SpeakerResults

    data class Found(
        val members: List<SpeakerMatch>,
    ) : SpeakerResults
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpeakerSheet(
    query: String,
    results: SpeakerResults,
    onEvent: (SessionFormEvent) -> Unit,
    onRetry: () -> Unit,
) {
    Android254BottomSheet(
        onDismissRequest = { onEvent(SessionFormEvent.SpeakerSheetClosed) },
        title = stringResource(Android254Strings.OrganiseSessionSpeakerAdd),
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
    ) {
        SpeakerSheetBody(query = query, results = results, onEvent = onEvent, onRetry = onRetry)
    }
}

@Composable
private fun SpeakerSheetBody(
    query: String,
    results: SpeakerResults,
    onEvent: (SessionFormEvent) -> Unit,
    onRetry: () -> Unit,
) {
    val spacing = Android254Theme.spacing
    val name = query.trim()
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        SearchField(
            query = query,
            onQueryChange = { onEvent(SessionFormEvent.SpeakerQueryChanged(it)) },
            placeholder = stringResource(Android254Strings.OrganiseSessionSpeakerHint),
        )
        when (results) {
            SpeakerResults.Idle -> {
                SheetText(stringResource(Android254Strings.OrganiseSessionSpeakerPrompt))
            }

            SpeakerResults.Loading -> {
                repeat(SKELETON_ROWS) { SkeletonListItem() }
            }

            SpeakerResults.Failed -> {
                InlineNote(
                    text = stringResource(Android254Strings.OrganiseSessionSpeakerError),
                    tone = InlineNoteTone.Error,
                    actionLabel = stringResource(Android254Strings.OrganiseTryAgain),
                    onAction = onRetry,
                )
            }

            is SpeakerResults.Found -> {
                if (results.members.isEmpty()) {
                    SheetText(stringResource(Android254Strings.OrganiseSessionSpeakerEmpty))
                }
                results.members.forEach { member ->
                    ListItem(
                        headline = member.name,
                        supporting = member.supporting,
                        leading = { Avatar(name = member.name, model = member.avatarUrl) },
                        onClick = { onEvent(SessionFormEvent.SpeakerPicked(SessionSpeaker(member.name, SessionSpeakerDomain.FromMember(member.id)))) },
                    )
                }
            }
        }
        if (name.isNotEmpty()) {
            ListItem(
                headline = stringResource(Android254Strings.OrganiseSessionSpeakerNamed, name),
                supporting = stringResource(Android254Strings.OrganiseSessionSpeakerNamedNote),
                leading = { ListItemIcon(icon = Android254Icons.Add) },
                onClick = { onEvent(SessionFormEvent.SpeakerPicked(SessionSpeaker(name, SessionSpeakerDomain.Named(name)))) },
            )
        }
    }
}

@Composable
private fun SheetText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private data class SpeakerSheetSample(
    val query: String,
    val results: SpeakerResults,
)

private class SpeakerSheetPreviewProvider : PreviewParameterProvider<SpeakerSheetSample> {
    private val query = "Brian"
    private val brian = SpeakerMatch(MemberId("brian"), "Brian Otieno", "Kotlin Multiplatform engineer", null)

    override val values =
        sequenceOf(
            SpeakerSheetSample("", SpeakerResults.Idle),
            SpeakerSheetSample(query, SpeakerResults.Found(listOf(brian))),
            SpeakerSheetSample("Jane Doe", SpeakerResults.Found(emptyList())),
            SpeakerSheetSample(query, SpeakerResults.Loading),
            SpeakerSheetSample(query, SpeakerResults.Failed),
        )
}

@Android254ComponentPreviews
@Composable
private fun SpeakerSheetPreview(
    @PreviewParameter(SpeakerSheetPreviewProvider::class) sample: SpeakerSheetSample,
) {
    ComponentPreviewWrapper {
        BottomSheetContent(
            title = stringResource(Android254Strings.OrganiseSessionSpeakerAdd),
            onClose = {},
            closeContentDescription = stringResource(Android254Strings.TopBarClose),
        ) {
            SpeakerSheetBody(query = sample.query, results = sample.results, onEvent = {}, onRetry = {})
        }
    }
}
