package ke.kotlinke.android254.feature.people.impl.blockedmembers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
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
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel.BlockedMemberModel
import ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel.BlockedMembersEvent
import ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel.BlockedMembersUiState
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 3

@Composable
internal fun BlockedMembersContent(
    state: BlockedMembersUiState,
    onEvent: (BlockedMembersEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.PeopleBlockedTitle), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = rememberWideLayout().sideMargin(), vertical = Android254Theme.spacing.space8),
            verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        ) {
            when (state) {
                BlockedMembersUiState.Loading -> {
                    items(count = SKELETON_ROWS, key = { "skeleton-$it" }) { SkeletonListItem() }
                }

                BlockedMembersUiState.Error -> {
                    centred {
                        StateMessage(
                            type = StateMessageType.Error,
                            title = stringResource(Android254Strings.PeopleBlockedErrorTitle),
                            body = stringResource(Android254Strings.PeopleBlockedErrorBody),
                            actionLabel = stringResource(Android254Strings.PeopleTryAgain),
                            onAction = { onEvent(BlockedMembersEvent.Retry) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                is BlockedMembersUiState.Loaded -> {
                    if (state.members.isEmpty()) {
                        centred {
                            StateMessage(
                                type = StateMessageType.Empty,
                                title = stringResource(Android254Strings.PeopleBlockedEmptyTitle),
                                body = stringResource(Android254Strings.PeopleBlockedEmptyBody),
                                icon = Android254Icons.Groups,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        blockedMembers(state, onUnblock = { onEvent(BlockedMembersEvent.Unblock(it)) })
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

private fun LazyListScope.blockedMembers(
    state: BlockedMembersUiState.Loaded,
    onUnblock: (MemberId) -> Unit,
) {
    item(key = "body") {
        Text(
            text = stringResource(Android254Strings.PeopleBlockedBody),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    items(state.members, key = { it.id.value }) { member ->
        BlockedMemberRow(
            name = member.name,
            githubHandle = member.githubHandle,
            avatarUrl = member.avatarUrl,
            unblocking = member.id in state.unblockingIds,
            onUnblock = { onUnblock(member.id) },
        )
    }
}

@Composable
private fun BlockedMemberRow(
    name: String,
    githubHandle: String,
    avatarUrl: String?,
    unblocking: Boolean,
    onUnblock: () -> Unit,
) {
    val unblockLabel = "${stringResource(Android254Strings.PeopleBlockedUnblock)} $name"
    Row(verticalAlignment = Alignment.CenterVertically) {
        ListItem(
            headline = name,
            modifier = Modifier.weight(1f),
            supporting = "@$githubHandle",
            leading = { Avatar(name = name, model = avatarUrl) },
        )
        Button(
            text =
                when (unblocking) {
                    true -> stringResource(Android254Strings.PeopleBlockedUnblocking)
                    false -> stringResource(Android254Strings.PeopleBlockedUnblock)
                },
            onClick = onUnblock,
            style = ButtonStyle.Outlined,
            enabled = !unblocking,
            modifier = Modifier.semantics { contentDescription = unblockLabel },
        )
    }
}

private class BlockedMembersPreviewProvider : PreviewParameterProvider<BlockedMembersUiState> {
    private val loaded =
        BlockedMembersUiState.Loaded(
            listOf(
                BlockedMemberModel(MemberId("brian"), "Brian Mwangi", "brian-mwangi", avatarUrl = null),
                BlockedMemberModel(MemberId("wanjiru"), "Wanjiru Kamau", "wanjiru", avatarUrl = null),
            ),
        )

    override val values: Sequence<BlockedMembersUiState> =
        sequenceOf(
            loaded,
            loaded.copy(unblockingIds = setOf(MemberId("brian"))),
            BlockedMembersUiState.Loaded(emptyList()),
            BlockedMembersUiState.Error,
            BlockedMembersUiState.Loading,
        )
}

@Android254ScreenPreviews
@Composable
private fun BlockedMembersContentPreview(
    @PreviewParameter(BlockedMembersPreviewProvider::class) state: BlockedMembersUiState,
) {
    ScreenPreviewWrapper {
        BlockedMembersContent(state = state, onEvent = {}, onBack = {})
    }
}
