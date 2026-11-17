package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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

/**
 * The action bar at the foot of a multi-step flow: an outlined [secondaryLabel] button and a filled [primaryLabel]
 * button with a trailing arrow (Figma: BottomActionBar, 112:706). The primary takes the rest of the width.
 *
 * The bar sits on surfaceContainer with a 1dp outlineVariant rule along its top edge. The navigation bar inset is
 * padded below the buttons, and the background covers it. Pass [primaryEnabled] as `false` to disable the primary
 * action; the secondary is always enabled.
 */
@Composable
fun BottomActionBar(
    secondaryLabel: String,
    onSecondary: () -> Unit,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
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
        ) {
            Button(
                text = secondaryLabel,
                onClick = onSecondary,
                style = ButtonStyle.Outlined,
            )
            Button(
                text = primaryLabel,
                onClick = onPrimary,
                style = ButtonStyle.Filled,
                enabled = primaryEnabled,
                trailingIcon = Android254Icons.ArrowForward,
                modifier = Modifier.weight(1f),
            )
        }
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
            BottomActionBarSample(secondaryLabel = "Save draft", primaryLabel = "Continue", primaryEnabled = true),
            BottomActionBarSample(secondaryLabel = "Save draft", primaryLabel = "Continue", primaryEnabled = false),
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
