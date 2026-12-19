package ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.talks.CallForSpeakers
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
import ke.kotlinke.android254.feature.talks.api.TalkDetailsKey
import ke.kotlinke.android254.feature.talks.impl.mytalks.section
import ke.kotlinke.android254.feature.talks.impl.mytalks.toMyTalkRow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
internal class MyTalksViewModel(
    private val repository: TalkSubmissionRepository,
    connectivity: ConnectivityMonitor,
    private val clock: Clock = Clock.System,
) : Android254ViewModel<MyTalksUiState, MyTalksEvent, MyTalksEffect>(MyTalksUiState()) {
    private val retries = MutableStateFlow(0)

    val rows: Flow<PagingData<MyTalksItem>> =
        retries
            .flatMapLatest { repository.observeMySubmissions(decidedFirst = state.value.callClosed) }
            .map { page -> page.toItems() }
            .cachedIn(viewModelScope)

    init {
        setState { copy(callClosed = clock.now() >= CallForSpeakers.closesAt) }
        viewModelScope.launch {
            connectivity.isOnline.collect { online -> setState { copy(offline = !online) } }
        }
    }

    override fun onEvent(event: MyTalksEvent) {
        when (event) {
            MyTalksEvent.StartNewTalkClicked -> {
                sendEffect(MyTalksEffect.Navigate(SubmitTalkKey()))
            }

            is MyTalksEvent.RowClicked -> {
                val key =
                    when (event.opensForm) {
                        true -> SubmitTalkKey(event.id)
                        false -> TalkDetailsKey(event.id)
                    }
                sendEffect(MyTalksEffect.Navigate(key))
            }

            MyTalksEvent.RetryClicked -> {
                retries.update { it + 1 }
            }
        }
    }

    private fun PagingData<TalkSubmission>.toItems(): PagingData<MyTalksItem> {
        val now = clock.now()
        val current = state.value
        return map<_, MyTalksItem.Row> { talk ->
            MyTalksItem.Row(talk.toMyTalkRow(now, current.callClosed, current.closesAt), talk.section())
        }.insertSeparators<MyTalksItem.Row, MyTalksItem> { before, after ->
            when {
                after == null -> null
                before == null || before.section != after.section -> MyTalksItem.Header(after.section)
                else -> null
            }
        }
    }
}
