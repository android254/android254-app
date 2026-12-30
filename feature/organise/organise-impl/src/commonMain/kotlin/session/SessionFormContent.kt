package ke.kotlinke.android254.feature.organise.impl.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.organiser.models.SessionSpeakerDomain
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Android254TimePicker
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.PickerField
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.SHORTEST_MINUTES
import ke.kotlinke.android254.feature.organise.impl.form.FormSection
import ke.kotlinke.android254.feature.organise.impl.form.GroupLabel
import ke.kotlinke.android254.feature.organise.impl.form.HelpText
import ke.kotlinke.android254.feature.organise.impl.formatLabel
import ke.kotlinke.android254.feature.organise.impl.loadFailedBody
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SESSION_DESCRIPTION_MAX
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SESSION_ROOM_MAX
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SESSION_TITLE_MAX
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionField
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionForm
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionFormEvent
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionFormUiState
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionPicker
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionProblem
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionSpeaker
import ke.kotlinke.android254.feature.organise.impl.timeLabel
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 6
private val DEFAULT_TIME = LocalTime(9, 0)
private val FORMATS = SessionFormat.entries - SessionFormat.Break

@Composable
internal fun SessionFormContent(
    state: SessionFormUiState,
    results: SpeakerResults,
    onEvent: (SessionFormEvent) -> Unit,
    onRetrySearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            TopBar(
                title =
                    when (state.isNew) {
                        true -> stringResource(Android254Strings.OrganiseSessionNew)
                        false -> stringResource(Android254Strings.OrganiseSessionEdit)
                    },
                onBack = { onEvent(SessionFormEvent.BackClicked) },
                navigationIcon = Android254Icons.Close,
                navigationDescription = stringResource(Android254Strings.TopBarClose),
            )
        },
        bottomBar = {
            BottomActionBar(
                secondaryLabel = stringResource(Android254Strings.OrganiseFormCancel),
                onSecondary = { onEvent(SessionFormEvent.BackClicked) },
                primaryLabel =
                    when (state.saving) {
                        true -> stringResource(Android254Strings.OrganiseFormSaving)
                        false -> stringResource(Android254Strings.OrganiseFormSave)
                    },
                onPrimary = { onEvent(SessionFormEvent.SaveClicked) },
                primaryEnabled = state.canSave,
                primaryTrailingIcon = null,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space16),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
        ) {
            when {
                state.loading -> {
                    repeat(SKELETON_ROWS) { SkeletonListItem() }
                }

                state.failed -> {
                    StateMessage(
                        type = StateMessageType.Error,
                        title = stringResource(Android254Strings.OrganiseSessionLoadError),
                        body = loadFailedBody(state.offline),
                        actionLabel = stringResource(Android254Strings.OrganiseTryAgain),
                        onAction = { onEvent(SessionFormEvent.RetryClicked) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                else -> {
                    AboutSection(form = state.form, problems = state.problems, onEvent = onEvent)
                    WhenSection(state = state, onEvent = onEvent)
                    SpeakersSection(state = state, onEvent = onEvent)
                }
            }
        }
    }
    state.picker?.let { TimePickerDialog(picker = it, form = state.form, onEvent = onEvent) }
    if (state.addingSpeaker) {
        SpeakerSheet(query = state.speakerQuery, results = results, onEvent = onEvent, onRetry = onRetrySearch)
    }
    if (state.confirmDiscard) {
        ConfirmDialog(
            title = stringResource(Android254Strings.OrganiseFormDiscardTitle),
            body = stringResource(Android254Strings.OrganiseSessionDiscardBody),
            confirmLabel = stringResource(Android254Strings.OrganiseFormDiscard),
            dismissLabel = stringResource(Android254Strings.OrganiseFormKeepEditing),
            onConfirm = { onEvent(SessionFormEvent.DiscardConfirmed) },
            onDismiss = { onEvent(SessionFormEvent.DiscardDismissed) },
            destructive = true,
        )
    }
}

@Composable
private fun AboutSection(
    form: SessionForm,
    problems: Map<SessionField, SessionProblem>,
    onEvent: (SessionFormEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    FormSection(title = stringResource(Android254Strings.OrganiseAbout)) {
        TextField(
            value = form.title,
            onValueChange = { onEvent(SessionFormEvent.TextChanged(SessionField.Title, it)) },
            label = stringResource(Android254Strings.OrganiseFormMeetupTitle),
            modifier = Modifier.fillMaxWidth(),
            errorText = problems[SessionField.Title].text(),
            maxLength = SESSION_TITLE_MAX,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
        Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
            GroupLabel(text = stringResource(Android254Strings.OrganiseSessionFormat), isError = problems[SessionField.Format] != null)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                FORMATS.forEach { format ->
                    Chip(
                        label = stringResource(formatLabel(format)),
                        onClick = { onEvent(SessionFormEvent.FormatClicked(format)) },
                        style = ChipStyle.Filter,
                        selected = format == form.format,
                    )
                }
            }
        }
        TextField(
            value = form.description,
            onValueChange = { onEvent(SessionFormEvent.TextChanged(SessionField.Description, it)) },
            label = stringResource(Android254Strings.OrganiseSessionDescription),
            modifier = Modifier.fillMaxWidth(),
            errorText = problems[SessionField.Description].text(),
            singleLine = false,
            maxLength = SESSION_DESCRIPTION_MAX,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
    }
}

@Composable
private fun WhenSection(
    state: SessionFormUiState,
    onEvent: (SessionFormEvent) -> Unit,
) {
    val chooseTime = stringResource(Android254Strings.OrganiseFormTimeChoose)
    FormSection(title = stringResource(Android254Strings.OrganiseSessionWhen)) {
        PickerField(
            value =
                state.form.startsAt
                    ?.let(::timeLabel)
                    .orEmpty(),
            label = stringResource(Android254Strings.OrganiseFormStarts),
            onClick = { onEvent(SessionFormEvent.PickerOpened(SessionPicker.Start)) },
            modifier = Modifier.fillMaxWidth(),
            icon = Android254Icons.Schedule,
            placeholder = chooseTime,
            supportingText = stringResource(Android254Strings.OrganiseSessionHours, state.opensAt, state.endsAt),
            errorText = state.problems[SessionField.Start].text(),
        )
        PickerField(
            value =
                state.form.endsAt
                    ?.let(::timeLabel)
                    .orEmpty(),
            label = stringResource(Android254Strings.OrganiseFormEnds),
            onClick = { onEvent(SessionFormEvent.PickerOpened(SessionPicker.End)) },
            modifier = Modifier.fillMaxWidth(),
            icon = Android254Icons.Schedule,
            placeholder = chooseTime,
            errorText = state.problems[SessionField.End].text(),
        )
        TextField(
            value = state.form.room,
            onValueChange = { onEvent(SessionFormEvent.TextChanged(SessionField.Room, it)) },
            label = stringResource(Android254Strings.OrganiseSessionRoom),
            modifier = Modifier.fillMaxWidth(),
            errorText = state.problems[SessionField.Room].text(),
            maxLength = SESSION_ROOM_MAX,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        )
    }
}

@Composable
private fun SpeakersSection(
    state: SessionFormUiState,
    onEvent: (SessionFormEvent) -> Unit,
) {
    FormSection(title = stringResource(Android254Strings.OrganiseSessionSpeakers)) {
        if (state.form.speakers.isEmpty()) {
            HelpText(stringResource(Android254Strings.OrganiseSessionSpeakersNone))
        }
        state.form.speakers.forEach { speaker ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ListItem(headline = speaker.name, modifier = Modifier.weight(1f), leading = { Avatar(name = speaker.name) })
                IconButton(
                    icon = Android254Icons.Close,
                    contentDescription = stringResource(Android254Strings.OrganiseSessionSpeakerRemove, speaker.name),
                    onClick = { onEvent(SessionFormEvent.SpeakerRemoved(speaker)) },
                    enabled = !state.saving,
                )
            }
        }
        state.problems[SessionField.Speakers].text()?.let { HelpText(it, isError = true) }
        Button(
            text = stringResource(Android254Strings.OrganiseSessionSpeakerAdd),
            onClick = { onEvent(SessionFormEvent.SpeakerSheetOpened) },
            style = ButtonStyle.Outlined,
            enabled = state.canAddSpeaker && !state.saving,
        )
    }
}

@Composable
private fun TimePickerDialog(
    picker: SessionPicker,
    form: SessionForm,
    onEvent: (SessionFormEvent) -> Unit,
) {
    Android254TimePicker(
        title =
            when (picker) {
                SessionPicker.Start -> stringResource(Android254Strings.OrganiseFormStarts)
                SessionPicker.End -> stringResource(Android254Strings.OrganiseFormEnds)
            },
        selected =
            when (picker) {
                SessionPicker.Start -> form.startsAt
                SessionPicker.End -> form.endsAt ?: form.startsAt
            } ?: DEFAULT_TIME,
        confirmLabel = stringResource(Android254Strings.OrganiseFormPickerOk),
        dismissLabel = stringResource(Android254Strings.OrganiseFormCancel),
        onPick = { onEvent(SessionFormEvent.TimePicked(it)) },
        onDismiss = { onEvent(SessionFormEvent.PickerDismissed) },
    )
}

@Composable
private fun SessionProblem?.text(): String? =
    when (this) {
        null -> null
        SessionProblem.TitleShort -> stringResource(Android254Strings.OrganiseProblemTitle)
        SessionProblem.StartMissing -> stringResource(Android254Strings.OrganiseProblemStart)
        SessionProblem.EndMissing -> stringResource(Android254Strings.OrganiseProblemEnd)
        SessionProblem.EndBeforeStart -> stringResource(Android254Strings.OrganiseProblemEndBeforeStart)
        SessionProblem.TooShort -> stringResource(Android254Strings.OrganiseTimesTooShort, SHORTEST_MINUTES)
        SessionProblem.OutsideMeetup -> stringResource(Android254Strings.OrganiseProblemSessionOutside)
        is SessionProblem.Overlap -> stringResource(Android254Strings.OrganiseProblemSessionOverlap, title, startsAt, endsAt)
        SessionProblem.OverlapOther -> stringResource(Android254Strings.OrganiseProblemSessionOverlapOther)
        SessionProblem.NotAccepted -> stringResource(Android254Strings.OrganiseProblemRefused)
    }

private class SessionFormPreviewProvider : PreviewParameterProvider<SessionFormUiState> {
    private val opensAt = "8:30 AM"
    private val endsAt = "12:00 PM"
    private val blank =
        SessionFormUiState(
            isNew = true,
            loading = false,
            form = SessionForm(startsAt = LocalTime(9, 45), endsAt = LocalTime(10, 15)),
            opensAt = opensAt,
            endsAt = endsAt,
        )
    private val filled =
        blank.copy(
            isNew = false,
            changed = true,
            form =
                SessionForm(
                    title = "Testing shared Kotlin code",
                    description = "Two people who test shared code on Android and iOS, and what breaks.",
                    format = SessionFormat.Panel,
                    startsAt = LocalTime(9, 45),
                    endsAt = LocalTime(10, 30),
                    room = "Hall A",
                    speakers = listOf(SessionSpeaker("Faith Achieng", SessionSpeakerDomain.Named("Faith Achieng"))),
                ),
        )

    override val values =
        sequenceOf(
            blank,
            filled,
            filled.copy(
                problems =
                    mapOf(
                        SessionField.Title to SessionProblem.TitleShort,
                        SessionField.Start to SessionProblem.Overlap("Tea and networking", "9:45 AM", "10:00 AM"),
                        SessionField.End to SessionProblem.OutsideMeetup,
                    ),
            ),
            filled.copy(saving = true),
            filled.copy(confirmDiscard = true),
            SessionFormUiState(isNew = true),
            SessionFormUiState(isNew = false, loading = false, failed = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun SessionFormContentPreview(
    @PreviewParameter(SessionFormPreviewProvider::class) state: SessionFormUiState,
) {
    ScreenPreviewWrapper {
        SessionFormContent(state = state, results = SpeakerResults.Idle, onEvent = {}, onRetrySearch = {})
    }
}
