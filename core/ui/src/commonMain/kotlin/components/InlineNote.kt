package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.ExtendedColors
import org.jetbrains.compose.resources.DrawableResource

/**
 * The tones of an InlineNote. Neutral is Figma's design (node 117:615). The other four reuse the same layout
 * with their container colour roles. Figma doesn't design the tones yet.
 */
enum class InlineNoteTone { Neutral, Info, Success, Warning, Error }

/** The panel colour, the icon tint, and the title and body text colours. */
@Immutable
data class InlineNoteColors(
    val container: Color,
    val icon: Color,
    val title: Color,
    val body: Color,
)

/**
 * Colours from theme colour roles. Neutral is Figma's surfaceContainer panel with a primary icon, an onSurface title
 * and an onSurfaceVariant body. Info uses secondaryContainer, Success and Warning use the extended container roles,
 * and Error uses errorContainer. A tone draws its icon, title and body in its onContainer colour.
 */
fun InlineNoteTone.colors(
    colorScheme: ColorScheme,
    extendedColors: ExtendedColors,
): InlineNoteColors =
    when (this) {
        InlineNoteTone.Neutral -> {
            InlineNoteColors(
                container = colorScheme.surfaceContainer,
                icon = colorScheme.primary,
                title = colorScheme.onSurface,
                body = colorScheme.onSurfaceVariant,
            )
        }

        InlineNoteTone.Info -> {
            toneColors(colorScheme.secondaryContainer, colorScheme.onSecondaryContainer)
        }

        InlineNoteTone.Success -> {
            toneColors(extendedColors.successContainer, extendedColors.onSuccessContainer)
        }

        InlineNoteTone.Warning -> {
            toneColors(extendedColors.warningContainer, extendedColors.onWarningContainer)
        }

        InlineNoteTone.Error -> {
            toneColors(colorScheme.errorContainer, colorScheme.onErrorContainer)
        }
    }

private fun toneColors(
    container: Color,
    onContainer: Color,
) = InlineNoteColors(container = container, icon = onContainer, title = onContainer, body = onContainer)

/**
 * The tone's icon from [Android254Icons]. Neutral and Info both use Info.
 */
fun InlineNoteTone.icon(): DrawableResource =
    when (this) {
        InlineNoteTone.Neutral -> Android254Icons.Info
        InlineNoteTone.Info -> Android254Icons.Info
        InlineNoteTone.Success -> Android254Icons.CheckCircle
        InlineNoteTone.Warning -> Android254Icons.Warning
        InlineNoteTone.Error -> Android254Icons.Error
    }

/**
 * A compact, non-interactive note with a tone icon, an optional [title] and body [text]. Use sparingly, one per screen.
 * The icon centres on the first line of text (the title, or the body when there is no title) and scales with the
 * system font size. The optional action shows only when both [actionLabel] and [onAction] are set, with a 48dp touch
 * target, and its label starts in line with the text. The icon is decorative, so TalkBack reads the title, the text
 * and then the action.
 */
@Composable
fun InlineNote(
    text: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    tone: InlineNoteTone = InlineNoteTone.Neutral,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: DrawableResource? = null,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    val colors = tone.colors(MaterialTheme.colorScheme, Android254Theme.extendedColors)
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.container, MaterialTheme.shapes.medium)
            .padding(spacing.space12),
        horizontalArrangement = Arrangement.spacedBy(spacing.space12),
        verticalAlignment = Alignment.Top,
    ) {
        TextLineIcon(
            icon = icon ?: tone.icon(),
            tint = colors.icon,
            lineStyle =
                if (title != null) {
                    MaterialTheme.typography.labelLarge
                } else {
                    MaterialTheme.typography.bodySmall
                },
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.title,
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = colors.body,
            )
            if (actionLabel != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.defaultMinSize(minWidth = sizes.touchMin, minHeight = sizes.touchMin),
                    contentPadding = PaddingValues(),
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = colors.title)
                }
            }
        }
    }
}

/** One InlineNote sample for previews. */
data class InlineNoteSample(
    val tone: InlineNoteTone,
    val title: String?,
    val text: String,
    val actionLabel: String?,
)

class InlineNotePreviewProvider : PreviewParameterProvider<InlineNoteSample> {
    private val shortText = "Community leads review talks anonymously."
    private val longText =
        "Community leads review talks anonymously, so every speaker gets a fair shot. " +
            "Your name and photo stay hidden until the review closes, and you can see the decision on the event page."

    override val values: Sequence<InlineNoteSample> =
        sequenceOf(
            InlineNoteSample(
                tone = InlineNoteTone.Neutral,
                title = "Blind review",
                text = "Community leads review talks anonymously, so every speaker gets a fair shot.",
                actionLabel = null,
            ),
            InlineNoteSample(InlineNoteTone.Neutral, title = null, text = shortText, actionLabel = null),
            InlineNoteSample(InlineNoteTone.Info, title = null, text = shortText, actionLabel = null),
            InlineNoteSample(InlineNoteTone.Success, title = null, text = "Your talk proposal was saved.", actionLabel = null),
            InlineNoteSample(InlineNoteTone.Warning, title = null, text = "This booth code has expired.", actionLabel = null),
            InlineNoteSample(InlineNoteTone.Error, title = null, text = "Couldn’t connect to GitHub.", actionLabel = null),
            InlineNoteSample(InlineNoteTone.Warning, title = null, text = "This booth code has expired.", actionLabel = "Refresh"),
            InlineNoteSample(InlineNoteTone.Neutral, title = "Blind review", text = longText, actionLabel = "Learn more"),
        )
}

@Android254ComponentPreviews
@Composable
private fun InlineNotePreview(
    @PreviewParameter(InlineNotePreviewProvider::class) sample: InlineNoteSample,
) {
    ComponentPreviewWrapper {
        InlineNote(
            text = sample.text,
            title = sample.title,
            tone = sample.tone,
            actionLabel = sample.actionLabel,
            onAction =
                if (sample.actionLabel != null) {
                    ({})
                } else {
                    null
                },
        )
    }
}
