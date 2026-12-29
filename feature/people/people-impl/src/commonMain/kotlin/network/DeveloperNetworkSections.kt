package ke.kotlinke.android254.feature.people.impl.network

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.paging.LoadState
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.MemberCard
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val MESSAGE_KEY = "message"
private const val SKELETON_ROWS = 3
private const val SKELETON_CARDS = 2
private const val NETWORK_SKELETON_TITLE = 0.6f

/** The filter chips, in a row that scrolls past the screen margins. */
@Composable
internal fun PeopleFilterRow(
    selected: PeopleFilter,
    onSelect: (PeopleFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = Android254Theme.spacing.screenMargin),
        horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(PeopleFilter.chips, key = { it.chipKey() }) { filter ->
            Chip(
                label = filter.chipLabel(),
                onClick = { onSelect(filter) },
                style = ChipStyle.Filter,
                selected = filter == selected,
            )
        }
    }
}

private fun PeopleFilter.chipKey(): String =
    when (this) {
        PeopleFilter.Everyone -> "everyone"
        PeopleFilter.OpenToWork -> "open-to-work"
        is PeopleFilter.Tag -> id.value
    }

@Composable
private fun PeopleFilter.chipLabel(): String =
    when (this) {
        PeopleFilter.Everyone -> stringResource(Android254Strings.PeopleChipEveryone)

        PeopleFilter.OpenToWork -> stringResource(Android254Strings.PeopleChipOpenToWork)

        // The chip list is fixed in the app, so each tag it holds has its own label.
        is PeopleFilter.Tag -> stringResource(tagChipLabel(id.value))
    }

private fun tagChipLabel(id: String) =
    when (id) {
        "mentor" -> Android254Strings.PeopleChipMentors
        else -> Android254Strings.PeopleChipSpeakers
    }

/** People you should meet: the header and a row of cards. */
internal fun LazyListScope.suggestionItems(
    suggestions: List<SuggestionModel>,
    newMember: Boolean,
    onConnect: (SuggestionModel) -> Unit,
) {
    if (suggestions.isEmpty()) {
        return
    }
    val titleRes =
        when {
            newMember -> Android254Strings.PeopleSuggestionsNewTitle
            else -> Android254Strings.PeopleSuggestionsTitle
        }
    val overlineRes =
        when {
            newMember -> Android254Strings.PeopleSuggestionsNewOverline
            else -> Android254Strings.PeopleSuggestionsOverline
        }
    item(key = "suggestions-header") {
        SectionHeader(
            title = stringResource(titleRes),
            overline = stringResource(overlineRes),
            modifier = Modifier.padding(horizontal = Android254Theme.spacing.screenMargin),
        )
    }
    item(key = "suggestions") {
        // A plain Row, not a LazyRow: lazy layouts can't be asked for intrinsic sizes. Suggestions are capped at 10.
        Row(
            modifier =
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .height(IntrinsicSize.Max)
                    .padding(horizontal = Android254Theme.spacing.screenMargin),
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.inlineGap),
        ) {
            suggestions.forEach { card ->
                MemberCard(
                    name = card.name,
                    overline = card.overline,
                    sharedTopics = card.sharedTopicsLine.orEmpty(),
                    connected = false,
                    requested = card.requested,
                    onConnect = { onConnect(card) },
                    fillHeight = true,
                    avatarUrl = card.avatarUrl,
                )
            }
        }
    }
}

/** The "Members" header. */
@Composable
internal fun MembersHeader(modifier: Modifier = Modifier) {
    SectionHeader(
        title = stringResource(Android254Strings.PeopleMembersTitle),
        overline = stringResource(Android254Strings.PeopleMembersOverline),
        modifier = modifier.padding(horizontal = Android254Theme.spacing.screenMargin),
    )
}

/** One member in the list. A [selected] row is the one whose profile is open beside the list. */
@Composable
internal fun MemberRow(
    member: MemberRowModel,
    selected: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val selectedModifier =
        if (selected) {
            Modifier
                .background(colors.primaryContainer)
                .border(BorderStroke(Android254Theme.sizes.selectedCardBorder, colors.primary))
        } else {
            Modifier
        }
    ListItem(
        headline = member.name,
        overline = member.overline,
        supporting = member.headline,
        leading = { Avatar(name = member.name, model = member.avatarUrl, size = AvatarSize.MD) },
        trailing = {
            Icon(
                painter = painterResource(Android254Icons.ChevronRight),
                contentDescription = null,
                modifier = Modifier.size(Android254Theme.sizes.iconMd),
            )
        },
        onClick = onOpen,
        modifier = modifier.then(selectedModifier),
    )
}

/** The list's footer while the next page loads, or a retry when it failed. */
internal fun LazyListScope.appendFooterItem(
    append: LoadState,
    onRetry: () -> Unit,
) {
    when (append) {
        is LoadState.Loading -> {
            item(key = "append-loading") { SkeletonListItem() }
        }

        is LoadState.Error -> {
            item(key = "append-error") {
                Button(
                    text = stringResource(Android254Strings.PeopleTryAgain),
                    onClick = onRetry,
                    style = ButtonStyle.Text,
                )
            }
        }

        is LoadState.NotLoading -> {}
    }
}

/** What replaces the lists: skeletons while loading, or a centred message. */
internal fun LazyListScope.networkMessageItems(
    message: NetworkMessage,
    onClear: () -> Unit,
    onRetry: () -> Unit,
) {
    when (message) {
        NetworkMessage.Loading -> {
            loadingItems()
        }

        is NetworkMessage.NoResults -> {
            item(key = MESSAGE_KEY) {
                StateMessage(
                    type = StateMessageType.Empty,
                    title = stringResource(Android254Strings.PeopleNoResultsTitleQuery, message.query),
                    body = stringResource(Android254Strings.PeopleNoResultsBodyQuery),
                    icon = Android254Icons.GroupsFilled,
                    actionLabel = stringResource(Android254Strings.PeopleNoResultsAction),
                    onAction = onClear,
                )
            }
        }

        NetworkMessage.NoResultsForFilter -> {
            item(key = MESSAGE_KEY) {
                StateMessage(
                    type = StateMessageType.Empty,
                    title = stringResource(Android254Strings.PeopleNoResultsTitleFilter),
                    body = stringResource(Android254Strings.PeopleNoResultsBodyFilter),
                    icon = Android254Icons.GroupsFilled,
                    actionLabel = stringResource(Android254Strings.PeopleNoResultsAction),
                    onAction = onClear,
                )
            }
        }

        is NetworkMessage.Error -> {
            item(key = MESSAGE_KEY) {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.PeopleErrorTitle),
                    body = failureText(message.unreachable, whenOffline = Android254Strings.PeopleErrorBody),
                    actionLabel = stringResource(Android254Strings.PeopleTryAgain),
                    onAction = onRetry,
                )
            }
        }

        NetworkMessage.Offline -> {
            item(key = MESSAGE_KEY) {
                StateMessage(
                    type = StateMessageType.Offline,
                    title = stringResource(Android254Strings.PeopleOfflineTitle),
                    body = stringResource(Android254Strings.PeopleOfflineBody),
                    actionLabel = stringResource(Android254Strings.PeopleTryAgain),
                    onAction = onRetry,
                )
            }
        }

        NetworkMessage.Guest -> {
            item(key = MESSAGE_KEY) {
                StateMessage(
                    type = StateMessageType.Empty,
                    title = stringResource(Android254Strings.PeopleGuestTitle),
                    body = stringResource(Android254Strings.PeopleGuestBody),
                    icon = Android254Icons.GroupsFilled,
                )
            }
        }
    }
}

/** The Loading frame: a network row, two cards, the Members header and list rows, all as placeholders. */
private fun LazyListScope.loadingItems() {
    item(key = "loading-network") {
        val spacing = Android254Theme.spacing
        Row(
            Modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
            horizontalArrangement = Arrangement.spacedBy(spacing.space16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Skeleton(Modifier.size(spacing.space40))
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                Skeleton(Modifier.fillMaxWidth(NETWORK_SKELETON_TITLE).height(spacing.space12))
                Skeleton(Modifier.fillMaxWidth().height(spacing.space12))
            }
        }
    }
    item(key = "loading-cards") {
        val spacing = Android254Theme.spacing
        Row(
            Modifier.padding(horizontal = spacing.screenMargin),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            repeat(SKELETON_CARDS) {
                Skeleton(
                    Modifier.size(Android254Theme.sizes.memberCardWidth, spacing.space64 * 3),
                    shape = Android254Theme.shapes.card,
                )
            }
        }
    }
    item(key = "loading-header") { MembersHeader(Modifier.padding(top = Android254Theme.spacing.space16)) }
    items(SKELETON_ROWS, key = { "loading-row-$it" }) { SkeletonListItem() }
}

@Composable
internal fun ConnectionRequestsBanner(
    count: Int,
    firstName: String,
    avatarUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val colors = MaterialTheme.colorScheme
    val clickLabel = stringResource(Android254Strings.PeopleRequestsBannerAction)
    val body =
        if (count <= 1) {
            stringResource(Android254Strings.PeopleRequestsBannerOne, firstName)
        } else {
            pluralStringResource(Android254Strings.PeopleRequestsBannerOthers, count - 1, firstName, count - 1)
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.primaryContainer, Android254Theme.shapes.card)
                .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                .padding(spacing.cardPadding),
        horizontalArrangement = Arrangement.spacedBy(spacing.space16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(name = firstName, model = avatarUrl, size = AvatarSize.MD)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = pluralStringResource(Android254Strings.PeopleRequestsBannerTitle, count, count),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onPrimaryContainer,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimaryContainer,
            )
        }
        Icon(
            painter = painterResource(Android254Icons.ChevronRight),
            contentDescription = null,
            modifier = Modifier.size(Android254Theme.sizes.iconMd),
            tint = colors.onPrimaryContainer,
        )
    }
}

private class ConnectionRequestsBannerPreviewProvider : PreviewParameterProvider<RequestsBannerModel> {
    override val values =
        sequenceOf(
            RequestsBannerModel(count = 1, firstName = "Brian", avatarUrl = null),
            RequestsBannerModel(count = 2, firstName = "Brian", avatarUrl = null),
        )
}

@Android254ComponentPreviews
@Composable
private fun ConnectionRequestsBannerPreview(
    @PreviewParameter(ConnectionRequestsBannerPreviewProvider::class) banner: RequestsBannerModel,
) {
    ComponentPreviewWrapper {
        ConnectionRequestsBanner(
            count = banner.count,
            firstName = banner.firstName,
            avatarUrl = banner.avatarUrl,
            onClick = {},
        )
    }
}
