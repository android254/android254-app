package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.SelectableCard
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import kotlinx.datetime.YearMonth
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The first step: the call's status, the title, the format, the month and the returning-speaker note. */
@Composable
internal fun PitchStep(
    title: String,
    titleError: Boolean,
    format: TalkFormat,
    isReturningSpeaker: Boolean,
    greeting: Greeting,
    openMonths: List<YearMonth>,
    preferredMonth: YearMonth?,
    monthError: Boolean,
    onTitleChange: (String) -> Unit,
    onFormatSelect: (TalkFormat) -> Unit,
    onMonthSelect: (YearMonth?) -> Unit,
    showTopics: Boolean,
    topics: List<Topic>,
    selectedTopics: List<Topic>,
    topicsError: Boolean,
    onTopicToggle: (Topic) -> Unit,
    modifier: Modifier = Modifier,
    formatColumns: Int = 1,
    editing: Boolean = false,
) {
    val spacing = Android254Theme.spacing
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
        if (!editing) {
            StatusBadge(
                label = stringResource(Android254Strings.TalksCfpOpen),
                tone = StatusBadgeTone.Success,
                showIcon = true,
            )
        }
        Text(
            text = stringResource(pitchHeadline(editing)),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(pitchIntro(editing)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isReturningSpeaker) {
            InlineNote(
                title = stringResource(Android254Strings.TalksReturningTitle, greeting.spokenName()),
                text = stringResource(Android254Strings.TalksReturningBody),
                tone = InlineNoteTone.Neutral,
            )
        }
        TextField(
            value = title,
            onValueChange = onTitleChange,
            label = stringResource(Android254Strings.TalksPitchTitleLabel),
            placeholder = stringResource(Android254Strings.TalksPitchTitleHint),
            supportingText = stringResource(Android254Strings.TalksPitchTitleSupport),
            errorText = stringResource(Android254Strings.TalksPitchTitleError).takeIf { titleError },
            maxLength = TITLE_MAX,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(Android254Strings.TalksFormatHeading),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        TalkFormat.entries.chunked(formatColumns).forEach { rowOptions ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(spacing.stackGap),
            ) {
                rowOptions.forEach { option ->
                    SelectableCard(
                        selected = option == format,
                        title = stringResource(formatTitle(option)),
                        description = stringResource(formatBody(option)),
                        onClick = { onFormatSelect(option) },
                        trailingBadge = stringResource(Android254Strings.TalksFormatMinutes, option.minutes),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
        if (openMonths.isNotEmpty() || preferredMonth != null) {
            MonthSection(
                openMonths = openMonths,
                selectedMonth = preferredMonth,
                monthError = monthError,
                onMonthSelect = onMonthSelect,
            )
        }
        if (showTopics) {
            TopicsSection(
                topics = topics,
                selectedTopics = selectedTopics,
                topicsError = topicsError,
                onTopicToggle = onTopicToggle,
            )
        }
        InlineNote(
            title = stringResource(Android254Strings.TalksBlindReviewTitle),
            text = stringResource(Android254Strings.TalksBlindReviewBody),
            tone = InlineNoteTone.Neutral,
        )
        Spacer(Modifier.height(spacing.space4))
    }
}

internal fun formatTitle(format: TalkFormat): StringResource =
    when (format) {
        TalkFormat.Lightning -> Android254Strings.TalksFormatLightning
        TalkFormat.FullSession -> Android254Strings.TalksFormatFull
        TalkFormat.Workshop -> Android254Strings.TalksFormatWorkshop
        TalkFormat.Panel -> Android254Strings.TalksFormatPanel
    }

private fun formatBody(format: TalkFormat): StringResource =
    when (format) {
        TalkFormat.Lightning -> Android254Strings.TalksFormatLightningBody
        TalkFormat.FullSession -> Android254Strings.TalksFormatFullBody
        TalkFormat.Workshop -> Android254Strings.TalksFormatWorkshopBody
        TalkFormat.Panel -> Android254Strings.TalksFormatPanelBody
    }

private const val TITLE_MAX = 65

private class PitchStepPreviewProvider : PreviewParameterProvider<PitchStepSample> {
    override val values: Sequence<PitchStepSample> =
        sequenceOf(
            PitchStepSample(title = "", format = TalkFormat.FullSession, titleError = false, returning = false),
            PitchStepSample(title = "", format = TalkFormat.FullSession, titleError = true, returning = false),
            PitchStepSample(title = PREVIEW_TITLE, format = TalkFormat.Panel, titleError = false, returning = true),
            PitchStepSample(
                title = PREVIEW_TITLE,
                format = TalkFormat.Panel,
                titleError = false,
                returning = true,
                greeting = Greeting.Named("Amina"),
            ),
            PitchStepSample(
                title = PREVIEW_TITLE,
                format = TalkFormat.FullSession,
                titleError = false,
                returning = false,
                showTopics = true,
                selectedCount = 2,
            ),
            PitchStepSample(
                title = PREVIEW_TITLE,
                format = TalkFormat.FullSession,
                titleError = false,
                returning = false,
                showTopics = true,
                topicsError = true,
            ),
            PitchStepSample(
                title = PREVIEW_TITLE,
                format = TalkFormat.FullSession,
                titleError = false,
                returning = false,
                openMonths = PREVIEW_MONTHS,
                preferredMonth = PREVIEW_MONTHS[2],
            ),
            PitchStepSample(
                title = PREVIEW_TITLE,
                format = TalkFormat.FullSession,
                titleError = false,
                returning = false,
                openMonths = PREVIEW_MONTHS,
                preferredMonth = YearMonth(2026, 12),
                monthError = true,
            ),
        )
}

/** One PitchStep preview state. [showTopics] puts the tracks on the pitch, as the wide layout does. */
data class PitchStepSample(
    val title: String,
    val format: TalkFormat,
    val titleError: Boolean,
    val returning: Boolean,
    val greeting: Greeting = Greeting.Anonymous,
    val showTopics: Boolean = false,
    val selectedCount: Int = 0,
    val topicsError: Boolean = false,
    val openMonths: List<YearMonth> = emptyList(),
    val preferredMonth: YearMonth? = null,
    val monthError: Boolean = false,
)

/** The name the returning-speaker title addresses: the first name, or "speaker" for an anonymous viewer. */
@Composable
internal fun Greeting.spokenName(): String =
    when (this) {
        is Greeting.Named -> firstName
        Greeting.Anonymous -> stringResource(Android254Strings.TalksGreetingSpeaker)
    }

@Android254ComponentPreviews
@Composable
private fun PitchStepPreview(
    @PreviewParameter(PitchStepPreviewProvider::class) sample: PitchStepSample,
) {
    ComponentPreviewWrapper {
        PitchStep(
            title = sample.title,
            titleError = sample.titleError,
            format = sample.format,
            isReturningSpeaker = sample.returning,
            greeting = sample.greeting,
            openMonths = sample.openMonths,
            preferredMonth = sample.preferredMonth,
            monthError = sample.monthError,
            onTitleChange = {},
            onFormatSelect = {},
            onMonthSelect = {},
            showTopics = sample.showTopics,
            topics = PREVIEW_TOPICS,
            selectedTopics = PREVIEW_TOPICS.take(sample.selectedCount),
            topicsError = sample.topicsError,
            onTopicToggle = {},
        )
    }
}

private val PREVIEW_TOPICS =
    listOf(
        Topic(TopicId("compose"), "Jetpack Compose"),
        Topic(TopicId("kmp"), "Kotlin Multiplatform"),
        Topic(TopicId("arch"), "Architecture"),
        Topic(TopicId("ai"), "AI & ML"),
        Topic(TopicId("performance"), "Performance"),
        Topic(TopicId("devops"), "DevOps & CI/CD"),
    )

private val PREVIEW_MONTHS = (1..10).map { month -> YearMonth(2027, month) }

private const val PREVIEW_TITLE = "Zero-recomposition UI"

private fun pitchHeadline(editing: Boolean): StringResource =
    when (editing) {
        true -> Android254Strings.TalksEditPitchHeadline
        false -> Android254Strings.TalksPitchHeadline
    }

private fun pitchIntro(editing: Boolean): StringResource =
    when (editing) {
        true -> Android254Strings.TalksEditPitchIntro
        false -> Android254Strings.TalksPitchIntro
    }
