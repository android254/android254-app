package ke.kotlinke.android254.feature.people.impl.connections.viewmodel

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.people.impl.tagBadge
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal class ConnectionsViewModel(
    connections: ConnectionRepository,
    connectivity: ConnectivityMonitor,
) : Android254ViewModel<ConnectionsUiState, ConnectionsEvent, ConnectionsEffect>(ConnectionsUiState()) {
    val connections: Flow<PagingData<ConnectionModel>> =
        connections
            .observeConnections()
            .map { page -> page.map { it.toModel() } }
            .cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            connectivity.isOnline.collect { online -> setState { copy(offline = !online) } }
        }
    }

    override fun onEvent(event: ConnectionsEvent) {
        when (event) {
            is ConnectionsEvent.OpenMember -> sendEffect(ConnectionsEffect.NavigateToMember(event.memberId))
        }
    }
}

private fun Connection.toModel(): ConnectionModel =
    ConnectionModel(
        id = member.id,
        name = member.displayName,
        githubHandle = member.githubHandle,
        avatarUrl = member.avatarUrl,
        overline = tagBadge(member.tags)?.uppercase(),
    )
