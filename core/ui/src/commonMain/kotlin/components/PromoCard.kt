package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * A tinted promo card for one call to action, such as a call for speakers. It sits on `primaryContainer` with the
 * card corners, and it has no border or shadow, as in Figma's PromoCard. It shows an icon tile, a mono [overline],
 * an optional [badge] on the right of the top row (such as a deadline StatusBadge), the [title] and [body], then one
 * filled [actionLabel] button.
 *
 * The card isn't a click target itself. The button is its own TalkBack node, and [onAction] runs when it's tapped.
 * [icon] is decorative: it's the campaign glyph when it's null, and the overline carries the meaning. Pass
 * `Modifier.fillMaxWidth()` for a full-width card.
 */
@Composable
fun PromoCard(
    overline: String,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null,
    badge: (@Composable () -> Unit)? = null,
) {
    val spacing = Android254Theme.spacing
    val shapes = Android254Theme.shapes
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier
            .widthIn(max = Android254Theme.sizes.cardMaxWidth)
            .background(colorScheme.primaryContainer, shapes.card)
            .padding(spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.stackGap),
        ) {
            Box(
                Modifier
                    .size(Android254Sizes.iconContainer)
                    .clip(MaterialTheme.shapes.medium)
                    .background(colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon ?: Android254Icons.Campaign),
                    contentDescription = null,
                    modifier = Modifier.size(Android254Sizes.iconMd),
                    tint = colorScheme.onPrimary,
                )
            }
            Text(
                text = overline,
                style = Android254Theme.monoTypography.overline,
                color = colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            badge?.invoke()
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colorScheme.onPrimaryContainer,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onPrimaryContainer,
        )
        Button(text = actionLabel, onClick = onAction)
    }
}

/** One PromoCard sample: with or without the deadline badge. */
data class PromoCardSample(
    val withBadge: Boolean,
)

class PromoCardPreviewProvider : PreviewParameterProvider<PromoCardSample> {
    override val values: Sequence<PromoCardSample> =
        sequenceOf(
            PromoCardSample(withBadge = true),
            PromoCardSample(withBadge = false),
        )
}

@Android254ComponentPreviews
@Composable
private fun PromoCardPreview(
    @PreviewParameter(PromoCardPreviewProvider::class) sample: PromoCardSample,
) {
    ComponentPreviewWrapper {
        PromoCard(
            overline = "ANDROID254 MEETUP",
            title = "Call for Speakers is open",
            body = "Submit a talk for the Kotlin Kenya & Android254 meetup. First-time speakers get a mentor.",
            actionLabel = "Submit a talk",
            onAction = {},
            modifier = Modifier.fillMaxWidth(),
            badge =
                if (sample.withBadge) {
                    ({ StatusBadge(label = "All year", tone = StatusBadgeTone.Success, showIcon = true) })
                } else {
                    null
                },
        )
    }
}
