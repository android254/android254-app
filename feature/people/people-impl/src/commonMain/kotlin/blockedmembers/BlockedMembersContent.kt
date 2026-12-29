package ke.kotlinke.android254.feature.people.impl.blockedmembers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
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
import ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel.BlockedMemberModel
import ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel.BlockedMembersEvent
import ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel.BlockedMembersUiState
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 3
private const val STACKED_FONT_SCALE = 1.5f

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
        val spacing = Android254Theme.spacing
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding =
                PaddingValues(
                    horizontal = rememberWideLayout().sideMargin() - spacing.screenMargin,
                    vertical = spacing.space8,
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            when (state) {
                BlockedMembersUiState.Loading -> {
                    items(count = SKELETON_ROWS, key = { "skeleton-$it" }) { SkeletonListItem() }
                }

                is BlockedMembersUiState.Error -> {
                    item(key = "error") {
                        StateMessage(
                            type = StateMessageType.Error,
                            title = stringResource(Android254Strings.PeopleBlockedErrorTitle),
                            body = failureText(state.offline, whenOffline = Android254Strings.PeopleBlockedErrorBody),
                            actionLabel = stringResource(Android254Strings.PeopleBlockedRetry),
                            onAction = { onEvent(BlockedMembersEvent.Retry) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                is BlockedMembersUiState.Loaded -> {
                    if (state.members.isEmpty()) {
                        item(key = "empty") {
                            StateMessage(
                                type = StateMessageType.Empty,
                                title = stringResource(Android254Strings.PeopleBlockedEmptyTitle),
                                body = stringResource(Android254Strings.PeopleBlockedEmptyBody),
                                icon = Android254Icons.Lock,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        blockedMembers(state, onUnblock = { onEvent(BlockedMembersEvent.UnblockClicked(it)) })
                    }
                }
            }
        }
    }
    val confirming = (state as? BlockedMembersUiState.Loaded)?.confirming
    if (confirming != null) {
        UnblockDialog(
            firstName = confirming.firstName,
            onConfirm = { onEvent(BlockedMembersEvent.UnblockConfirmed) },
            onDismiss = { onEvent(BlockedMembersEvent.UnblockDismissed) },
        )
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
            modifier = Modifier.padding(horizontal = Android254Theme.spacing.screenMargin),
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
    val spacing = Android254Theme.spacing
    if (LocalDensity.current.fontScale >= STACKED_FONT_SCALE) {
        Column {
            BlockedMember(name = name, githubHandle = githubHandle, avatarUrl = avatarUrl)
            UnblockButton(
                name = name,
                unblocking = unblocking,
                onClick = onUnblock,
                modifier = Modifier.padding(start = spacing.screenMargin + spacing.space48),
            )
        }
    } else {
        Row(
            modifier = Modifier.padding(end = spacing.screenMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BlockedMember(name = name, githubHandle = githubHandle, avatarUrl = avatarUrl, modifier = Modifier.weight(1f))
            UnblockButton(name = name, unblocking = unblocking, onClick = onUnblock)
        }
    }
}

@Composable
private fun BlockedMember(
    name: String,
    githubHandle: String,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
) {
    ListItem(
        headline = name,
        modifier = modifier,
        supporting = "@$githubHandle",
        leading = { Avatar(name = name, model = avatarUrl) },
    )
}

@Composable
private fun UnblockButton(
    name: String,
    unblocking: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = "${stringResource(Android254Strings.PeopleBlockedUnblock)} $name"
    Button(
        text =
            when (unblocking) {
                true -> stringResource(Android254Strings.PeopleBlockedUnblocking)
                false -> stringResource(Android254Strings.PeopleBlockedUnblock)
            },
        onClick = onClick,
        style = ButtonStyle.Text,
        enabled = !unblocking,
        modifier = modifier.semantics { contentDescription = label },
    )
}

@Composable
private fun UnblockDialog(
    firstName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(Android254Strings.PeopleBlockedConfirmTitle, firstName),
        body = stringResource(Android254Strings.PeopleBlockedConfirmBody, firstName),
        confirmLabel = stringResource(Android254Strings.PeopleBlockedUnblock),
        dismissLabel = stringResource(Android254Strings.PeopleBlockedCancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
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
            loaded.copy(confirming = loaded.members.first()),
            loaded.copy(unblockingIds = setOf(MemberId("brian"))),
            BlockedMembersUiState.Loaded(emptyList()),
            BlockedMembersUiState.Error(offline = true),
            BlockedMembersUiState.Error(offline = false),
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
