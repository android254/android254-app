package ke.kotlinke.android254.feature.profile.impl.topics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.MAX_CUSTOM_TOPICS
import ke.kotlinke.android254.core.domain.people.MAX_TOPICS
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.SearchField
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.profile.impl.topics.viewmodel.EditTopicsEvent
import ke.kotlinke.android254.feature.profile.impl.topics.viewmodel.EditTopicsProblem
import ke.kotlinke.android254.feature.profile.impl.topics.viewmodel.EditTopicsUiState
import ke.kotlinke.android254.feature.profile.impl.topics.viewmodel.TopicGroup
import ke.kotlinke.android254.feature.profile.impl.topics.viewmodel.TopicGroupKind
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ColumnScope.EditTopicsSheetBody(
    state: EditTopicsUiState,
    onEvent: (EditTopicsEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(
        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        Text(
            text = stringResource(Android254Strings.TopicsSheetBody),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SearchField(
            query = state.query,
            onQueryChange = { onEvent(EditTopicsEvent.QueryChanged(it)) },
            placeholder = stringResource(Android254Strings.TopicsSheetSearch),
            modifier = Modifier.fillMaxWidth(),
        )
        SelectionRow(
            count = state.selectedCount,
            canReset = state.changed,
            onReset = { onEvent(EditTopicsEvent.ResetClicked) },
        )
        state.addable?.let { name ->
            Chip(
                label = stringResource(Android254Strings.TopicsSheetAdd, name),
                onClick = { onEvent(EditTopicsEvent.AddClicked) },
                style = ChipStyle.Assist,
                leadingIcon = Android254Icons.Add,
            )
        }
        if (state.nameInvalid) {
            Text(
                text = stringResource(Android254Strings.TopicsSheetNameInvalid),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.loading) {
            SkeletonListItem()
        } else {
            state.groups.forEach { group ->
                TopicGroupSection(group = group, onToggle = { onEvent(EditTopicsEvent.TopicToggled(it)) })
            }
        }
    }
    state.problem?.let { problem ->
        InlineNote(
            text = problem.message(),
            modifier = Modifier.fillMaxWidth().padding(top = spacing.space16),
            tone = InlineNoteTone.Error,
        )
    }
    Button(
        text = stringResource(Android254Strings.TopicsSheetSave),
        onClick = { onEvent(EditTopicsEvent.SaveClicked) },
        modifier = Modifier.fillMaxWidth().padding(top = spacing.space16),
        enabled = !state.loading && !state.saving,
    )
}

@Composable
private fun SelectionRow(
    count: Int,
    canReset: Boolean,
    onReset: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
    ) {
        Text(
            text = pluralStringResource(Android254Strings.TopicsSheetSelected, count, count),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Button(
            text = stringResource(Android254Strings.TopicsSheetReset),
            onClick = onReset,
            style = ButtonStyle.Text,
            enabled = canReset,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicGroupSection(
    group: TopicGroup,
    onToggle: (String) -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        Text(
            text = stringResource(group.kind.label()),
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
            group.choices.forEach { choice ->
                Chip(
                    label = choice.name,
                    onClick = { onToggle(choice.name) },
                    style = ChipStyle.Filter,
                    selected = choice.selected,
                )
            }
        }
    }
}

private fun TopicGroupKind.label(): StringResource =
    when (this) {
        TopicGroupKind.Mine -> Android254Strings.TopicsSheetMine
        TopicGroupKind.Stack -> Android254Strings.TopicsSheetStack
        TopicGroupKind.Architecture -> Android254Strings.TopicsSheetArchitecture
        TopicGroupKind.Emerging -> Android254Strings.TopicsSheetEmerging
        TopicGroupKind.Other -> Android254Strings.TopicsSheetOther
    }

@Composable
private fun EditTopicsProblem.message(): String =
    when (this) {
        EditTopicsProblem.SaveFailed -> stringResource(Android254Strings.TopicsSheetSaveFailed)
        EditTopicsProblem.ServerFailed -> stringResource(Android254Strings.ServerError)
        EditTopicsProblem.NameRejected -> stringResource(Android254Strings.TopicsSheetNameInvalid)
        EditTopicsProblem.TooManyTopics -> stringResource(Android254Strings.TopicsSheetLimit, MAX_TOPICS)
        EditTopicsProblem.TooManyOwnTopics -> stringResource(Android254Strings.TopicsSheetOwnLimit, MAX_CUSTOM_TOPICS)
    }

private class EditTopicsStateProvider : PreviewParameterProvider<EditTopicsUiState> {
    private val compose = Topic(TopicId("compose"), "Jetpack Compose", TopicCategoryDomain.Stack)
    private val room = Topic(TopicId("room"), "Room & SQLDelight", TopicCategoryDomain.Architecture)
    private val own = Topic(TopicId("own"), "Ktor plugins", isCustom = true)
    private val loaded =
        EditTopicsUiState(
            loading = false,
            catalogue = listOf(compose, room),
            saved = listOf(compose, own),
            selected = setOf(compose.name, own.name),
        )

    override val values: Sequence<EditTopicsUiState> =
        sequenceOf(
            loaded,
            loaded.copy(query = "Gradle plugins"),
            loaded.copy(problem = EditTopicsProblem.SaveFailed),
            loaded.copy(problem = EditTopicsProblem.ServerFailed),
            EditTopicsUiState(),
        )
}

@Android254ScreenPreviews
@Composable
private fun EditTopicsSheetPreview(
    @PreviewParameter(EditTopicsStateProvider::class) state: EditTopicsUiState,
) {
    ScreenPreviewWrapper {
        BottomSheetContent(title = "Update your topics", onClose = {}, closeContentDescription = "Close") {
            EditTopicsSheetBody(state = state, onEvent = {})
        }
    }
}
