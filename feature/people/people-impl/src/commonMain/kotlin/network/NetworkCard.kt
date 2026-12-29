package ke.kotlinke.android254.feature.people.impl.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The "Your network" card: the counts, the first connections' avatars and a Show map / Hide map toggle that expands
 * [map] below. Expanding animates on the spatial and effects springs, and snaps under reduce motion.
 */
@Composable
internal fun NetworkCard(
    connectionCount: Int,
    sharedTopicCount: Int,
    avatars: List<String?>,
    map: NetworkMapModel,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val motion = Android254Theme.motion
    Android254Card(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Android254Strings.PeopleNetworkTitle),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = networkSummary(connectionCount, sharedTopicCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MapToggle(expanded = expanded, onToggle = onToggle)
        }
        if (!expanded) {
            AvatarOverlap(avatars, Modifier.padding(top = spacing.space8))
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(motion.spatial<IntSize>()) + fadeIn(motion.effects()),
            exit = shrinkVertically(motion.spatial<IntSize>()) + fadeOut(motion.effects()),
        ) {
            NetworkMap(map, Modifier.padding(top = spacing.space8))
        }
        Button(
            text = stringResource(Android254Strings.PeopleNetworkSeeAll),
            onClick = onSeeAll,
            style = ButtonStyle.Tonal,
            modifier = Modifier.fillMaxWidth().padding(top = spacing.space12),
        )
    }
}

@Composable
private fun networkSummary(
    connections: Int,
    topics: Int,
): String {
    val connectionsText =
        if (connections == 1) {
            stringResource(Android254Strings.PeopleNetworkConnectionsOne)
        } else {
            stringResource(Android254Strings.PeopleNetworkConnectionsMany, connections)
        }
    val topicsText =
        if (topics == 1) {
            stringResource(Android254Strings.PeopleNetworkTopicsOne)
        } else {
            stringResource(Android254Strings.PeopleNetworkTopicsMany, topics)
        }
    return stringResource(Android254Strings.PeopleNetworkSummary, connectionsText, topicsText)
}

@Composable
private fun MapToggle(
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val stateRes =
        if (expanded) {
            Android254Strings.PeopleNetworkStateExpanded
        } else {
            Android254Strings.PeopleNetworkStateCollapsed
        }
    val labelRes =
        if (expanded) {
            Android254Strings.PeopleNetworkHideMap
        } else {
            Android254Strings.PeopleNetworkShowMap
        }
    val iconRes =
        if (expanded) {
            Android254Icons.ExpandLess
        } else {
            Android254Icons.ExpandMore
        }
    val state = stringResource(stateRes)
    Row(
        modifier =
            Modifier
                .heightIn(min = Android254Theme.sizes.touchMin)
                .clickable(onClick = onToggle)
                .semantics {
                    role = Role.Button
                    stateDescription = state
                },
        horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun AvatarOverlap(
    avatars: List<String?>,
    modifier: Modifier = Modifier,
) {
    val sizes = Android254Theme.sizes
    Row(
        modifier.clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(-sizes.avatarStackOverlap),
    ) {
        avatars.take(AVATAR_LIMIT).forEach { url ->
            Avatar(
                name = "",
                size = AvatarSize.SM,
                model = url,
                modifier = Modifier.border(sizes.avatarStackBorder, MaterialTheme.colorScheme.surface, CircleShape),
            )
        }
    }
}

private const val AVATAR_LIMIT = 6

/** The card for a new member: an [InlineNote] with the hub icon's tone and the "map starts here" copy. */
@Composable
internal fun NetworkNewMemberNote(modifier: Modifier = Modifier) {
    InlineNote(
        text = stringResource(Android254Strings.PeopleNetworkNewBody),
        title = stringResource(Android254Strings.PeopleNetworkNewTitle),
        modifier = modifier.fillMaxWidth(),
        icon = Android254Icons.Hub,
    )
}

@Android254ComponentPreviews
@Composable
private fun NetworkCardCollapsedPreview() {
    ComponentPreviewWrapper {
        NetworkCard(6, 18, List(6) { null }, previewMap(6, emptyList()), expanded = false, onToggle = {}, onSeeAll = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun NetworkCardExpandedPreview() {
    ComponentPreviewWrapper {
        NetworkCard(6, 18, List(6) { null }, previewMap(6, listOf(0 to 5, 2 to 5)), expanded = true, onToggle = {}, onSeeAll = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun NetworkCardManyPreview() {
    ComponentPreviewWrapper {
        NetworkCard(12, 40, List(6) { null }, previewMap(8, listOf(0 to 3, 1 to 6)), expanded = true, onToggle = {}, onSeeAll = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun NetworkNewMemberPreview() {
    ComponentPreviewWrapper { NetworkNewMemberNote() }
}
