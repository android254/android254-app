package ke.kotlinke.android254.feature.organise.impl.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.Android254DatePicker
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Android254TimePicker
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupChoice
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupField
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupForm
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupFormEvent
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupFormMode
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupFormUiState
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupPicker
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupProblem
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupVenue
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupVenueChoice
import ke.kotlinke.android254.feature.organise.impl.loadFailedBody
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 6
private val DEFAULT_START = LocalTime(9, 0)
private val DEFAULT_END = LocalTime(12, 0)

@Composable
internal fun MeetupFormContent(
    state: MeetupFormUiState,
    onEvent: (MeetupFormEvent) -> Unit,
    onPickPoster: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            TopBar(
                title =
                    when (state.mode) {
                        MeetupFormMode.New -> stringResource(Android254Strings.OrganiseFormNew)
                        MeetupFormMode.Copy -> stringResource(Android254Strings.OrganiseFormCopy)
                        MeetupFormMode.Edit -> stringResource(Android254Strings.OrganiseFormEdit)
                    },
                onBack = { onEvent(MeetupFormEvent.BackClicked) },
                navigationIcon = Android254Icons.Close,
                navigationDescription = stringResource(Android254Strings.TopBarClose),
            )
        },
        bottomBar = {
            BottomActionBar(
                secondaryLabel = stringResource(Android254Strings.OrganiseFormCancel),
                onSecondary = { onEvent(MeetupFormEvent.BackClicked) },
                primaryLabel =
                    when {
                        state.saving -> stringResource(Android254Strings.OrganiseFormSaving)
                        state.mode == MeetupFormMode.Edit -> stringResource(Android254Strings.OrganiseFormSave)
                        else -> stringResource(Android254Strings.OrganiseFormSaveDraft)
                    },
                onPrimary = { onEvent(MeetupFormEvent.SaveClicked) },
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
                        title = stringResource(Android254Strings.OrganiseFormLoadError),
                        body = loadFailedBody(state.offline),
                        actionLabel = stringResource(Android254Strings.OrganiseTryAgain),
                        onAction = { onEvent(MeetupFormEvent.RetryClicked) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                else -> {
                    MeetupFormFields(state = state, onEvent = onEvent, onPickPoster = onPickPoster)
                }
            }
        }
    }
    state.picker?.let { MeetupPickerDialog(picker = it, form = state.form, today = state.today, onEvent = onEvent) }
    if (state.confirmDiscard) {
        ConfirmDialog(
            title = stringResource(Android254Strings.OrganiseFormDiscardTitle),
            body = stringResource(Android254Strings.OrganiseFormDiscardBody),
            confirmLabel = stringResource(Android254Strings.OrganiseFormDiscard),
            dismissLabel = stringResource(Android254Strings.OrganiseFormKeepEditing),
            onConfirm = { onEvent(MeetupFormEvent.DiscardConfirmed) },
            onDismiss = { onEvent(MeetupFormEvent.DiscardDismissed) },
            destructive = true,
        )
    }
}

@Composable
private fun MeetupFormFields(
    state: MeetupFormUiState,
    onEvent: (MeetupFormEvent) -> Unit,
    onPickPoster: () -> Unit,
) {
    val form = state.form
    if (state.mode == MeetupFormMode.Edit) {
        InlineNote(text = stringResource(Android254Strings.OrganiseFormEditNote))
    }
    PosterSection(
        poster = state.poster,
        enabled = !state.saving,
        onPick = onPickPoster,
        onRemove = { onEvent(MeetupFormEvent.PosterRemoved) },
    )
    AboutSection(
        title = form.title,
        description = form.description,
        chapterId = form.chapterId,
        chapters = state.chapters,
        problems = state.problems,
        onEvent = onEvent,
    )
    WhenSection(
        date = form.date,
        startsAt = form.startsAt,
        endsAt = form.endsAt,
        doorsOpenAt = form.doorsOpenAt,
        problems = state.problems,
        onEvent = onEvent,
    )
    PlaceSection(form = form, venues = state.venues, problems = state.problems, onEvent = onEvent)
    TopicsSection(topics = state.topics, picked = form.topicIds, problem = state.problems[MeetupField.Topics], onEvent = onEvent)
    TeamSection(team = state.team, picked = form.organiserIds, problem = state.problems[MeetupField.Organisers], onEvent = onEvent)
}

@Composable
private fun MeetupPickerDialog(
    picker: MeetupPicker,
    form: MeetupForm,
    today: LocalDate,
    onEvent: (MeetupFormEvent) -> Unit,
) {
    val confirmLabel = stringResource(Android254Strings.OrganiseFormPickerOk)
    val dismissLabel = stringResource(Android254Strings.OrganiseFormCancel)
    when (picker) {
        MeetupPicker.Date -> {
            Android254DatePicker(
                selected = form.date,
                earliest = today,
                confirmLabel = confirmLabel,
                dismissLabel = dismissLabel,
                onPick = { onEvent(MeetupFormEvent.DatePicked(it)) },
                onDismiss = { onEvent(MeetupFormEvent.PickerDismissed) },
            )
        }

        MeetupPicker.Start, MeetupPicker.End, MeetupPicker.Doors -> {
            Android254TimePicker(
                title =
                    when (picker) {
                        MeetupPicker.End -> stringResource(Android254Strings.OrganiseFormEnds)
                        MeetupPicker.Doors -> stringResource(Android254Strings.OrganiseFormDoors)
                        else -> stringResource(Android254Strings.OrganiseFormStarts)
                    },
                selected =
                    when (picker) {
                        MeetupPicker.End -> form.endsAt ?: DEFAULT_END
                        MeetupPicker.Doors -> form.doorsOpenAt ?: form.startsAt ?: DEFAULT_START
                        else -> form.startsAt ?: DEFAULT_START
                    },
                confirmLabel = confirmLabel,
                dismissLabel = dismissLabel,
                onPick = { onEvent(MeetupFormEvent.TimePicked(it)) },
                onDismiss = { onEvent(MeetupFormEvent.PickerDismissed) },
            )
        }
    }
}

private const val PREVIEW_CHAPTER = "nairobi"

private val previewBlank =
    MeetupFormUiState(
        mode = MeetupFormMode.New,
        loading = false,
        form = MeetupForm(chapterId = PREVIEW_CHAPTER),
        chapters = listOf(MeetupChoice(PREVIEW_CHAPTER, "Nairobi"), MeetupChoice("online", "Online")),
        venues = listOf(MeetupVenueChoice("hub", "Westlands Tech Hub", "Westlands, Nairobi")),
        topics = listOf(MeetupChoice("compose", "Jetpack Compose"), MeetupChoice("kmp", "Kotlin Multiplatform"), MeetupChoice("testing", "Testing & CI/CD")),
        team = listOf(MeetupChoice("brian", "Brian Otieno"), MeetupChoice("faith", "Faith Achieng")),
        today = LocalDate(2026, 12, 29),
    )

private val previewFilled =
    previewBlank.copy(
        mode = MeetupFormMode.Edit,
        changed = true,
        form =
            MeetupForm(
                title = "Nairobi meetup: March 2027",
                description = "Talks on testing and a hands-on hour with Compose.",
                chapterId = PREVIEW_CHAPTER,
                date = LocalDate(2027, 3, 20),
                startsAt = LocalTime(9, 0),
                endsAt = LocalTime(12, 0),
                doorsOpenAt = LocalTime(8, 30),
                venue = MeetupVenue.Saved("hub"),
                wifiNetwork = "Android254 Guest",
                wifiPassword = "compose2027",
                seats = "80",
                topicIds = setOf("compose"),
                organiserIds = setOf("brian"),
            ),
    )

private class MeetupFormPreviewProvider : PreviewParameterProvider<MeetupFormUiState> {
    override val values =
        sequenceOf(
            previewBlank,
            previewFilled,
            previewBlank.copy(
                changed = true,
                form = MeetupForm(venue = MeetupVenue.Another),
                problems =
                    mapOf(
                        MeetupField.Title to MeetupProblem.TitleShort,
                        MeetupField.Description to MeetupProblem.DescriptionMissing,
                        MeetupField.Chapter to MeetupProblem.ChapterMissing,
                        MeetupField.Date to MeetupProblem.DateMissing,
                        MeetupField.Start to MeetupProblem.StartMissing,
                        MeetupField.End to MeetupProblem.EndMissing,
                        MeetupField.VenueName to MeetupProblem.VenueNameMissing,
                        MeetupField.VenueAddress to MeetupProblem.VenueAddressMissing,
                    ),
            ),
            previewFilled.copy(form = previewFilled.form.copy(online = true, joinUrl = "https://meet.example.com/clinic"), saving = true),
            previewBlank.copy(loading = true),
            previewBlank.copy(failed = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun MeetupFormContentPreview(
    @PreviewParameter(MeetupFormPreviewProvider::class) state: MeetupFormUiState,
) {
    ScreenPreviewWrapper {
        MeetupFormContent(state = state, onEvent = {}, onPickPoster = {})
    }
}
