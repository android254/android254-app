package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

/**
 * The top app bar for a screen that isn't a tab: an optional back arrow and the screen's title (Figma: TopAppBar,
 * 112:690). It sits on the surface colour, 64dp tall, and grows if the title wraps at large font sizes.
 *
 * The back arrow is an [IconButton] with the "Back" description, and it shows only when [onBack] is set. Without it, a
 * 48dp gap keeps the title in the same place as on a screen with a back arrow. The title is a heading for TalkBack.
 */
@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = sizes.topBarHeight)
            .padding(horizontal = spacing.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
    ) {
        if (onBack != null) {
            IconButton(
                icon = Android254Icons.ArrowBack,
                contentDescription = stringResource(Android254Strings.TopBarBack),
                onClick = onBack,
            )
        } else {
            Spacer(Modifier.size(sizes.touchMin))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier =
                Modifier
                    .weight(1f)
                    .semantics { heading() },
        )
    }
}

/** One TopBar sample for previews: the title and whether the back arrow shows. */
data class TopBarSample(
    val title: String,
    val showBack: Boolean,
)

class TopBarPreviewProvider : PreviewParameterProvider<TopBarSample> {
    override val values: Sequence<TopBarSample> =
        sequenceOf(
            TopBarSample(title = "Submit a talk", showBack = true),
            TopBarSample(title = "Submit a talk", showBack = false),
            TopBarSample(
                title = "Submit a talk with a much longer title that wraps when the font is large",
                showBack = true,
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun TopBarPreview(
    @PreviewParameter(TopBarPreviewProvider::class) sample: TopBarSample,
) {
    ComponentPreviewWrapper {
        TopBar(
            title = sample.title,
            onBack =
                if (sample.showBack) {
                    ({})
                } else {
                    null
                },
        )
    }
}
