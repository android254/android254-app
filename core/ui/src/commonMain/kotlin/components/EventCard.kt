package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.painterResource

/** The avatars to draw for a stack, and how many more people are going beyond them. */
data class AvatarStack(
    val shown: List<String>,
    val overflow: Int,
)

/**
 * Splits [names] into the first [max] avatars to draw and the number left over for a "+N going" label. A negative
 * [max] shows none. Pure, so it's unit-tested in `EventCardTest`.
 */
fun avatarStack(
    names: List<String>,
    max: Int = 3,
): AvatarStack {
    val limit = max.coerceAtLeast(0)
    return AvatarStack(shown = names.take(limit), overflow = (names.size - limit).coerceAtLeast(0))
}

/**
 * The Featured event card for a hero slot on Home: a brand accent strip along the top, an overline, the title, the
 * venue line, an optional [rsvpBadge], the attendee stack with a "+N going" count, the session count and a full-width
 * primary [actionLabel] button, which is left out when [actionLabel] is null.
 *
 * [attendees] are the names of people whose avatars show, at most three. [extraAttendees] counts the people going who
 * have no avatar here, and they add to the "+N going" label along with any names past the first three.
 *
 * The information above the button is one merged TalkBack node with the button role, and [onClick] runs when it's
 * tapped. The button is a separate node, so TalkBack can reach it on its own. The avatars are decorative: the
 * "+N going" label carries the meaning.
 */
@Composable
fun EventCardFeatured(
    overline: String,
    title: String,
    venueLine: String,
    modifier: Modifier = Modifier,
    rsvpBadge: (@Composable () -> Unit)? = null,
    attendees: List<String> = emptyList(),
    extraAttendees: Int = 0,
    sessionsLabel: String? = null,
    actionLabel: String?,
    onAction: () -> Unit,
    onClick: () -> Unit,
) {
    val spacing = Android254Theme.spacing
    val shapes = Android254Theme.shapes
    val colorScheme = MaterialTheme.colorScheme
    val mono = Android254Theme.monoTypography
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val overlay = colorScheme.onSurface.copy(alpha = Android254StateLayer.PRESSED_OPACITY)
    val stack = avatarStack(attendees)
    val goingMore = stack.overflow + extraAttendees

    Box(modifier.fillMaxWidth()) {
        Android254Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .stateLayer(overlay, active = pressed, shapes.tile)
                    .focusRing(focused, shapes.tile)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    ),
                verticalArrangement = Arrangement.spacedBy(spacing.space16),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    Text(
                        text = overline,
                        style = mono.overline,
                        color = colorScheme.primary,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colorScheme.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.space4)) {
                        Icon(
                            painter = painterResource(Android254Icons.LocationOn),
                            contentDescription = null,
                            modifier = Modifier.size(Android254Sizes.iconSm),
                            tint = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = venueLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
                rsvpBadge?.invoke()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    if (stack.shown.isNotEmpty()) {
                        AttendeeAvatars(stack.shown)
                    }
                    if (goingMore > 0) {
                        Text(
                            text = "+$goingMore going",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier =
                                Modifier.padding(
                                    start =
                                        if (stack.shown.isEmpty()) {
                                            0.dp
                                        } else {
                                            spacing.space8
                                        },
                                ),
                        )
                    }
                    Text(
                        text = sessionsLabel.orEmpty(),
                        style = mono.meta,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (actionLabel != null) {
                Button(
                    text = actionLabel,
                    onClick = onAction,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = spacing.space16),
                )
            }
        }
        Box(Modifier.matchParentSize().clip(shapes.card)) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(BrandAccentHeight)
                    .background(Android254Theme.brand.kotlinGradient),
            )
        }
    }
}

/** The brand accent strip's height on a Featured EventCard (Figma: EventCard / BrandAccent, 4dp). */
private val BrandAccentHeight = 4.dp

/**
 * The stack of up to three avatars. Each one is cleared from the semantics tree, because the names are only
 * decoration, and the "+N going" label next to the stack carries the meaning.
 */
@Composable
private fun AttendeeAvatars(names: List<String>) {
    val ringColor = Android254Theme.extendedColors.surfaceCard
    Row(horizontalArrangement = Arrangement.spacedBy(-Android254Theme.sizes.avatarStackOverlap)) {
        names.forEach { name ->
            Box(Modifier.size(Android254Sizes.avatarSm).clearAndSetSemantics {}) {
                Avatar(name = name, size = AvatarSize.SM)
                Box(
                    Modifier
                        .matchParentSize()
                        .border(Android254Theme.sizes.avatarStackBorder, ringColor, CircleShape),
                )
            }
        }
    }
}

/**
 * The compact event row for an Events list: a date block, the title, a meta line with the venue and time, an optional
 * [spotsBadge], and a chevron. The whole row is one button, with the pressed state and the shared focus ring.
 */
@Composable
fun EventCardCompact(
    month: String,
    day: String,
    title: String,
    metaLine: String,
    modifier: Modifier = Modifier,
    rsvpBadge: (@Composable () -> Unit)? = null,
    spotsBadge: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val spacing = Android254Theme.spacing
    val colorScheme = MaterialTheme.colorScheme
    Android254Card(modifier.fillMaxWidth(), onClick = onClick, elevated = false) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space16),
        ) {
            DateBlock(month = month, day = day)
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.space4),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.space4)) {
                    Icon(
                        painter = painterResource(Android254Icons.LocationOn),
                        contentDescription = null,
                        modifier = Modifier.size(Android254Sizes.iconSm),
                        tint = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                spotsBadge?.invoke()
                rsvpBadge?.invoke()
            }
            Icon(
                painter = painterResource(Android254Icons.ChevronRight),
                contentDescription = null,
                modifier = Modifier.size(Android254Sizes.iconLg),
                tint = colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The month and day block at the start of a Compact EventCard (Figma: DateBlock, a 12dp radius on primaryContainer). */
@Composable
private fun DateBlock(
    month: String,
    day: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .sizeIn(
                minWidth = Android254Theme.sizes.eventDateBlockWidth,
                minHeight = Android254Theme.sizes.eventDateBlockHeight,
            ).clip(MaterialTheme.shapes.medium)
            .background(colorScheme.primaryContainer)
            .padding(Android254Theme.spacing.space4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = month,
            style = Android254Theme.monoTypography.overline,
            color = colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
        )
        Text(
            text = day,
            style = MaterialTheme.typography.headlineSmall,
            color = colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
        )
    }
}

/** One Featured sample: with or without the RSVP badge. */
data class EventCardFeaturedSample(
    val rsvped: Boolean,
)

class EventCardFeaturedPreviewProvider : PreviewParameterProvider<EventCardFeaturedSample> {
    override val values: Sequence<EventCardFeaturedSample> =
        sequenceOf(
            EventCardFeaturedSample(rsvped = true),
            EventCardFeaturedSample(rsvped = false),
        )
}

@Android254ComponentPreviews
@Composable
private fun EventCardFeaturedPreview(
    @PreviewParameter(EventCardFeaturedPreviewProvider::class) sample: EventCardFeaturedSample,
) {
    ComponentPreviewWrapper {
        EventCardFeatured(
            overline = "UPCOMING MEETUP · JAN 24, 2027",
            title = "January Android254 & Kotlin Meetup",
            venueLine = "iHub Nairobi, Senteu Plaza · 09:30 AM EAT",
            rsvpBadge =
                if (sample.rsvped) {
                    ({ StatusBadge(label = "You're RSVP'd", tone = StatusBadgeTone.Success, showIcon = true) })
                } else {
                    null
                },
            attendees = listOf("Amani Kimani", "Faith Jeptoo", "Mwangi Waweru"),
            extraAttendees = 42,
            sessionsLabel = "4 SESSIONS",
            actionLabel = "View event & sessions",
            onAction = {},
            onClick = {},
        )
    }
}

/** One Compact sample: with or without the spots badge. */
data class EventCardCompactSample(
    val showSpots: Boolean,
)

class EventCardCompactPreviewProvider : PreviewParameterProvider<EventCardCompactSample> {
    override val values: Sequence<EventCardCompactSample> =
        sequenceOf(
            EventCardCompactSample(showSpots = true),
            EventCardCompactSample(showSpots = false),
        )
}

@Android254ComponentPreviews
@Composable
private fun EventCardCompactPreview(
    @PreviewParameter(EventCardCompactPreviewProvider::class) sample: EventCardCompactSample,
) {
    ComponentPreviewWrapper {
        EventCardCompact(
            month = "JAN",
            day = "24",
            title = "January Android254 & Kotlin Meetup",
            metaLine = "iHub Nairobi · 09:30 AM",
            spotsBadge =
                if (sample.showSpots) {
                    ({ StatusBadge(label = "120 spots left", tone = StatusBadgeTone.Primary, showIcon = true) })
                } else {
                    null
                },
            onClick = {},
        )
    }
}
