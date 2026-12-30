package ke.kotlinke.android254.feature.organise.impl.form.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.organiser.ManagedEventRepository
import ke.kotlinke.android254.core.domain.organiser.OrganiserChoicesRepository
import ke.kotlinke.android254.core.domain.organiser.models.EventFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
internal class MeetupFormViewModel(
    private val eventId: EventId?,
    private val copiedFrom: EventId?,
    private val meetups: ManagedEventRepository,
    private val choices: OrganiserChoicesRepository,
    private val members: MemberRepository,
    private val chapters: ChapterRepository,
    private val topics: TopicRepository,
    private val clock: Clock,
) : Android254ViewModel<MeetupFormUiState, MeetupFormEvent, MeetupFormEffect>(
        MeetupFormUiState(mode = modeOf(eventId, copiedFrom), today = clock.now().toEatDate()),
    ) {
    private val requestKey = Uuid.random().toString()
    private var savedForm = MeetupForm()
    private var savedPosterUrl: String? = null

    init {
        load()
    }

    override fun onEvent(event: MeetupFormEvent) {
        when (event) {
            is MeetupFormEvent.TextChanged -> changeText(event.field, event.text)
            is MeetupFormEvent.ChapterClicked -> change(MeetupField.Chapter) { copy(chapterId = event.id) }
            is MeetupFormEvent.PlaceChanged -> change(MeetupField.JoinUrl, MeetupField.Venue) { copy(online = event.online) }
            is MeetupFormEvent.VenueClicked -> pickVenue(event.venue)
            is MeetupFormEvent.TopicClicked -> toggleTopic(event.id)
            is MeetupFormEvent.OrganiserClicked -> change(MeetupField.Organisers) { copy(organiserIds = organiserIds.toggled(event.id)) }
            is MeetupFormEvent.PickerOpened -> setState { copy(picker = event.picker) }
            MeetupFormEvent.PickerDismissed -> setState { copy(picker = null) }
            is MeetupFormEvent.DatePicked -> pick(MeetupField.Date) { copy(date = event.date) }
            is MeetupFormEvent.TimePicked -> pickTime(event)
            MeetupFormEvent.DoorsCleared -> change(MeetupField.Doors) { copy(doorsOpenAt = null) }
            is MeetupFormEvent.PosterPicked -> pickPoster(event.jpeg)
            MeetupFormEvent.PosterRemoved -> setPoster(MeetupPoster.None)
            MeetupFormEvent.SaveClicked -> save()
            MeetupFormEvent.BackClicked -> back()
            MeetupFormEvent.DiscardConfirmed -> discard()
            MeetupFormEvent.DiscardDismissed -> setState { copy(confirmDiscard = false) }
            MeetupFormEvent.RetryClicked -> load()
        }
    }

    private fun load() {
        setState { copy(loading = true, failed = false) }
        viewModelScope.launch {
            coroutineScope {
                var offline = false
                val noteOffline: (DomainError) -> Unit = { error -> offline = offline || error == DomainError.Network }
                val me = async { members.observeMe().first().getOrNull() }
                val team = async { choices.team().onFailure(noteOffline).getOrNull() }
                val venues = async { choices.venues().onFailure(noteOffline).getOrNull() }
                val source = (eventId ?: copiedFrom)?.let { id -> async { meetups.event(id).onFailure(noteOffline).getOrNull() } }
                val event = source?.await()
                val teamList = team.await()
                val venueList = venues.await()
                if (teamList == null || venueList == null || (source != null && event == null)) {
                    setState { copy(loading = false, failed = true, offline = offline) }
                } else {
                    show(event, me.await(), teamList, venueList)
                }
            }
        }
    }

    private suspend fun show(
        event: ManagedEventDomain?,
        me: Member?,
        team: List<MemberSummary>,
        venues: List<Venue>,
    ) {
        val allChapters = chapters.observeChapters().first()
        val allTopics = topics.observeTopics().first()
        savedPosterUrl = event?.posterUrl
        savedForm =
            when {
                event == null -> {
                    MeetupForm(
                        chapterId = me?.homeChapter?.id?.value ?: allChapters.singleOrNull()?.id?.value,
                        venue = MeetupVenue.Another.takeIf { venues.isEmpty() },
                    )
                }

                eventId == null -> {
                    event.toForm(me?.id).copy(date = null)
                }

                else -> {
                    event.toForm(me?.id)
                }
            }
        setState {
            copy(
                loading = false,
                form = savedForm,
                poster = savedPosterUrl?.let(MeetupPoster::Saved) ?: MeetupPoster.None,
                chapters = allChapters.map { MeetupChoice(it.id.value, it.name) },
                venues = venues.map { MeetupVenueChoice(it.id.value, it.name, it.address, it.wifi) },
                topics = allTopics.filterNot { it.isCustom }.map { MeetupChoice(it.id.value, it.name) },
                team = team.filter { it.id != me?.id }.map { MeetupChoice(it.id.value, it.displayName) },
            )
        }
    }

    private fun changeText(
        field: MeetupField,
        text: String,
    ) {
        change(field) {
            when (field) {
                MeetupField.Title -> copy(title = text)
                MeetupField.Description -> copy(description = text)
                MeetupField.JoinUrl -> copy(joinUrl = text)
                MeetupField.VenueName -> copy(venueName = text)
                MeetupField.VenueAddress -> copy(venueAddress = text)
                MeetupField.VenueDirections -> copy(venueDirections = text)
                MeetupField.VenueMapUrl -> copy(venueMapUrl = text)
                MeetupField.WifiNetwork -> copy(wifiNetwork = text)
                MeetupField.WifiPassword -> copy(wifiPassword = text)
                MeetupField.Seats -> copy(seats = text.filter { it in '0'..'9' }.take(SEATS_MAX_DIGITS))
                else -> this
            }
        }
    }

    private fun pickVenue(venue: MeetupVenue) {
        if (venue == state.value.form.venue) {
            return
        }
        val wifi =
            state.value.venues
                .firstOrNull { MeetupVenue.Saved(it.id) == venue }
                ?.wifi
        change(MeetupField.Venue, MeetupField.WifiNetwork, MeetupField.WifiPassword) {
            when (venue) {
                savedForm.venue -> copy(venue = venue, wifiNetwork = savedForm.wifiNetwork, wifiPassword = savedForm.wifiPassword)
                else -> copy(venue = venue, wifiNetwork = wifi?.network.orEmpty(), wifiPassword = wifi?.password.orEmpty())
            }
        }
    }

    private fun toggleTopic(id: String) {
        val picked = state.value.form.topicIds
        if (id in picked || picked.size < TOPICS_MAX) {
            change(MeetupField.Topics) { copy(topicIds = picked.toggled(id)) }
        }
    }

    private fun pickTime(event: MeetupFormEvent.TimePicked) {
        when (state.value.picker) {
            MeetupPicker.Start -> pick(MeetupField.Start) { copy(startsAt = event.time) }
            MeetupPicker.End -> pick(MeetupField.End) { copy(endsAt = event.time) }
            MeetupPicker.Doors -> pick(MeetupField.Doors) { copy(doorsOpenAt = event.time) }
            MeetupPicker.Date, null -> Unit
        }
    }

    private fun pick(
        field: MeetupField,
        update: MeetupForm.() -> MeetupForm,
    ) {
        setState { copy(picker = null) }
        change(field, update = update)
    }

    private fun change(
        vararg fields: MeetupField,
        update: MeetupForm.() -> MeetupForm,
    ) {
        setState {
            val next = form.update()
            copy(form = next, problems = problems - fields.toSet(), changed = isChanged(next, poster))
        }
    }

    private fun pickPoster(jpeg: ByteArray?) {
        when (jpeg) {
            null -> sendEffect(MeetupFormEffect.PosterUnreadable)
            else -> setPoster(MeetupPoster.Picked(jpeg))
        }
    }

    private fun setPoster(poster: MeetupPoster) {
        setState { copy(poster = poster, changed = isChanged(form, poster)) }
    }

    private fun isChanged(
        form: MeetupForm,
        poster: MeetupPoster,
    ): Boolean = form != savedForm || poster is MeetupPoster.Picked || (poster == MeetupPoster.None && savedPosterUrl != null)

    private fun back() {
        when {
            state.value.saving -> Unit
            state.value.changed -> setState { copy(confirmDiscard = true) }
            else -> sendEffect(MeetupFormEffect.Close)
        }
    }

    private fun discard() {
        setState { copy(confirmDiscard = false) }
        sendEffect(MeetupFormEffect.Close)
    }

    private fun save() {
        if (!state.value.canSave) {
            return
        }
        val problems = state.value.form.problems(clock.now())
        val form = state.value.form.toDomain(copiedFrom)
        setState { copy(problems = problems) }
        if (problems.isNotEmpty() || form == null) {
            sendEffect(MeetupFormEffect.CheckAnswers)
            return
        }
        setState { copy(saving = true) }
        viewModelScope.launch {
            when (val saved = push(form)) {
                is DomainResult.Success -> {
                    val posterSaved = savePoster(saved.value.id)
                    sendEffect(MeetupFormEffect.Saved(eventId = saved.value.id.value, isNew = eventId == null, posterSaved = posterSaved))
                }

                is DomainResult.Failure -> {
                    refuse(saved.error)
                }
            }
        }
    }

    private suspend fun push(form: EventFormDomain): DomainResult<ManagedEventDomain> =
        when (eventId) {
            null -> meetups.create(form, requestKey)
            else -> meetups.update(eventId, form)
        }

    private suspend fun savePoster(id: EventId): Boolean {
        var saved = true
        val poster = state.value.poster
        when {
            poster is MeetupPoster.Picked -> meetups.setPoster(id, poster.jpeg).onFailure { saved = false }
            poster == MeetupPoster.None && savedPosterUrl != null -> meetups.removePoster(id).onFailure { saved = false }
        }
        return saved
    }

    private fun refuse(error: DomainError) {
        val field = fieldNamed((error as? DomainError.Validation)?.field)
        setState { copy(saving = false, problems = field?.let { mapOf(it to it.refusal()) }.orEmpty()) }
        sendEffect(
            when {
                field != null -> MeetupFormEffect.CheckAnswers
                error is DomainError.Conflict -> MeetupFormEffect.SaveRefused
                else -> MeetupFormEffect.SaveFailed(offline = error == DomainError.Network)
            },
        )
    }
}

private fun modeOf(
    eventId: EventId?,
    copiedFrom: EventId?,
): MeetupFormMode =
    when {
        eventId != null -> MeetupFormMode.Edit
        copiedFrom != null -> MeetupFormMode.Copy
        else -> MeetupFormMode.New
    }

private fun Set<String>.toggled(id: String): Set<String> =
    when (id) {
        in this -> this - id
        else -> this + id
    }
