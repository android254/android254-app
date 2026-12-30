package ke.kotlinke.android254.feature.organise.impl.form

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import coil3.compose.AsyncImage
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.PickerField
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SegmentedButton
import ke.kotlinke.android254.core.ui.components.SelectableCard
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.organise.impl.POSTER_RATIO
import ke.kotlinke.android254.feature.organise.impl.dateLabel
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.DESCRIPTION_MAX
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupChoice
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupField
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupForm
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupFormEvent
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupPicker
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupPoster
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupProblem
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupVenue
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupVenueChoice
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.TITLE_MAX
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.TOPICS_MAX
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.VENUE_ADDRESS_MAX
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.VENUE_DIRECTIONS_MAX
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.VENUE_NAME_MAX
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.WIFI_NETWORK_MAX
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.WIFI_PASSWORD_MAX
import ke.kotlinke.android254.feature.organise.impl.timeLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PosterSection(
    poster: MeetupPoster,
    enabled: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    val label =
        when (poster) {
            MeetupPoster.None -> stringResource(Android254Strings.OrganiseFormPosterAdd)
            is MeetupPoster.Saved, is MeetupPoster.Picked -> stringResource(Android254Strings.OrganiseFormPosterChange)
        }
    FormSection(title = stringResource(Android254Strings.OrganiseFormPoster)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(POSTER_RATIO)
                .clip(Android254Theme.shapes.card)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(enabled = enabled, onClickLabel = label, role = Role.Button, onClick = onPick),
            contentAlignment = Alignment.Center,
        ) {
            when (poster) {
                MeetupPoster.None -> {
                    Icon(
                        painter = painterResource(Android254Icons.Add),
                        contentDescription = null,
                        modifier = Modifier.size(Android254Theme.sizes.iconLg),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is MeetupPoster.Saved -> {
                    PosterImage(poster.url)
                }

                is MeetupPoster.Picked -> {
                    PosterImage(poster.jpeg)
                }
            }
        }
        HelpText(stringResource(Android254Strings.OrganiseFormPosterHelp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
            verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        ) {
            Button(text = label, onClick = onPick, style = ButtonStyle.Outlined, enabled = enabled)
            if (poster != MeetupPoster.None) {
                Button(
                    text = stringResource(Android254Strings.OrganiseFormPosterRemove),
                    onClick = onRemove,
                    style = ButtonStyle.Text,
                    enabled = enabled,
                )
            }
        }
    }
}

@Composable
private fun PosterImage(model: Any) {
    AsyncImage(model = model, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
}

@Composable
internal fun AboutSection(
    title: String,
    description: String,
    chapterId: String?,
    chapters: List<MeetupChoice>,
    problems: Map<MeetupField, MeetupProblem>,
    onEvent: (MeetupFormEvent) -> Unit,
) {
    FormSection(title = stringResource(Android254Strings.OrganiseAbout)) {
        TextField(
            value = title,
            onValueChange = { onEvent(MeetupFormEvent.TextChanged(MeetupField.Title, it)) },
            label = stringResource(Android254Strings.OrganiseFormMeetupTitle),
            modifier = Modifier.fillMaxWidth(),
            errorText = problems[MeetupField.Title].text(),
            maxLength = TITLE_MAX,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
        TextField(
            value = description,
            onValueChange = { onEvent(MeetupFormEvent.TextChanged(MeetupField.Description, it)) },
            label = stringResource(Android254Strings.OrganiseFormDescription),
            modifier = Modifier.fillMaxWidth(),
            supportingText = stringResource(Android254Strings.OrganiseFormDescriptionHelp),
            errorText = problems[MeetupField.Description].text(),
            singleLine = false,
            maxLength = DESCRIPTION_MAX,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        ChipGroup(
            label = stringResource(Android254Strings.OrganiseFormChapter),
            help = stringResource(Android254Strings.OrganiseFormChapterHelp),
            choices = chapters,
            picked = setOfNotNull(chapterId),
            problem = problems[MeetupField.Chapter],
            onClick = { onEvent(MeetupFormEvent.ChapterClicked(it)) },
        )
    }
}

@Composable
internal fun WhenSection(
    date: LocalDate?,
    startsAt: LocalTime?,
    endsAt: LocalTime?,
    doorsOpenAt: LocalTime?,
    problems: Map<MeetupField, MeetupProblem>,
    onEvent: (MeetupFormEvent) -> Unit,
) {
    val chooseTime = stringResource(Android254Strings.OrganiseFormTimeChoose)
    FormSection(title = stringResource(Android254Strings.OrganiseFormWhen)) {
        PickerField(
            value = date?.let(::dateLabel).orEmpty(),
            label = stringResource(Android254Strings.OrganiseFormDate),
            onClick = { onEvent(MeetupFormEvent.PickerOpened(MeetupPicker.Date)) },
            modifier = Modifier.fillMaxWidth(),
            icon = Android254Icons.CalendarMonth,
            placeholder = stringResource(Android254Strings.OrganiseFormDateChoose),
            supportingText = stringResource(Android254Strings.OrganiseFormWhenHelp),
            errorText = problems[MeetupField.Date].text(),
        )
        PickerField(
            value = startsAt?.let(::timeLabel).orEmpty(),
            label = stringResource(Android254Strings.OrganiseFormStarts),
            onClick = { onEvent(MeetupFormEvent.PickerOpened(MeetupPicker.Start)) },
            modifier = Modifier.fillMaxWidth(),
            icon = Android254Icons.Schedule,
            placeholder = chooseTime,
            errorText = problems[MeetupField.Start].text(),
        )
        PickerField(
            value = endsAt?.let(::timeLabel).orEmpty(),
            label = stringResource(Android254Strings.OrganiseFormEnds),
            onClick = { onEvent(MeetupFormEvent.PickerOpened(MeetupPicker.End)) },
            modifier = Modifier.fillMaxWidth(),
            icon = Android254Icons.Schedule,
            placeholder = chooseTime,
            errorText = problems[MeetupField.End].text(),
        )
        PickerField(
            value = doorsOpenAt?.let(::timeLabel).orEmpty(),
            label = stringResource(Android254Strings.OrganiseFormDoors),
            onClick = { onEvent(MeetupFormEvent.PickerOpened(MeetupPicker.Doors)) },
            modifier = Modifier.fillMaxWidth(),
            icon = Android254Icons.Schedule,
            placeholder = chooseTime,
            supportingText = stringResource(Android254Strings.OrganiseFormDoorsHelp),
            errorText = problems[MeetupField.Doors].text(),
        )
        if (doorsOpenAt != null) {
            Button(
                text = stringResource(Android254Strings.OrganiseFormDoorsClear),
                onClick = { onEvent(MeetupFormEvent.DoorsCleared) },
                style = ButtonStyle.Text,
            )
        }
    }
}

@Composable
internal fun PlaceSection(
    form: MeetupForm,
    venues: List<MeetupVenueChoice>,
    problems: Map<MeetupField, MeetupProblem>,
    onEvent: (MeetupFormEvent) -> Unit,
) {
    FormSection(title = stringResource(Android254Strings.OrganiseFormPlace)) {
        SegmentedButton(
            options = listOf(stringResource(Android254Strings.OrganiseFormInPerson), stringResource(Android254Strings.OrganiseOnline)),
            selectedIndex =
                when (form.online) {
                    true -> 1
                    false -> 0
                },
            onSelect = { onEvent(MeetupFormEvent.PlaceChanged(online = it == 1)) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (form.online) {
            TextField(
                value = form.joinUrl,
                onValueChange = { onEvent(MeetupFormEvent.TextChanged(MeetupField.JoinUrl, it)) },
                label = stringResource(Android254Strings.OrganiseFormJoin),
                modifier = Modifier.fillMaxWidth(),
                supportingText = stringResource(Android254Strings.OrganiseFormJoinHelp),
                errorText = problems[MeetupField.JoinUrl].text(),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            )
        } else {
            VenuePicker(picked = form.venue, venues = venues, problem = problems[MeetupField.Venue], onPick = { onEvent(MeetupFormEvent.VenueClicked(it)) })
            if (form.venue == MeetupVenue.Another) {
                NewVenueFields(form = form, problems = problems, onEvent = onEvent)
            }
            if (form.venue != null) {
                WifiFields(network = form.wifiNetwork, password = form.wifiPassword, problems = problems, onEvent = onEvent)
            }
        }
        TextField(
            value = form.seats,
            onValueChange = { onEvent(MeetupFormEvent.TextChanged(MeetupField.Seats, it)) },
            label = stringResource(Android254Strings.OrganiseFormSeats),
            modifier = Modifier.fillMaxWidth(),
            supportingText = stringResource(Android254Strings.OrganiseFormSeatsHelp),
            errorText = problems[MeetupField.Seats].text(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        )
    }
}

@Composable
private fun VenuePicker(
    picked: MeetupVenue?,
    venues: List<MeetupVenueChoice>,
    problem: MeetupProblem?,
    onPick: (MeetupVenue) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        GroupLabel(text = stringResource(Android254Strings.OrganiseFormVenue), isError = problem != null)
        venues.forEach { venue ->
            SelectableCard(
                selected = picked == MeetupVenue.Saved(venue.id),
                title = venue.name,
                description = venue.address,
                onClick = { onPick(MeetupVenue.Saved(venue.id)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SelectableCard(
            selected = picked == MeetupVenue.Another,
            title = stringResource(Android254Strings.OrganiseFormVenueAnother),
            description = stringResource(Android254Strings.OrganiseFormVenueAnotherHelp),
            onClick = { onPick(MeetupVenue.Another) },
            modifier = Modifier.fillMaxWidth(),
        )
        problem.text()?.let { HelpText(it, isError = true) }
    }
}

@Composable
private fun NewVenueFields(
    form: MeetupForm,
    problems: Map<MeetupField, MeetupProblem>,
    onEvent: (MeetupFormEvent) -> Unit,
) {
    val words = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
    TextField(
        value = form.venueName,
        onValueChange = { onEvent(MeetupFormEvent.TextChanged(MeetupField.VenueName, it)) },
        label = stringResource(Android254Strings.OrganiseFormVenueName),
        modifier = Modifier.fillMaxWidth(),
        errorText = problems[MeetupField.VenueName].text(),
        maxLength = VENUE_NAME_MAX,
        keyboardOptions = words,
    )
    TextField(
        value = form.venueAddress,
        onValueChange = { onEvent(MeetupFormEvent.TextChanged(MeetupField.VenueAddress, it)) },
        label = stringResource(Android254Strings.OrganiseFormVenueAddress),
        modifier = Modifier.fillMaxWidth(),
        supportingText = stringResource(Android254Strings.OrganiseFormVenueAddressHelp),
        errorText = problems[MeetupField.VenueAddress].text(),
        maxLength = VENUE_ADDRESS_MAX,
        keyboardOptions = words,
    )
    TextField(
        value = form.venueDirections,
        onValueChange = { onEvent(MeetupFormEvent.TextChanged(MeetupField.VenueDirections, it)) },
        label = stringResource(Android254Strings.OrganiseFormVenueDirections),
        modifier = Modifier.fillMaxWidth(),
        supportingText = stringResource(Android254Strings.OrganiseFormVenueDirectionsHelp),
        errorText = problems[MeetupField.VenueDirections].text(),
        singleLine = false,
        maxLength = VENUE_DIRECTIONS_MAX,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
    TextField(
        value = form.venueMapUrl,
        onValueChange = { onEvent(MeetupFormEvent.TextChanged(MeetupField.VenueMapUrl, it)) },
        label = stringResource(Android254Strings.OrganiseFormVenueMap),
        modifier = Modifier.fillMaxWidth(),
        errorText = problems[MeetupField.VenueMapUrl].text(),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
    )
}

@Composable
private fun WifiFields(
    network: String,
    password: String,
    problems: Map<MeetupField, MeetupProblem>,
    onEvent: (MeetupFormEvent) -> Unit,
) {
    val exact = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Next)
    TextField(
        value = network,
        onValueChange = { onEvent(MeetupFormEvent.TextChanged(MeetupField.WifiNetwork, it)) },
        label = stringResource(Android254Strings.OrganiseFormWifiNetwork),
        modifier = Modifier.fillMaxWidth(),
        supportingText = stringResource(Android254Strings.OrganiseFormWifiHelp),
        errorText = problems[MeetupField.WifiNetwork].text(),
        maxLength = WIFI_NETWORK_MAX,
        keyboardOptions = exact,
    )
    TextField(
        value = password,
        onValueChange = { onEvent(MeetupFormEvent.TextChanged(MeetupField.WifiPassword, it)) },
        label = stringResource(Android254Strings.OrganiseFormWifiPassword),
        modifier = Modifier.fillMaxWidth(),
        errorText = problems[MeetupField.WifiPassword].text(),
        maxLength = WIFI_PASSWORD_MAX,
        keyboardOptions = exact,
    )
}

@Composable
internal fun TopicsSection(
    topics: List<MeetupChoice>,
    picked: Set<String>,
    problem: MeetupProblem?,
    onEvent: (MeetupFormEvent) -> Unit,
) {
    FormSection(title = stringResource(Android254Strings.OrganiseTopics)) {
        ChipGroup(
            label = stringResource(Android254Strings.OrganiseFormTopicsCount, picked.size, TOPICS_MAX),
            help = null,
            choices = topics,
            picked = picked,
            problem = problem,
            full = picked.size >= TOPICS_MAX,
            onClick = { onEvent(MeetupFormEvent.TopicClicked(it)) },
        )
    }
}

@Composable
internal fun TeamSection(
    team: List<MeetupChoice>,
    picked: Set<String>,
    problem: MeetupProblem?,
    onEvent: (MeetupFormEvent) -> Unit,
) {
    FormSection(title = stringResource(Android254Strings.OrganiseOrganisers)) {
        if (team.isEmpty()) {
            HelpText(stringResource(Android254Strings.OrganiseFormTeamEmpty))
        } else {
            ChipGroup(
                label = stringResource(Android254Strings.OrganiseFormTeam),
                help = stringResource(Android254Strings.OrganiseFormTeamHelp),
                choices = team,
                picked = picked,
                problem = problem,
                onClick = { onEvent(MeetupFormEvent.OrganiserClicked(it)) },
            )
        }
    }
}

@Composable
private fun ChipGroup(
    label: String,
    help: String?,
    choices: List<MeetupChoice>,
    picked: Set<String>,
    problem: MeetupProblem?,
    onClick: (String) -> Unit,
    full: Boolean = false,
) {
    val spacing = Android254Theme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        GroupLabel(text = label, isError = problem != null)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
            choices.forEach { choice ->
                Chip(
                    label = choice.label,
                    onClick = { onClick(choice.id) },
                    style = ChipStyle.Filter,
                    selected = choice.id in picked,
                    enabled = !full || choice.id in picked,
                )
            }
        }
        (problem.text() ?: help)?.let { HelpText(it, isError = problem != null) }
    }
}

@Composable
internal fun FormSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16)) {
        SectionHeader(title = title)
        content()
    }
}

@Composable
internal fun GroupLabel(
    text: String,
    isError: Boolean,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color =
            when (isError) {
                true -> MaterialTheme.colorScheme.error
                false -> MaterialTheme.colorScheme.onSurface
            },
    )
}

@Composable
internal fun HelpText(
    text: String,
    isError: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color =
            when (isError) {
                true -> MaterialTheme.colorScheme.error
                false -> MaterialTheme.colorScheme.onSurfaceVariant
            },
    )
}

@Composable
private fun MeetupProblem?.text(): String? = this?.let { stringResource(it.message()) }

private fun MeetupProblem.message(): StringResource =
    when (this) {
        MeetupProblem.TitleShort -> Android254Strings.OrganiseProblemTitle
        MeetupProblem.DescriptionMissing -> Android254Strings.OrganiseProblemDescription
        MeetupProblem.ChapterMissing -> Android254Strings.OrganiseProblemChapter
        MeetupProblem.DateMissing -> Android254Strings.OrganiseProblemDate
        MeetupProblem.DatePassed -> Android254Strings.OrganiseProblemDatePassed
        MeetupProblem.StartMissing -> Android254Strings.OrganiseProblemStart
        MeetupProblem.EndMissing -> Android254Strings.OrganiseProblemEnd
        MeetupProblem.EndBeforeStart -> Android254Strings.OrganiseProblemEndBeforeStart
        MeetupProblem.DoorsAfterStart -> Android254Strings.OrganiseProblemDoors
        MeetupProblem.LinkInvalid -> Android254Strings.OrganiseProblemLink
        MeetupProblem.VenueMissing -> Android254Strings.OrganiseProblemVenue
        MeetupProblem.VenueNameMissing -> Android254Strings.OrganiseProblemVenueName
        MeetupProblem.VenueAddressMissing -> Android254Strings.OrganiseProblemVenueAddress
        MeetupProblem.WifiNetworkMissing -> Android254Strings.OrganiseProblemWifiNetwork
        MeetupProblem.WifiPasswordMissing -> Android254Strings.OrganiseProblemWifiPassword
        MeetupProblem.SeatsInvalid -> Android254Strings.OrganiseProblemSeats
        MeetupProblem.SeatsTaken -> Android254Strings.OrganiseProblemSeatsTaken
        MeetupProblem.NotAccepted -> Android254Strings.OrganiseProblemRefused
    }

@Android254ComponentPreviews
@Composable
private fun PosterSectionPreview() {
    ComponentPreviewWrapper {
        PosterSection(poster = MeetupPoster.None, enabled = true, onPick = {}, onRemove = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun TopicsSectionPreview() {
    ComponentPreviewWrapper {
        TopicsSection(
            topics = listOf(MeetupChoice("compose", "Jetpack Compose"), MeetupChoice("testing", "Testing & CI/CD")),
            picked = setOf("compose"),
            problem = null,
            onEvent = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun TeamSectionPreview() {
    ComponentPreviewWrapper {
        TeamSection(team = emptyList(), picked = emptySet(), problem = null, onEvent = {})
    }
}
