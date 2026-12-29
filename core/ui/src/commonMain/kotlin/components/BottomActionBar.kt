package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.DrawableResource

/**
 * The action bar at the foot of a multi-step flow: an outlined [secondaryLabel] button and a filled [primaryLabel]
 * button with a trailing arrow (Figma: BottomActionBar, 112:706). The primary takes the rest of the width.
 *
 * The bar sits on surfaceContainer with a 1dp outlineVariant rule along its top edge. The navigation bar inset is
 * padded below the buttons, and the background covers it. Pass [primaryEnabled] as `false` to disable the primary
 * action, and [secondaryEnabled] as `false` to disable the secondary. [secondaryStyle] replaces the outline, such as
 * Text for a quiet Skip. [secondaryIcon] adds a leading icon to the secondary, and [primaryTrailingIcon] replaces the
 * primary's trailing arrow (`null` for none).
 *
 * For a flow with one action, use the overload without a secondary action.
 */
@Composable
fun BottomActionBar(
    secondaryLabel: String,
    onSecondary: () -> Unit,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
    secondaryIcon: DrawableResource? = null,
    primaryTrailingIcon: DrawableResource? = Android254Icons.ArrowForward,
    secondaryStyle: ButtonStyle = ButtonStyle.Outlined,
    secondaryEnabled: Boolean = true,
) {
    ActionBarBand(modifier) {
        Button(
            text = secondaryLabel,
            onClick = onSecondary,
            style = secondaryStyle,
            enabled = secondaryEnabled,
            leadingIcon = secondaryIcon,
        )
        Button(
            text = primaryLabel,
            onClick = onPrimary,
            style = ButtonStyle.Filled,
            enabled = primaryEnabled,
            trailingIcon = primaryTrailingIcon,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * The single-action form of BottomActionBar: one [primaryLabel] button that fills the bar, on the same band and
 * navigation bar inset. It defaults to the filled primary with a trailing arrow. For a different treatment, such as
 * an outlined Leave button, pass [primaryStyle] and [trailingIcon] (`null` for none).
 */
@Composable
fun BottomActionBar(
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
    primaryStyle: ButtonStyle = ButtonStyle.Filled,
    trailingIcon: DrawableResource? = Android254Icons.ArrowForward,
) {
    ActionBarBand(modifier) {
        Button(
            text = primaryLabel,
            onClick = onPrimary,
            style = primaryStyle,
            enabled = primaryEnabled,
            trailingIcon = trailingIcon,
            modifier = Modifier.weight(1f),
        )
    }
}

/** The shared band: surfaceContainer, the top outline rule, the navigation bar inset and the button row. */
@Composable
private fun ActionBarBand(
    modifier: Modifier,
    buttons: @Composable RowScope.() -> Unit,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(sizes.outlineBorder)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenMargin, vertical = spacing.screenMargin),
            horizontalArrangement = Arrangement.spacedBy(spacing.stackGap),
            verticalAlignment = Alignment.CenterVertically,
            content = buttons,
        )
    }
}

/** One BottomActionBar sample for previews: the two labels and whether the primary is enabled. */
data class BottomActionBarSample(
    val secondaryLabel: String,
    val primaryLabel: String,
    val primaryEnabled: Boolean,
)

class BottomActionBarPreviewProvider : PreviewParameterProvider<BottomActionBarSample> {
    override val values: Sequence<BottomActionBarSample> =
        sequenceOf(
            BottomActionBarSample(secondaryLabel = "Save draft", primaryLabel = CONTINUE_LABEL, primaryEnabled = true),
            BottomActionBarSample(secondaryLabel = "Save draft", primaryLabel = CONTINUE_LABEL, primaryEnabled = false),
            BottomActionBarSample(
                secondaryLabel = "Save draft for later",
                primaryLabel = "Continue to the next step with a long label",
                primaryEnabled = true,
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun BottomActionBarPreview(
    @PreviewParameter(BottomActionBarPreviewProvider::class) sample: BottomActionBarSample,
) {
    ComponentPreviewWrapper {
        BottomActionBar(
            secondaryLabel = sample.secondaryLabel,
            onSecondary = {},
            primaryLabel = sample.primaryLabel,
            onPrimary = {},
            primaryEnabled = sample.primaryEnabled,
        )
    }
}

/** One single-action BottomActionBar sample for previews: the label, whether it is enabled, and its style. */
data class BottomActionBarSingleSample(
    val primaryLabel: String,
    val primaryEnabled: Boolean,
    val primaryStyle: ButtonStyle,
    val trailingIcon: DrawableResource?,
)

private const val CONTINUE_LABEL = "Continue"

class BottomActionBarSinglePreviewProvider : PreviewParameterProvider<BottomActionBarSingleSample> {
    override val values: Sequence<BottomActionBarSingleSample> =
        sequenceOf(
            BottomActionBarSingleSample(
                primaryLabel = CONTINUE_LABEL,
                primaryEnabled = true,
                primaryStyle = ButtonStyle.Filled,
                trailingIcon = Android254Icons.ArrowForward,
            ),
            BottomActionBarSingleSample(
                primaryLabel = CONTINUE_LABEL,
                primaryEnabled = false,
                primaryStyle = ButtonStyle.Filled,
                trailingIcon = Android254Icons.ArrowForward,
            ),
            BottomActionBarSingleSample(
                primaryLabel = "Leave panel",
                primaryEnabled = true,
                primaryStyle = ButtonStyle.Outlined,
                trailingIcon = null,
            ),
            BottomActionBarSingleSample(
                primaryLabel = "Continue to the next step with a long label",
                primaryEnabled = true,
                primaryStyle = ButtonStyle.Filled,
                trailingIcon = Android254Icons.ArrowForward,
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun BottomActionBarSinglePreview(
    @PreviewParameter(BottomActionBarSinglePreviewProvider::class) sample: BottomActionBarSingleSample,
) {
    ComponentPreviewWrapper {
        BottomActionBar(
            primaryLabel = sample.primaryLabel,
            onPrimary = {},
            primaryEnabled = sample.primaryEnabled,
            primaryStyle = sample.primaryStyle,
            trailingIcon = sample.trailingIcon,
        )
    }
}
