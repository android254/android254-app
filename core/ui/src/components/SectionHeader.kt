package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme

/**
 * A heading for a group of content on a screen: an optional mono overline above a title, with an optional
 * text action at the end of the title row.
 *
 * The action shows only when both [actionLabel] and [onAction] are set. The title is a heading for TalkBack.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val spacing = Android254Theme.spacing
    Column(modifier.fillMaxWidth()) {
        if (overline != null) {
            Text(
                text = overline,
                style = Android254Theme.monoTypography.overline,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .weight(1f)
                        .semantics { heading() },
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    text = actionLabel,
                    onClick = onAction,
                    style = ButtonStyle.Text,
                )
            }
        }
    }
}

/** One SectionHeader sample for previews: whether it has an overline and an action. */
data class SectionHeaderSample(
    val overline: Boolean,
    val action: Boolean,
)

class SectionHeaderPreviewProvider : PreviewParameterProvider<SectionHeaderSample> {
    override val values: Sequence<SectionHeaderSample> =
        sequenceOf(
            SectionHeaderSample(overline = false, action = false),
            SectionHeaderSample(overline = true, action = false),
            SectionHeaderSample(overline = false, action = true),
            SectionHeaderSample(overline = true, action = true),
        )
}

@Android254ComponentPreviews
@Composable
private fun SectionHeaderPreview(
    @PreviewParameter(SectionHeaderPreviewProvider::class) sample: SectionHeaderSample,
) {
    ComponentPreviewWrapper {
        SectionHeader(
            title = "Upcoming events",
            overline =
                if (sample.overline) {
                    "THIS WEEK"
                } else {
                    null
                },
            actionLabel =
                if (sample.action) {
                    "See all"
                } else {
                    null
                },
            onAction =
                if (sample.action) {
                    ({})
                } else {
                    null
                },
        )
    }
}
