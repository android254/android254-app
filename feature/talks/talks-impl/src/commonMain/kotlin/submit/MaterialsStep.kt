package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

/** URI keyboard with autocorrect off, so Gboard doesn't insert a space after the period in a link. */
private val linkKeyboardOptions =
    KeyboardOptions(
        keyboardType = KeyboardType.Uri,
        autoCorrectEnabled = false,
        capitalization = KeyboardCapitalization.None,
    )

/** The materials step: an optional slide deck link and an optional demo repo link. A filled link must be an http or https URL. */
@Composable
internal fun MaterialsStep(
    slideDeckLink: String,
    demoRepoLink: String,
    linkErrors: Set<MaterialLink>,
    onSlideDeckLinkChange: (String) -> Unit,
    onDemoRepoLinkChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val colors = MaterialTheme.colorScheme
    val errorText = stringResource(Android254Strings.TalksMaterialsLinkError)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
        Text(
            text = stringResource(Android254Strings.TalksMaterialsHeadline),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
        )
        Text(
            text = stringResource(Android254Strings.TalksMaterialsIntro),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        )
        TextField(
            value = slideDeckLink,
            onValueChange = onSlideDeckLinkChange,
            label = stringResource(Android254Strings.TalksMaterialsSlidesLabel),
            placeholder = stringResource(Android254Strings.TalksMaterialsLinkHint),
            supportingText = stringResource(Android254Strings.TalksMaterialsSlidesSupport),
            errorText = errorText.takeIf { MaterialLink.SlideDeck in linkErrors },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = linkKeyboardOptions,
        )
        TextField(
            value = demoRepoLink,
            onValueChange = onDemoRepoLinkChange,
            label = stringResource(Android254Strings.TalksMaterialsRepoLabel),
            placeholder = stringResource(Android254Strings.TalksMaterialsLinkHint),
            supportingText = stringResource(Android254Strings.TalksMaterialsRepoSupport),
            errorText = errorText.takeIf { MaterialLink.DemoRepo in linkErrors },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = linkKeyboardOptions,
        )
        InlineNote(
            title = stringResource(Android254Strings.TalksMaterialsNoteTitle),
            text = stringResource(Android254Strings.TalksMaterialsNoteBody),
            tone = InlineNoteTone.Neutral,
        )
    }
}

private class MaterialsStepPreviewProvider : PreviewParameterProvider<MaterialsStepSample> {
    override val values: Sequence<MaterialsStepSample> =
        sequenceOf(
            MaterialsStepSample(slideDeckLink = "", demoRepoLink = "", errors = emptySet()),
            MaterialsStepSample(
                slideDeckLink = "https://speakerdeck.com/amina/zero-recomposition",
                demoRepoLink = "https://github.com/amina/demo",
                errors = emptySet(),
            ),
            MaterialsStepSample(
                slideDeckLink = "https://speakerdeck.com/amina/zero-recomposition",
                demoRepoLink = "not a link",
                errors = setOf(MaterialLink.DemoRepo),
            ),
        )
}

/** One MaterialsStep preview state. */
data class MaterialsStepSample(
    val slideDeckLink: String,
    val demoRepoLink: String,
    val errors: Set<MaterialLink>,
)

@Android254ComponentPreviews
@Composable
private fun MaterialsStepPreview(
    @PreviewParameter(MaterialsStepPreviewProvider::class) sample: MaterialsStepSample,
) {
    ComponentPreviewWrapper {
        MaterialsStep(
            slideDeckLink = sample.slideDeckLink,
            demoRepoLink = sample.demoRepoLink,
            linkErrors = sample.errors,
            onSlideDeckLinkChange = {},
            onDemoRepoLinkChange = {},
        )
    }
}
