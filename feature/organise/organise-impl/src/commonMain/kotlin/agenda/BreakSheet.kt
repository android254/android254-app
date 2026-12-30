package ke.kotlinke.android254.feature.organise.impl.agenda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.AgendaEvent
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.BREAK_TITLE_MAX
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.BreakForm
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.BreakPlace
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.BreakProblem
import ke.kotlinke.android254.feature.organise.impl.form.GroupLabel
import ke.kotlinke.android254.feature.organise.impl.form.HelpText
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BreakSheet(
    form: BreakForm,
    onEvent: (AgendaEvent) -> Unit,
) {
    Android254BottomSheet(
        onDismissRequest = { onEvent(AgendaEvent.BreakDismissed) },
        title = form.sheetTitle(),
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
    ) {
        BreakSheetBody(form = form, onEvent = onEvent)
    }
}

@Composable
private fun BreakForm.sheetTitle(): String =
    when (id) {
        null -> stringResource(Android254Strings.OrganiseBreakAdd)
        else -> stringResource(Android254Strings.OrganiseBreakEdit)
    }

@Composable
private fun BreakSheetBody(
    form: BreakForm,
    onEvent: (AgendaEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        TextField(
            value = form.title,
            onValueChange = { onEvent(AgendaEvent.BreakChanged(form.copy(title = it))) },
            label = stringResource(Android254Strings.OrganiseBreakName),
            modifier = Modifier.fillMaxWidth(),
            enabled = !form.saving,
            maxLength = BREAK_TITLE_MAX,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        )
        ChipChoice(
            label = stringResource(Android254Strings.OrganiseBreakLength),
            choices = form.lengths,
            picked = form.minutes,
            enabled = !form.saving,
            text = { stringResource(Android254Strings.OrganiseBreakMinutes, it) },
            onPick = { onEvent(AgendaEvent.BreakChanged(form.copy(minutes = it))) },
        )
        if (form.id == null) {
            ChipChoice(
                label = stringResource(Android254Strings.OrganiseBreakAfter),
                choices = form.places,
                picked = form.places.firstOrNull { it.after == form.after },
                enabled = !form.saving,
                text = { it.title ?: stringResource(Android254Strings.OrganiseBreakFirst) },
                onPick = { onEvent(AgendaEvent.BreakChanged(form.copy(after = it.after))) },
            )
        }
        HelpText(stringResource(Android254Strings.OrganiseBreakNote))
        form.problem?.let { InlineNote(text = it.text(), tone = InlineNoteTone.Error) }
        Button(
            text =
                when (form.saving) {
                    true -> stringResource(Android254Strings.OrganiseFormSaving)
                    false -> form.saveLabel()
                },
            onClick = { onEvent(AgendaEvent.BreakSaveClicked) },
            modifier = Modifier.fillMaxWidth(),
            enabled = form.canSave,
        )
    }
}

@Composable
private fun BreakForm.saveLabel(): String =
    when (id) {
        null -> stringResource(Android254Strings.OrganiseBreakAdd)
        else -> stringResource(Android254Strings.OrganiseFormSave)
    }

@Composable
private fun BreakProblem.text(): String =
    when (this) {
        BreakProblem.Offline -> stringResource(Android254Strings.OrganiseActionFailed)
        BreakProblem.Failed -> stringResource(Android254Strings.ServerError)
        BreakProblem.NotAccepted -> stringResource(Android254Strings.OrganiseProblemRefused)
    }

@Composable
private fun <T> ChipChoice(
    label: String,
    choices: List<T>,
    picked: T?,
    enabled: Boolean,
    text: @Composable (T) -> String,
    onPick: (T) -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        GroupLabel(text = label, isError = false)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
            choices.forEach { choice ->
                Chip(
                    label = text(choice),
                    onClick = { onPick(choice) },
                    style = ChipStyle.Filter,
                    selected = choice == picked,
                    enabled = enabled,
                )
            }
        }
    }
}

private class BreakSheetPreviewProvider : PreviewParameterProvider<BreakForm> {
    private val opening = "ses_1"
    private val adding =
        BreakForm(
            title = "Tea break",
            after = opening,
            places =
                listOf(
                    BreakPlace(after = null, title = null),
                    BreakPlace(after = opening, title = "Compose previews that earn their place"),
                    BreakPlace(after = "ses_2", title = "Testing shared Kotlin code"),
                ),
        )

    override val values =
        sequenceOf(
            adding,
            adding.copy(saving = true),
            adding.copy(problem = BreakProblem.Offline),
            BreakForm(id = "ses_3", title = "Lunch", minutes = 40),
        )
}

@Android254ComponentPreviews
@Composable
private fun BreakSheetPreview(
    @PreviewParameter(BreakSheetPreviewProvider::class) form: BreakForm,
) {
    ComponentPreviewWrapper {
        BottomSheetContent(
            title = form.sheetTitle(),
            onClose = {},
            closeContentDescription = stringResource(Android254Strings.TopBarClose),
        ) {
            BreakSheetBody(form = form, onEvent = {})
        }
    }
}
