package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The content step: the abstract, one to three takeaways, the audience level and the topics. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ContentStep(
    abstract: String,
    abstractError: Boolean,
    takeaways: List<String>,
    takeawaysError: Boolean,
    level: TalkLevel?,
    levelError: Boolean,
    showTopics: Boolean,
    topics: List<Topic>,
    selectedTopics: List<Topic>,
    topicsError: Boolean,
    onAbstractChange: (String) -> Unit,
    onTakeawayChange: (index: Int, text: String) -> Unit,
    onTakeawayAdd: () -> Unit,
    onLevelSelect: (TalkLevel) -> Unit,
    onTopicToggle: (Topic) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val colors = MaterialTheme.colorScheme
    val abstractErrorText = stringResource(Android254Strings.TalksAbstractError).takeIf { abstractError }
    val takeawayErrorText = stringResource(Android254Strings.TalksTakeawaysError)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
        Text(
            text = stringResource(Android254Strings.TalksContentHeadline),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
        )
        Text(
            text = stringResource(Android254Strings.TalksContentIntro),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        )
        TextField(
            value = abstract,
            onValueChange = onAbstractChange,
            label = stringResource(Android254Strings.TalksAbstractLabel),
            supportingText = stringResource(Android254Strings.TalksAbstractTip),
            errorText = abstractErrorText,
            singleLine = false,
            minLines = ABSTRACT_MIN_LINES,
            maxLength = ABSTRACT_MAX,
            modifier = Modifier.fillMaxWidth(),
        )
        Overline(stringResource(Android254Strings.TalksTakeawaysRange))
        Text(
            text = stringResource(Android254Strings.TalksTakeawaysHeading),
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
        )
        takeaways.forEachIndexed { index, text ->
            TextField(
                value = text,
                onValueChange = { onTakeawayChange(index, it) },
                label = stringResource(Android254Strings.TalksTakeawayLabel, index + 1),
                errorText = takeawayErrorText.takeIf { takeawaysError && index == 0 },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (takeaways.size < TAKEAWAYS_MAX) {
            Button(
                text = stringResource(Android254Strings.TalksTakeawaysAdd),
                onClick = onTakeawayAdd,
                style = ButtonStyle.Text,
                leadingIcon = Android254Icons.Add,
            )
        }
        Text(
            text = stringResource(Android254Strings.TalksLevelHeading),
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap), verticalArrangement = Arrangement.spacedBy(spacing.inlineGap)) {
            TalkLevel.entries.forEach { option ->
                Chip(
                    label = stringResource(levelLabel(option)),
                    onClick = { onLevelSelect(option) },
                    style = ChipStyle.Filter,
                    selected = option == level,
                )
            }
        }
        if (levelError) {
            ErrorText(stringResource(Android254Strings.TalksLevelError))
        }
        if (showTopics) {
            TopicsSection(
                topics = topics,
                selectedTopics = selectedTopics,
                topicsError = topicsError,
                onTopicToggle = onTopicToggle,
            )
        }
    }
}

/** The topics picker: pick one to three tracks. The wide layout puts it on the pitch step, and the content step otherwise. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TopicsSection(
    topics: List<Topic>,
    selectedTopics: List<Topic>,
    topicsError: Boolean,
    onTopicToggle: (Topic) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
        Overline(stringResource(Android254Strings.TalksTopicsRange))
        Text(
            text = stringResource(Android254Strings.TalksTopicsHeading),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val limitReached = selectedTopics.size >= TOPICS_MAX
        val limitText = stringResource(Android254Strings.TalksTopicsMaxReached)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap), verticalArrangement = Arrangement.spacedBy(spacing.inlineGap)) {
            topics.forEach { topic ->
                val selected = topic in selectedTopics
                // At the limit, unselected tracks are disabled, and TalkBack says why.
                val blocked = limitReached && !selected
                val chipModifier =
                    if (blocked) {
                        Modifier.semantics { stateDescription = limitText }
                    } else {
                        Modifier
                    }
                Chip(
                    label = topic.name,
                    onClick = { onTopicToggle(topic) },
                    style = ChipStyle.Filter,
                    selected = selected,
                    enabled = !blocked,
                    modifier = chipModifier,
                )
            }
        }
        if (topicsError) {
            ErrorText(stringResource(Android254Strings.TalksTopicsError))
        }
    }
}

@Composable
private fun Overline(text: String) {
    Text(
        text = text,
        style = Android254Theme.monoTypography.overline,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
internal fun ErrorText(text: String) {
    Row(Modifier.fillMaxWidth().padding(top = Android254Theme.spacing.space4)) {
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

private fun levelLabel(level: TalkLevel): StringResource =
    when (level) {
        TalkLevel.Beginner -> Android254Strings.TalksLevelBeginner
        TalkLevel.Intermediate -> Android254Strings.TalksLevelIntermediate
        TalkLevel.Advanced -> Android254Strings.TalksLevelAdvanced
    }

private const val ABSTRACT_MAX = 600
private const val ABSTRACT_MIN_LINES = 4
private const val TAKEAWAYS_MAX = 3
private const val TOPICS_MAX = 3

private class ContentStepPreviewProvider : PreviewParameterProvider<ContentStepSample> {
    private val topics =
        listOf(
            Topic(TopicId("compose"), "Jetpack Compose"),
            Topic(TopicId("kmp"), "Kotlin Multiplatform"),
            Topic(TopicId("arch"), "Architecture"),
            Topic(TopicId("android"), "Android"),
        )

    override val values: Sequence<ContentStepSample> =
        sequenceOf(
            ContentStepSample(abstract = "", takeaways = listOf(""), level = null, selected = emptyList(), abstractError = false),
            ContentStepSample(abstract = "", takeaways = listOf(""), level = null, selected = emptyList(), abstractError = true),
            ContentStepSample(
                abstract = "We dissect Compose internals across high-throughput lists in a Nairobi fintech app.",
                takeaways = listOf("Zero-recomposition state with strong skipping", "Baseline Profiles on low-spec devices"),
                level = TalkLevel.Intermediate,
                selected = listOf(topics[0], topics[1]),
                abstractError = false,
            ),
            // At the limit: the unselected fourth track is disabled.
            ContentStepSample(
                abstract = "We dissect Compose internals across high-throughput lists in a Nairobi fintech app.",
                takeaways = listOf("Zero-recomposition state with strong skipping"),
                level = TalkLevel.Intermediate,
                selected = listOf(topics[0], topics[1], topics[2]),
                abstractError = false,
            ),
        ).map { it.copy(topicList = topics) }
}

/** One ContentStep preview state. */
data class ContentStepSample(
    val abstract: String,
    val takeaways: List<String>,
    val level: TalkLevel?,
    val selected: List<Topic>,
    val abstractError: Boolean,
    val topicList: List<Topic> = emptyList(),
)

@Android254ComponentPreviews
@Composable
private fun ContentStepPreview(
    @PreviewParameter(ContentStepPreviewProvider::class) sample: ContentStepSample,
) {
    ComponentPreviewWrapper {
        ContentStep(
            abstract = sample.abstract,
            abstractError = sample.abstractError,
            takeaways = sample.takeaways,
            takeawaysError = false,
            level = sample.level,
            levelError = false,
            showTopics = true,
            topics = sample.topicList,
            selectedTopics = sample.selected,
            topicsError = false,
            onAbstractChange = {},
            onTakeawayChange = { _, _ -> },
            onTakeawayAdd = {},
            onLevelSelect = {},
            onTopicToggle = {},
        )
    }
}
