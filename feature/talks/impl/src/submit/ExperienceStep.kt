package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.SelectableCard
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

/** The experience step: whether the author has spoken before and, when they have, an optional where-and-when. */
@Composable
internal fun ExperienceStep(
    isFirstTimeSpeaker: Boolean,
    priorSpeaking: String,
    onFirstTimeSpeakerSelect: (Boolean) -> Unit,
    onPriorSpeakingChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
        Text(
            text = stringResource(Android254Strings.TalksExperienceHeadline),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
        )
        Text(
            text = stringResource(Android254Strings.TalksExperienceIntro),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        )
        InlineNote(
            title = stringResource(Android254Strings.TalksExperienceNoteTitle),
            text = stringResource(Android254Strings.TalksExperienceNoteBody),
            tone = InlineNoteTone.Neutral,
        )
        Text(
            text = stringResource(Android254Strings.TalksExperienceHeading),
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
        )
        SelectableCard(
            selected = isFirstTimeSpeaker,
            title = stringResource(Android254Strings.TalksExperienceNotYet),
            description = stringResource(Android254Strings.TalksExperienceNotYetBody),
            onClick = { onFirstTimeSpeakerSelect(true) },
            modifier = Modifier.fillMaxWidth(),
        )
        SelectableCard(
            selected = !isFirstTimeSpeaker,
            title = stringResource(Android254Strings.TalksExperienceYes),
            description = stringResource(Android254Strings.TalksExperienceYesBody),
            onClick = { onFirstTimeSpeakerSelect(false) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(Android254Strings.TalksExperienceFootnote),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        if (!isFirstTimeSpeaker) {
            TextField(
                value = priorSpeaking,
                onValueChange = onPriorSpeakingChange,
                label = stringResource(Android254Strings.TalksExperienceWhereLabel),
                placeholder = stringResource(Android254Strings.TalksExperienceWhereHint),
                supportingText = stringResource(Android254Strings.TalksExperienceWhereSupport),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private class ExperienceStepPreviewProvider : PreviewParameterProvider<ExperienceStepSample> {
    override val values: Sequence<ExperienceStepSample> =
        sequenceOf(
            ExperienceStepSample(isFirstTimeSpeaker = true, priorSpeaking = ""),
            ExperienceStepSample(isFirstTimeSpeaker = false, priorSpeaking = ""),
            ExperienceStepSample(isFirstTimeSpeaker = false, priorSpeaking = "DevFest Nairobi 2024"),
        )
}

/** One ExperienceStep preview state. */
data class ExperienceStepSample(
    val isFirstTimeSpeaker: Boolean,
    val priorSpeaking: String,
)

@Android254ComponentPreviews
@Composable
private fun ExperienceStepPreview(
    @PreviewParameter(ExperienceStepPreviewProvider::class) sample: ExperienceStepSample,
) {
    ComponentPreviewWrapper {
        ExperienceStep(
            isFirstTimeSpeaker = sample.isFirstTimeSpeaker,
            priorSpeaking = sample.priorSpeaking,
            onFirstTimeSpeakerSelect = {},
            onPriorSpeakingChange = {},
        )
    }
}
