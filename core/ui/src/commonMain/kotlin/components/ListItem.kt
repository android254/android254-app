package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import ke.kotlinke.android254.core.ui.theme.Android254Spacing
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * The number of text lines in a ListItem: the headline, plus the overline and the supporting text when they're set.
 * Two lines is a headline with supporting text, and three adds the overline above it.
 */
internal fun listItemLineCount(
    hasOverline: Boolean,
    hasSupporting: Boolean,
): Int =
    1 + (
        if (hasOverline) {
            1
        } else {
            0
        }
    ) + (
        if (hasSupporting) {
            1
        } else {
            0
        }
    )

/** The minimum height of a ListItem with [lineCount] lines: 56dp for one, 72dp for two and 88dp for three. */
internal fun listItemMinHeight(lineCount: Int): Dp =
    when {
        lineCount <= 1 -> Android254Sizes.listItemOneLine
        lineCount == 2 -> Android254Sizes.listItemTwoLines
        else -> Android254Sizes.listItemThreeLines
    }

/** The vertical padding of a ListItem: 8dp for one line and 12dp for two or three, as in Figma. */
internal fun listItemVerticalPadding(lineCount: Int): Dp =
    if (lineCount <= 1) {
        Android254Spacing.space8
    } else {
        Android254Spacing.space12
    }

/** Leading and trailing content centre on a one or two line ListItem, and sit on the top line of a three line one. */
internal fun listItemAlignment(lineCount: Int): Alignment.Vertical =
    if (lineCount >= 3) {
        Alignment.Top
    } else {
        Alignment.CenterVertically
    }

/**
 * The 40dp leading tile for a ListItem: an [icon] at 20dp on a [containerColor] tile with 12dp corners, as in Figma.
 * It's decorative, so the row's headline is the only label.
 */
@Composable
fun ListItemIcon(
    icon: DrawableResource,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Box(
        modifier
            .size(Android254Sizes.iconContainer)
            .clip(MaterialTheme.shapes.medium)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(Android254Sizes.iconMd),
            tint = contentColor,
        )
    }
}

/** The Switch state a [ListItemBase] row toggles: the current value, and the callback for a new one. */
internal data class ListItemToggle(
    val checked: Boolean,
    val onCheckedChange: (Boolean) -> Unit,
    val enabled: Boolean = true,
)

internal data class ListItemSelection(
    val selected: Boolean,
    val onSelect: () -> Unit,
)

/**
 * The shared row behind [ListItem] and SettingsRow. It takes the headline's [headlineStyle] and [headlineColor],
 * and a [toggle] that makes the whole row a Switch. When [mergeRow] is true (the default), the row is one TalkBack
 * node, and [trailing] is folded into it. Pass `false` when [trailing] holds its own button, so that the button
 * stays a separate node. The headline and supporting text still read as one item.
 */
@Composable
internal fun ListItemBase(
    headline: String,
    headlineStyle: TextStyle,
    headlineColor: Color,
    modifier: Modifier = Modifier,
    overline: String? = null,
    supporting: String? = null,
    status: (@Composable () -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    toggle: ListItemToggle? = null,
    mergeRow: Boolean = true,
    overlineColor: Color? = null,
    supportingStyle: TextStyle? = null,
    selection: ListItemSelection? = null,
) {
    val spacing = Android254Theme.spacing
    val colorScheme = MaterialTheme.colorScheme
    val lineCount = listItemLineCount(hasOverline = overline != null, hasSupporting = supporting != null)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val interactive = onClick != null || toggle != null || selection != null
    val overlay = colorScheme.onSurface.copy(alpha = Android254StateLayer.PRESSED_OPACITY)
    val interaction =
        when {
            selection != null -> {
                Modifier.selectable(
                    selected = selection.selected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.RadioButton,
                    onClick = selection.onSelect,
                )
            }

            toggle != null -> {
                Modifier.toggleable(
                    value = toggle.checked,
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = toggle.enabled,
                    role = Role.Switch,
                    onValueChange = toggle.onCheckedChange,
                )
            }

            onClick != null -> {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
            }

            else -> {
                Modifier
            }
        }

    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = maxOf(Android254Sizes.touchMin, listItemMinHeight(lineCount)))
            .then(
                if (mergeRow) {
                    Modifier.semantics(mergeDescendants = true) {}
                } else {
                    Modifier
                },
            ).stateLayer(overlay, active = interactive && pressed)
            .focusRing(interactive && focused, RectangleShape)
            .then(interaction)
            .padding(horizontal = spacing.screenMargin, vertical = listItemVerticalPadding(lineCount)),
        horizontalArrangement = Arrangement.spacedBy(spacing.space16),
        verticalAlignment = listItemAlignment(lineCount),
    ) {
        leading?.invoke()
        Column(
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(spacing.space2),
        ) {
            if (overline != null) {
                Text(
                    text = overline,
                    style = Android254Theme.monoTypography.overline,
                    color = overlineColor ?: colorScheme.primary,
                )
            }
            status?.invoke()
            Text(
                text = headline,
                style = headlineStyle,
                color = headlineColor,
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = supportingStyle ?: MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

/**
 * A row in a list: an optional overline, an optional [status] above the headline, a headline and supporting text,
 * with optional [leading] and [trailing] slots. Use [ListItemIcon] or an `Avatar` for [leading], a `StatusBadge` for
 * [status], and a meta label or chevron for [trailing].
 *
 * The row is at least 56dp, 72dp or 88dp tall for one, two or three text lines, and never shorter than the 48dp
 * touch target. When [onClick] is set, the whole row is one button, with a pressed state and the shared focus ring.
 * [trailing] is for display content, so interactive rows should use SettingsRow.
 */
@Composable
fun ListItem(
    headline: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    supporting: String? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    status: (@Composable () -> Unit)? = null,
) {
    ListItemBase(
        headline = headline,
        headlineStyle = MaterialTheme.typography.titleSmall,
        headlineColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
        overline = overline,
        supporting = supporting,
        status = status,
        leading = leading,
        trailing = trailing,
        onClick = onClick,
    )
}

@Composable
fun RadioListItem(
    headline: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    ListItemBase(
        headline = headline,
        headlineStyle = MaterialTheme.typography.bodyLarge,
        headlineColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
        supporting = supporting,
        leading = { RadioControl(selected = selected) },
        selection = ListItemSelection(selected = selected, onSelect = onClick),
    )
}

@Android254ComponentPreviews
@Composable
private fun RadioListItemPreview() {
    ComponentPreviewWrapper {
        Column {
            RadioListItem(
                headline = "Nairobi",
                supporting = "1,240 members · Next meetup Sat 24 Jan",
                selected = true,
                onClick = {},
            )
            RadioListItem(
                headline = "Mombasa",
                supporting = "310 members · Next meetup TBC",
                selected = false,
                onClick = {},
            )
        }
    }
}

/** One ListItem sample for previews: its line count, a leading avatar or icon, and a trailing meta or chevron. */
data class ListItemSample(
    val lineCount: Int,
    val leadingAvatar: Boolean,
    val trailing: ListItemPreviewTrailing,
)

/** The trailing content in a ListItem preview: a meta label such as "4h", or a chevron. */
enum class ListItemPreviewTrailing { Meta, Chevron }

class ListItemPreviewProvider : PreviewParameterProvider<ListItemSample> {
    override val values: Sequence<ListItemSample> =
        sequence {
            for (lineCount in 1..3) {
                for (leadingAvatar in listOf(false, true)) {
                    for (trailing in ListItemPreviewTrailing.entries) {
                        yield(ListItemSample(lineCount, leadingAvatar, trailing))
                    }
                }
            }
        }
}

@Android254ComponentPreviews
@Composable
private fun ListItemPreview(
    @PreviewParameter(ListItemPreviewProvider::class) sample: ListItemSample,
) {
    ComponentPreviewWrapper {
        ListItem(
            headline = "Kotlin meetup",
            overline =
                if (sample.lineCount >= 3) {
                    "NEXT UP"
                } else {
                    null
                },
            supporting =
                if (sample.lineCount >= 2) {
                    "Nairobi · 18:30"
                } else {
                    null
                },
            leading = {
                if (sample.leadingAvatar) {
                    Avatar(name = "Zawadi Ochieng")
                } else {
                    ListItemIcon(icon = Android254Icons.Event)
                }
            },
            trailing = {
                when (sample.trailing) {
                    ListItemPreviewTrailing.Meta -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "4h",
                                style = Android254Theme.monoTypography.meta,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Icon(
                                painter = painterResource(Android254Icons.ChevronRight),
                                contentDescription = null,
                                modifier = Modifier.size(Android254Sizes.iconLg),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    ListItemPreviewTrailing.Chevron -> {
                        Icon(
                            painter = painterResource(Android254Icons.ChevronRight),
                            contentDescription = null,
                            modifier = Modifier.size(Android254Sizes.iconLg),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            onClick = {},
        )
    }
}
