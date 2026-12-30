package ke.kotlinke.android254.feature.organise.impl.agenda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.Android254TimePicker
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.PickerField
import ke.kotlinke.android254.core.ui.components.SettingsRow
import ke.kotlinke.android254.core.ui.components.SettingsRowTrailing
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.AgendaEvent
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.SHORTEST_MINUTES
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.TIMES_STEP
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.TimeChange
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.TimesForm
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.TimesPicker
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.TimesProblem
import ke.kotlinke.android254.feature.organise.impl.form.GroupLabel
import ke.kotlinke.android254.feature.organise.impl.form.HelpText
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimesSheet(
    form: TimesForm,
    onEvent: (AgendaEvent) -> Unit,
) {
    Android254BottomSheet(
        onDismissRequest = { onEvent(AgendaEvent.TimesDismissed) },
        title = form.sheetTitle(),
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
    ) {
        TimesSheetBody(form = form, onEvent = onEvent)
    }
    form.picker?.let { picker ->
        Android254TimePicker(
            title = picker.label(),
            selected =
                when (picker) {
                    TimesPicker.Start -> form.startsAt
                    TimesPicker.End -> form.endsAt
                }.toEatDateTime().time,
            confirmLabel = stringResource(Android254Strings.OrganiseFormPickerOk),
            dismissLabel = stringResource(Android254Strings.OrganiseFormCancel),
            onPick = { onEvent(AgendaEvent.TimePicked(it)) },
            onDismiss = { onEvent(AgendaEvent.TimesPickerDismissed) },
        )
    }
}

@Composable
private fun TimesPicker.label(): String =
    when (this) {
        TimesPicker.Start -> stringResource(Android254Strings.OrganiseFormStarts)
        TimesPicker.End -> stringResource(Android254Strings.OrganiseFormEnds)
    }

@Composable
private fun TimesForm.sheetTitle(): String =
    when (starting) {
        true -> stringResource(Android254Strings.OrganiseTimesStartTitle)
        false -> stringResource(Android254Strings.OrganiseTimesChange)
    }

@Composable
private fun TimesSheetBody(
    form: TimesForm,
    onEvent: (AgendaEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        Text(form.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        if (!form.starting) {
            TimesSteps(form = form, onEvent = onEvent)
        }
        SettingsRow(
            title = stringResource(Android254Strings.OrganiseTimesMoveLater),
            subtitle = stringResource(Android254Strings.OrganiseTimesMoveLaterNote),
            trailing =
                SettingsRowTrailing.Switch(
                    checked = form.moveLater,
                    onCheckedChange = { onEvent(AgendaEvent.TimesChanged(form.copy(moveLater = it))) },
                    enabled = !form.saving,
                ),
        )
        NewTimes(form = form)
        form.problem?.let { InlineNote(text = it.text(), tone = InlineNoteTone.Error) }
        TimesButton(form = form, onEvent = onEvent)
    }
}

@Composable
private fun TimesSteps(
    form: TimesForm,
    onEvent: (AgendaEvent) -> Unit,
) {
    val step = TIMES_STEP.minutes
    val changeEnd = { endsAt: Instant -> onEvent(AgendaEvent.TimesChanged(form.copy(endsAt = endsAt))) }
    if (form.canMoveStart) {
        TimeField(picker = TimesPicker.Start, time = form.startsAt, saving = form.saving, onEvent = onEvent)
    } else {
        HelpText(stringResource(Android254Strings.OrganiseTimesStarted, form.startsAt.formatEatClockTime()))
    }
    TimeField(picker = TimesPicker.End, time = form.endsAt, saving = form.saving, onEvent = onEvent)
    StepButtons(
        label = stringResource(Android254Strings.OrganiseTimesLength, form.minutes),
        less = stringResource(Android254Strings.OrganiseTimesShorter, TIMES_STEP),
        more = stringResource(Android254Strings.OrganiseTimesLonger, TIMES_STEP),
        canGoLess = !form.saving && form.minutes - TIMES_STEP >= SHORTEST_MINUTES,
        canGoMore = !form.saving,
        onLess = { changeEnd(form.endsAt - step) },
        onMore = { changeEnd(form.endsAt + step) },
    )
}

@Composable
private fun TimeField(
    picker: TimesPicker,
    time: Instant,
    saving: Boolean,
    onEvent: (AgendaEvent) -> Unit,
) {
    PickerField(
        value = time.formatEatClockTime(),
        label = picker.label(),
        onClick = {
            if (!saving) {
                onEvent(AgendaEvent.TimesPickerOpened(picker))
            }
        },
        modifier = Modifier.fillMaxWidth(),
        icon = Android254Icons.Schedule,
    )
}

@Composable
private fun StepButtons(
    label: String,
    less: String,
    more: String,
    canGoLess: Boolean,
    canGoMore: Boolean,
    onLess: () -> Unit,
    onMore: () -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        GroupLabel(text = label, isError = false)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.space8), verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
            Button(text = less, onClick = onLess, style = ButtonStyle.Outlined, enabled = canGoLess)
            Button(text = more, onClick = onMore, style = ButtonStyle.Outlined, enabled = canGoMore)
        }
    }
}

@Composable
private fun NewTimes(form: TimesForm) {
    val spacing = Android254Theme.spacing
    val changes = form.changes
    when {
        form.loading -> {
            HelpText(stringResource(Android254Strings.OrganiseTimesLoading))
        }

        changes.isNullOrEmpty() -> {
            if (form.starting && form.problem == null) {
                HelpText(stringResource(Android254Strings.OrganiseTimesNoChange))
            }
        }

        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space12)) {
                GroupLabel(text = stringResource(Android254Strings.OrganiseTimesNew), isError = false)
                changes.forEach { change ->
                    Column {
                        Text(change.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        HelpText(stringResource(Android254Strings.OrganiseTimesFromTo, change.before, change.after))
                    }
                }
                form.meetupEnds?.let { HelpText(stringResource(Android254Strings.OrganiseTimesMeetupEnds, it)) }
            }
        }
    }
}

@Composable
private fun TimesButton(
    form: TimesForm,
    onEvent: (AgendaEvent) -> Unit,
) {
    val canRetry = form.problem == TimesProblem.Offline || form.problem == TimesProblem.Failed
    Button(
        text =
            stringResource(
                when {
                    form.saving -> Android254Strings.OrganiseFormSaving
                    canRetry -> Android254Strings.OrganiseTryAgain
                    form.starting -> Android254Strings.OrganiseOnNowStart
                    else -> Android254Strings.OrganiseTimesSave
                },
            ),
        onClick = {
            onEvent(
                when {
                    canRetry -> AgendaEvent.TimesChanged(form)
                    else -> AgendaEvent.TimesSaveClicked
                },
            )
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = canRetry || form.canSave,
    )
}

@Composable
private fun TimesProblem.text(): String =
    when (this) {
        TimesProblem.Offline -> stringResource(Android254Strings.OrganiseActionFailed)
        TimesProblem.Failed -> stringResource(Android254Strings.ServerError)
        TimesProblem.Overlap -> stringResource(Android254Strings.OrganiseTimesOverlap)
        TimesProblem.NotAccepted -> stringResource(Android254Strings.OrganiseTimesNotAccepted)
        TimesProblem.TooShort -> stringResource(Android254Strings.OrganiseTimesTooShort, SHORTEST_MINUTES)
    }

private class TimesSheetPreviewProvider : PreviewParameterProvider<TimesForm> {
    private val planned = Instant.parse("2027-01-20T06:15:00Z")
    private val talk = "Compose previews that earn their place"
    private val changes =
        listOf(
            TimeChange(talk, "9:15 AM – 9:45 AM EAT", "9:35 AM – 10:05 AM EAT"),
            TimeChange("Tea break", "9:45 AM – 10:00 AM EAT", "10:05 AM – 10:20 AM EAT"),
        )
    private val starting = TimesForm(id = "ses_1", title = talk, starting = true, previousStartsAt = planned, previousEndsAt = planned + 30.minutes, changes = changes, meetupEnds = "12:20 PM")
    private val changing = starting.copy(starting = false, canMoveStart = true)

    override val values =
        sequenceOf(
            starting,
            starting.copy(moveLater = false, changes = emptyList(), meetupEnds = null),
            starting.copy(changes = null),
            starting.copy(saving = true),
            changing.copy(startsAt = planned + 20.minutes, endsAt = planned + 50.minutes),
            changing.copy(canMoveStart = false, changes = emptyList(), meetupEnds = null),
            changing.copy(endsAt = planned, changes = null, problem = TimesProblem.TooShort),
            changing.copy(changes = null, problem = TimesProblem.Overlap),
            changing.copy(changes = null, problem = TimesProblem.Offline),
        )
}

@Android254ComponentPreviews
@Composable
private fun TimesSheetPreview(
    @PreviewParameter(TimesSheetPreviewProvider::class) form: TimesForm,
) {
    ComponentPreviewWrapper {
        BottomSheetContent(
            title = form.sheetTitle(),
            onClose = {},
            closeContentDescription = stringResource(Android254Strings.TopBarClose),
        ) {
            TimesSheetBody(form = form, onEvent = {})
        }
    }
}
