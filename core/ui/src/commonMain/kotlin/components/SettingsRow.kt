package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * The trailing content of a [SettingsRow], as in Figma's SettingsRow.
 *
 * - [Switch]: a switch that turns a setting on or off. The whole row toggles, so the switch is display-only. With `enabled`
 *   false the whole row fades and can't be toggled.
 * - [None]: nothing, for a row that only shows information.
 * - [Chevron]: the row opens a sub-screen or sheet.
 * - [Value]: the current choice in primary, with a chevron, such as "Theme: System".
 * - [External]: the row opens a browser.
 * - [Destructive]: the title is `error` and the row opens a confirmation dialog.
 * - [Action]: its own button, such as "Revoke", in the Text style unless it sets another. It's announced separately
 *   from the row.
 */
sealed interface SettingsRowTrailing {
    data class Switch(
        val checked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
        val enabled: Boolean = true,
    ) : SettingsRowTrailing

    data object None : SettingsRowTrailing

    data object Chevron : SettingsRowTrailing

    data class Value(
        val text: String,
    ) : SettingsRowTrailing

    data object External : SettingsRowTrailing

    data object Destructive : SettingsRowTrailing

    data class Action(
        val label: String,
        val onClick: () -> Unit,
        val style: ButtonStyle = ButtonStyle.Text,
        val leadingIcon: DrawableResource? = null,
        val contentDescription: String? = null,
    ) : SettingsRowTrailing
}

/** The title colour of a SettingsRow: `error` for [SettingsRowTrailing.Destructive], and `onSurface` for the rest. */
fun SettingsRowTrailing.titleColor(colorScheme: ColorScheme): Color =
    if (this is SettingsRowTrailing.Destructive) {
        colorScheme.error
    } else {
        colorScheme.onSurface
    }

/**
 * A settings row: a [title] with an optional [subtitle], an optional leading [icon] (a bare 24dp glyph), and a
 * [trailing] control. It's at least 56dp tall, and the whole row is the touch target.
 *
 * With [SettingsRowTrailing.Switch], the whole row toggles and the switch is only shown, so TalkBack reads one
 * switch with its checked state. [onClick] is ignored then. With [SettingsRowTrailing.Action], the button is its own
 * node, and [onClick] is ignored, because the button is the row's only interactive element. In every other case,
 * [onClick] makes the whole row a button, and TalkBack reads the title and subtitle as one item.
 */
@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: DrawableResource? = null,
    trailing: SettingsRowTrailing = SettingsRowTrailing.Chevron,
    onClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val iconTint =
        if (trailing is SettingsRowTrailing.Destructive) {
            colorScheme.error
        } else {
            colorScheme.onSurfaceVariant
        }
    ListItemBase(
        headline = title,
        headlineStyle = MaterialTheme.typography.bodyLarge,
        headlineColor = trailing.titleColor(colorScheme),
        modifier = modifier.alpha(switchAlpha(enabled = (trailing as? SettingsRowTrailing.Switch)?.enabled ?: true)),
        supporting = subtitle,
        leading =
            if (icon != null) {
                { SettingsRowIcon(icon = icon, tint = iconTint) }
            } else {
                null
            },
        trailing =
            if (trailing is SettingsRowTrailing.None) {
                null
            } else {
                { SettingsRowTrailingContent(trailing) }
            },
        onClick =
            if (trailing is SettingsRowTrailing.Switch || trailing is SettingsRowTrailing.Action) {
                null
            } else {
                onClick
            },
        toggle =
            (trailing as? SettingsRowTrailing.Switch)?.let {
                ListItemToggle(checked = it.checked, onCheckedChange = it.onCheckedChange, enabled = it.enabled)
            },
        mergeRow = trailing !is SettingsRowTrailing.Action,
    )
}

/** The 24dp leading glyph of a SettingsRow. It's decorative, because the title carries the meaning. */
@Composable
private fun SettingsRowIcon(
    icon: DrawableResource,
    tint: Color,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(Android254Sizes.iconLg),
        tint = tint,
    )
}

/** The trailing content of a SettingsRow. The switch is display-only, because the row handles the toggle. */
@Composable
private fun SettingsRowTrailingContent(trailing: SettingsRowTrailing) {
    val colorScheme = MaterialTheme.colorScheme
    when (trailing) {
        SettingsRowTrailing.None -> {}

        is SettingsRowTrailing.Switch -> {
            Switch(checked = trailing.checked, onCheckedChange = null)
        }

        SettingsRowTrailing.Chevron, SettingsRowTrailing.Destructive -> {
            SettingsRowChevron(Android254Icons.ChevronRight)
        }

        SettingsRowTrailing.External -> {
            SettingsRowChevron(Android254Icons.OpenInNew)
        }

        is SettingsRowTrailing.Value -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = trailing.text,
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                SettingsRowChevron(Android254Icons.ChevronRight)
            }
        }

        is SettingsRowTrailing.Action -> {
            Button(
                text = trailing.label,
                onClick = trailing.onClick,
                style = trailing.style,
                leadingIcon = trailing.leadingIcon,
                modifier =
                    if (trailing.contentDescription != null) {
                        Modifier.clearAndSetSemantics {
                            contentDescription = trailing.contentDescription
                            role = Role.Button
                            onClick {
                                trailing.onClick()
                                true
                            }
                        }
                    } else {
                        Modifier
                    },
            )
        }
    }
}

@Composable
private fun SettingsRowChevron(icon: DrawableResource) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(Android254Sizes.iconLg),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Preview samples for each SettingsRow trailing. The Switch appears checked and unchecked. */
class SettingsRowTrailingPreviewProvider : PreviewParameterProvider<SettingsRowTrailing> {
    override val values: Sequence<SettingsRowTrailing> =
        sequenceOf(
            SettingsRowTrailing.Switch(checked = true, onCheckedChange = {}),
            SettingsRowTrailing.Switch(checked = false, onCheckedChange = {}),
            SettingsRowTrailing.Switch(checked = true, onCheckedChange = {}, enabled = false),
            SettingsRowTrailing.None,
            SettingsRowTrailing.Chevron,
            SettingsRowTrailing.Value(text = "System"),
            SettingsRowTrailing.External,
            SettingsRowTrailing.Destructive,
            SettingsRowTrailing.Action(label = "Revoke", onClick = {}),
            SettingsRowTrailing.Action(label = "Follow", onClick = {}, style = ButtonStyle.Outlined),
            SettingsRowTrailing.Action(
                label = "Following",
                onClick = {},
                style = ButtonStyle.Tonal,
                leadingIcon = Android254Icons.Check,
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun SettingsRowPreview(
    @PreviewParameter(SettingsRowTrailingPreviewProvider::class) trailing: SettingsRowTrailing,
) {
    ComponentPreviewWrapper {
        SettingsRow(
            title = "Headline",
            subtitle = "Supporting text",
            icon = Android254Icons.Tune,
            trailing = trailing,
        )
    }
}
