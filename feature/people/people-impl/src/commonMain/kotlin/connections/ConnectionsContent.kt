package ke.kotlinke.android254.feature.people.impl.connections

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.isNetworkFailure
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.ListItem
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
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.people.impl.connections.viewmodel.ConnectionModel
import ke.kotlinke.android254.feature.people.impl.connections.viewmodel.ConnectionsEvent
import ke.kotlinke.android254.feature.people.impl.network.appendFooterItem
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 4

@Composable
internal fun ConnectionsContent(
    connections: LazyPagingItems<ConnectionModel>,
    offline: Boolean,
    onEvent: (ConnectionsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val refresh = connections.loadState.refresh
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.PeopleConnectionsTitle), onBack = onBack) },
    ) { padding ->
        val spacing = Android254Theme.spacing
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding =
                PaddingValues(
                    horizontal = rememberWideLayout().sideMargin() - spacing.screenMargin,
                    vertical = spacing.space8,
                ),
        ) {
            when {
                connections.itemCount > 0 -> {
                    items(connections.itemCount, key = connections.itemKey { it.id.value }) { index ->
                        connections[index]?.let { connection ->
                            ConnectionRow(
                                name = connection.name,
                                githubHandle = connection.githubHandle,
                                avatarUrl = connection.avatarUrl,
                                overline = connection.overline,
                                onOpen = { onEvent(ConnectionsEvent.OpenMember(connection.id)) },
                            )
                        }
                    }
                    appendFooterItem(connections.loadState.append, onRetry = { connections.retry() })
                }

                refresh is LoadState.Loading -> {
                    items(count = SKELETON_ROWS, key = { "skeleton-$it" }) { SkeletonListItem() }
                }

                refresh is LoadState.Error -> {
                    centred {
                        ConnectionsError(
                            offline = offline,
                            unreachable = offline || refresh.error.isNetworkFailure(),
                            onRetry = { connections.retry() },
                        )
                    }
                }

                else -> {
                    centred {
                        StateMessage(
                            type = StateMessageType.Empty,
                            title = stringResource(Android254Strings.PeopleConnectionsEmptyTitle),
                            body = stringResource(Android254Strings.PeopleConnectionsEmptyBody),
                            icon = Android254Icons.Groups,
                            actionLabel = stringResource(Android254Strings.PeopleConnectionsEmptyAction),
                            onAction = onBack,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.centred(content: @Composable () -> Unit) {
    item(key = "message") {
        Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun ConnectionsError(
    offline: Boolean,
    unreachable: Boolean,
    onRetry: () -> Unit,
) {
    StateMessage(
        type =
            when (offline) {
                true -> StateMessageType.Offline
                false -> StateMessageType.Error
            },
        title = stringResource(Android254Strings.PeopleConnectionsErrorTitle),
        body = failureText(unreachable, whenOffline = Android254Strings.PeopleConnectionsErrorBody),
        actionLabel = stringResource(Android254Strings.PeopleTryAgain),
        onAction = onRetry,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ConnectionRow(
    name: String,
    githubHandle: String,
    avatarUrl: String?,
    overline: String?,
    onOpen: () -> Unit,
) {
    ListItem(
        headline = name,
        overline = overline,
        supporting = "@$githubHandle",
        leading = { Avatar(name = name, model = avatarUrl) },
        trailing = {
            Icon(
                painter = painterResource(Android254Icons.ChevronRight),
                contentDescription = null,
                modifier = Modifier.size(Android254Theme.sizes.iconMd),
            )
        },
        onClick = onOpen,
    )
}

private data class ConnectionsSample(
    val connections: List<ConnectionModel>,
    val refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = true),
    val offline: Boolean = false,
)

private class ConnectionsPreviewProvider : PreviewParameterProvider<ConnectionsSample> {
    override val values: Sequence<ConnectionsSample> =
        sequenceOf(
            ConnectionsSample(
                listOf(
                    ConnectionModel(MemberId("brian"), "Brian Mwangi", "brian-mwangi", avatarUrl = null, overline = "SPEAKER"),
                    ConnectionModel(MemberId("wanjiru"), "Wanjiru Kamau", "wanjiru", avatarUrl = null, overline = null),
                ),
            ),
            ConnectionsSample(emptyList()),
            ConnectionsSample(emptyList(), refresh = LoadState.Loading),
            ConnectionsSample(emptyList(), refresh = LoadState.Error(IllegalStateException("Not loaded"))),
            ConnectionsSample(emptyList(), refresh = LoadState.Error(IllegalStateException("Not loaded")), offline = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun ConnectionsContentPreview(
    @PreviewParameter(ConnectionsPreviewProvider::class) sample: ConnectionsSample,
) {
    val idle = LoadState.NotLoading(endOfPaginationReached = true)
    val page = PagingData.from(sample.connections, sourceLoadStates = LoadStates(refresh = sample.refresh, prepend = idle, append = idle))
    ScreenPreviewWrapper {
        ConnectionsContent(
            connections = flowOf(page).collectAsLazyPagingItems(),
            offline = sample.offline,
            onEvent = {},
            onBack = {},
        )
    }
}
