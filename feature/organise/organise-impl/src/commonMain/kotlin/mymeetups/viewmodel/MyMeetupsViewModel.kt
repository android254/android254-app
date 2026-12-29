package ke.kotlinke.android254.feature.organise.impl.mymeetups.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.organiser.ManagedEventRepository
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.organiser.models.stageAt
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.platform.clipboard.ClipboardService
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.organise.api.ManageMeetupKey
import ke.kotlinke.android254.feature.organise.api.MeetupFormKey
import ke.kotlinke.android254.feature.organise.impl.venueName
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

private const val CALENDAR_LABEL = "Android254 calendar"
private const val MONTH_LETTERS = 3

internal class MyMeetupsViewModel(
    private val repository: ManagedEventRepository,
    private val clipboard: ClipboardService,
    private val clock: Clock,
) : Android254ViewModel<MyMeetupsUiState, MyMeetupsEvent, MyMeetupsEffect>(MyMeetupsUiState()) {
    private val calendarUrl = repository.calendarFeedUrl().getOrNull()
    private var loading: Job? = null

    init {
        setState { copy(hasCalendar = calendarUrl != null) }
    }

    override fun onEvent(event: MyMeetupsEvent) {
        when (event) {
            MyMeetupsEvent.Opened -> load()
            MyMeetupsEvent.RetryClicked -> load()
            MyMeetupsEvent.NewClicked -> sendEffect(MyMeetupsEffect.Navigate(MeetupFormKey()))
            is MyMeetupsEvent.MeetupClicked -> sendEffect(MyMeetupsEffect.Navigate(ManageMeetupKey(event.id)))
            MyMeetupsEvent.CopyCalendarClicked -> copyCalendar()
        }
    }

    private fun load() {
        if (loading?.isActive == true) {
            return
        }
        val hasMeetups = with(state.value) { !loading && !failed }
        setState { copy(loading = !hasMeetups, failed = false) }
        loading =
            viewModelScope.launch {
                repository
                    .events()
                    .onSuccess(::show)
                    .onFailure { error ->
                        val offline = error == DomainError.Network
                        setState { copy(loading = false, failed = !hasMeetups, offline = offline) }
                        if (hasMeetups) {
                            sendEffect(MyMeetupsEffect.RefreshFailed(offline))
                        }
                    }
            }
    }

    private fun show(meetups: List<ManagedEventDomain>) {
        val now = clock.now()
        val byStage = meetups.groupBy { it.stageAt(now) }
        val earlier = byStage[EventStageDomain.Past].orEmpty() + byStage[EventStageDomain.Cancelled].orEmpty()
        setState {
            copy(
                loading = false,
                failed = false,
                drafts = byStage[EventStageDomain.Draft].orEmpty().sortedBy { it.startsAt }.map { it.toRow(now) },
                upcoming = byStage[EventStageDomain.Upcoming].orEmpty().sortedBy { it.startsAt }.map { it.toRow(now) },
                earlier = earlier.sortedByDescending { it.startsAt }.map { it.toRow(now) },
            )
        }
    }

    private fun copyCalendar() {
        val url = calendarUrl ?: return
        clipboard
            .copyText(label = CALENDAR_LABEL, text = url)
            .onSuccess { sendEffect(MyMeetupsEffect.CalendarCopied) }
            .onFailure { sendEffect(MyMeetupsEffect.CalendarCopyFailed) }
    }
}

private fun ManagedEventDomain.toRow(now: Instant): MeetupRow {
    val date = startsAt.toEatDate()
    val stage = stageAt(now)
    return MeetupRow(
        id = id.value,
        title = title,
        month = date.month.name.take(MONTH_LETTERS),
        day = date.day.toString(),
        timeOrYear =
            when (stage) {
                EventStageDomain.Draft, EventStageDomain.Upcoming -> startsAt.formatEatClockTime()
                EventStageDomain.Past, EventStageDomain.Cancelled -> date.year.toString()
            },
        venue = location.venueName(),
        stage = stage,
        announced = announcedAt != null,
        goingCount = goingCount,
        capacity = capacity,
    )
}
