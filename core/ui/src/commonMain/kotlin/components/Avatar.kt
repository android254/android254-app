package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource

/** The Avatar sizes from Figma (Indicators & identity: Avatar, node 65:70). */
enum class AvatarSize { XS, SM, MD, LG, XL }

/** The diameter of an Avatar of [size]: 24, 32, 40, 48 or 64dp. */
fun AvatarSize.diameter(): Dp =
    when (this) {
        AvatarSize.XS -> Android254Sizes.avatarXs
        AvatarSize.SM -> Android254Sizes.avatarSm
        AvatarSize.MD -> Android254Sizes.avatarMd
        AvatarSize.LG -> Android254Sizes.avatarLg
        AvatarSize.XL -> Android254Sizes.avatarXl
    }

/** The placeholder glyph's size: 16dp for XS and SM, 20dp for MD, and 24dp for LG and XL, as in Figma. */
fun AvatarSize.placeholderIconSize(): Dp =
    when (this) {
        AvatarSize.XS, AvatarSize.SM -> Android254Sizes.iconSm
        AvatarSize.MD -> Android254Sizes.iconMd
        AvatarSize.LG, AvatarSize.XL -> Android254Sizes.iconLg
    }

/** The initials' text style for [size], following Figma. XL uses the display face. */
internal fun AvatarSize.initialsStyle(typography: Typography): TextStyle =
    when (this) {
        AvatarSize.XS -> typography.labelSmall
        AvatarSize.SM -> typography.labelMedium
        AvatarSize.MD -> typography.labelLarge
        AvatarSize.LG -> typography.titleSmall
        AvatarSize.XL -> typography.titleLarge
    }

/**
 * Compose adds letter-spacing after every glyph, the last one included, so a centred initials Text is
 * measured one tracking wider than its ink and the glyphs sit left of centre by half a tracking. This is
 * that half, as the offset that moves the glyphs back to centre. It applies to one or two letters alike.
 * Tracking is in sp, so the offset follows the font scale through [density].
 */
internal fun initialsCentreOffset(
    style: TextStyle,
    density: Density,
): Dp {
    val tracking = style.letterSpacing
    if (tracking == TextUnit.Unspecified || tracking.value == 0f) {
        return 0.dp
    }
    val trackingPx =
        with(density) {
            if (tracking.type == TextUnitType.Em) {
                tracking.value * style.fontSize.toPx()
            } else {
                tracking.toPx()
            }
        }
    return with(density) { (trackingPx / 2f).toDp() }
}

/**
 * The initials for [name]: the first letter of the first and last words, uppercased, at most two letters.
 * A single word gives one letter, and a blank name gives "".
 */
fun initialsOf(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) {
        return ""
    }
    val letters =
        if (words.size == 1) {
            listOf(words.first().first())
        } else {
            listOf(words.first().first(), words.last().first())
        }
    return letters.joinToString(separator = "") { it.uppercase() }
}

/**
 * A round avatar for a person. It shows the photo that Coil loads from [model]. While it loads, on error,
 * and when [model] is null, it shows the initials of [name], or the person placeholder icon when the name is
 * blank. The name is the accessible label, so callers don't need to label it again.
 */
@Composable
fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.MD,
    model: Any? = null,
) {
    AvatarFrame(name, modifier, size, container = fallbackContainer(name)) {
        if (model == null) {
            AvatarFallback(name, size)
        } else {
            SubcomposeAsyncImage(
                model = model,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = { AvatarFallbackSlot(name, size) },
                error = { AvatarFallbackSlot(name, size) },
            )
        }
    }
}

/** An Avatar for a photo at [imageUrl], loaded by Coil. It behaves like the [model] overload. */
@Composable
fun Avatar(
    name: String,
    imageUrl: String,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.MD,
) {
    Avatar(name = name, modifier = modifier, size = size, model = imageUrl)
}

/** An Avatar that draws [image] directly, without Coil. Use it for a Painter the caller already has. */
@Composable
fun Avatar(
    name: String,
    image: Painter,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.MD,
) {
    AvatarFrame(name, modifier, size, container = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Image(
            painter = image,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

/** The fill behind an Avatar: primaryContainer when initials show, otherwise surfaceContainerHighest. */
@Composable
private fun fallbackContainer(name: String): Color =
    if (initialsOf(name).isNotEmpty()) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }

/** The round frame, sized from [size], with [content] centred inside it. */
@Composable
private fun AvatarFrame(
    name: String,
    modifier: Modifier,
    size: AvatarSize,
    container: Color,
    content: @Composable BoxScope.() -> Unit,
) {
    val semanticsModifier =
        if (name.isNotBlank()) {
            Modifier.semantics(mergeDescendants = true) { contentDescription = name }
        } else {
            Modifier
        }

    Box(
        modifier
            .size(size.diameter())
            .clip(Android254Theme.shapes.pill)
            .background(container)
            .then(semanticsModifier),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * The fallback inside a Coil loading or error slot. Coil's slot Box propagates min constraints, so a bare Text
 * is forced to the full circle and draws its glyphs at the top-left. This Box takes that full size and centres
 * the fallback, so it sits exactly where the name-only Avatar puts it.
 */
@Composable
private fun AvatarFallbackSlot(
    name: String,
    size: AvatarSize,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AvatarFallback(name, size)
    }
}

/** The initials of [name] when it has any, otherwise the person placeholder icon. */
@Composable
private fun AvatarFallback(
    name: String,
    size: AvatarSize,
) {
    val colorScheme = MaterialTheme.colorScheme
    val initials = initialsOf(name)
    if (initials.isNotEmpty()) {
        val style = size.initialsStyle(MaterialTheme.typography)
        Text(
            text = initials,
            style = style,
            color = colorScheme.onPrimaryContainer,
            // absoluteOffset, not offset: trailing tracking sits on the glyphs' visual right in any layout direction.
            modifier = Modifier.absoluteOffset(x = initialsCentreOffset(style, LocalDensity.current)),
        )
    } else {
        Icon(
            painter = painterResource(Android254Icons.Person),
            contentDescription = null,
            modifier = Modifier.size(size.placeholderIconSize()),
            tint = colorScheme.onSurfaceVariant,
        )
    }
}

/** One Avatar sample for previews: a [size], a name, and whether it has a photo. */
data class AvatarSample(
    val size: AvatarSize,
    val name: String,
    val hasImage: Boolean,
)

class AvatarPreviewProvider : PreviewParameterProvider<AvatarSample> {
    override val values: Sequence<AvatarSample> =
        sequence {
            for (size in AvatarSize.entries) {
                yield(AvatarSample(size, name = "Zawadi Ochieng", hasImage = false))
                yield(AvatarSample(size, name = "amani", hasImage = false))
                yield(AvatarSample(size, name = "", hasImage = false))
                yield(AvatarSample(size, name = "Zawadi Ochieng", hasImage = true))
            }
        }
}

@Android254ComponentPreviews
@Composable
private fun AvatarPreview(
    @PreviewParameter(AvatarPreviewProvider::class) sample: AvatarSample,
) {
    ComponentPreviewWrapper {
        if (sample.hasImage) {
            Avatar(
                name = sample.name,
                size = sample.size,
                // Previews draw a flat theme colour through the Painter overload, so they never reach Coil.
                image = ColorPainter(MaterialTheme.colorScheme.outlineVariant),
            )
        } else {
            // No model, so the initials or placeholder show. Coil isn't called in previews.
            Avatar(name = sample.name, size = sample.size)
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun AvatarModelNullPreview(
    @PreviewParameter(AvatarPreviewProvider::class) sample: AvatarSample,
) {
    ComponentPreviewWrapper {
        // The model overload with a null model: it must look the same as the name-only Avatar above.
        Avatar(name = sample.name, size = sample.size, model = null)
    }
}

@Android254ComponentPreviews
@Composable
private fun AvatarCoilSlotPreview(
    @PreviewParameter(AvatarPreviewProvider::class) sample: AvatarSample,
) {
    ComponentPreviewWrapper {
        // Reproduces Coil's loading/error slot, which propagates min constraints: the fallback must stay centred.
        AvatarFrame(sample.name, Modifier, sample.size, container = fallbackContainer(sample.name)) {
            Box(Modifier.fillMaxSize(), propagateMinConstraints = true) {
                AvatarFallbackSlot(sample.name, sample.size)
            }
        }
    }
}
