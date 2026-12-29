package ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.firstName
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.ratings.models.prompt
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek

internal class RateMeetupViewModel(
    private val eventId: EventId,
    private val ratings: RatingRepository,
    private val members: MemberRepository,
) : Android254ViewModel<RateMeetupUiState, RateMeetupEvent, RateMeetupEffect>(RateMeetupUiState()) {
    private var closesOn = DayOfWeek.FRIDAY
    private var skipping = false

    init {
        load()
        observeName()
    }

    override fun onEvent(event: RateMeetupEvent) {
        when (event) {
            RateMeetupEvent.RetryClicked -> load()
            is RateMeetupEvent.TalkRated -> changeTalk(event.sessionId) { copy(stars = event.stars) }
            is RateMeetupEvent.TalkCommentChanged -> changeTalk(event.sessionId) { copy(comment = event.comment) }
            is RateMeetupEvent.MeetupRated -> change { copy(meetup = meetup.copy(stars = event.stars)) }
            is RateMeetupEvent.CommentChanged -> change { copy(meetup = meetup.copy(comment = event.comment)) }
            is RateMeetupEvent.FirstMeetupAnswered -> change { answerFirstMeetup(event.firstMeetup) }
            RateMeetupEvent.SkipClicked -> skip()
            RateMeetupEvent.SendClicked -> send()
        }
    }

    private fun RateMeetupUiState.answerFirstMeetup(answer: Boolean): RateMeetupUiState = copy(meetup = meetup.copy(firstMeetup = answer.takeUnless { it == meetup.firstMeetup }))

    private fun changeTalk(
        sessionId: String,
        update: TalkRow.() -> TalkRow,
    ) = change {
        copy(
            talks =
                talks.map { row ->
                    when (row.sessionId) {
                        sessionId -> row.update()
                        else -> row
                    }
                },
        )
    }

    private fun change(update: RateMeetupUiState.() -> RateMeetupUiState) {
        if (!state.value.sending) {
            setState(update)
        }
    }

    private fun load() {
        setState { copy(phase = RateMeetupPhase.Loading) }
        viewModelScope.launch {
            ratings
                .myRatings(eventId)
                .onSuccess { mine ->
                    closesOn = mine.prompt().closesOn
                    setState { showing(mine) }
                }.onFailure { error -> setState { copy(phase = RateMeetupPhase.Failed, offline = error == DomainError.Network) } }
        }
    }

    private fun observeName() {
        viewModelScope.launch {
            members.observeMe().collect { result ->
                result.onSuccess { me -> setState { copy(firstName = me.firstName.takeIf { it.isNotBlank() }) } }
            }
        }
    }

    private fun skip() {
        if (skipping || state.value.sending) {
            return
        }
        skipping = true
        viewModelScope.launch {
            ratings.skip(eventId)
            sendEffect(RateMeetupEffect.Skipped(closesOn))
        }
    }

    private fun send() {
        if (!state.value.canSend) {
            return
        }
        val form = state.value.toForm()
        setState { copy(sending = true) }
        viewModelScope.launch {
            ratings
                .save(eventId, form)
                .onSuccess { setState { copy(sending = false, saved = form, phase = RateMeetupPhase.Thanks) } }
                .onFailure { error ->
                    setState { copy(sending = false) }
                    when (error) {
                        is DomainError.Conflict -> setState { copy(phase = RateMeetupPhase.Closed) }
                        else -> sendEffect(RateMeetupEffect.SendFailed(offline = error == DomainError.Network))
                    }
                }
        }
    }
}
