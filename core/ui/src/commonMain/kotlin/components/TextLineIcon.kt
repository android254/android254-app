package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** The icon size at a font scale: [base] times [fontScale]. At 2f, a 20.dp base becomes 40.dp. */
fun fontScaledSize(
    base: Dp,
    fontScale: Float,
): Dp = base * fontScale

/**
 * A decorative icon that sits centred on the first line of text. Its box is as tall as [lineStyle]'s line height, so
 * it lines up with a [Text] that uses the same style. The icon grows with the system font scale, from [baseSize].
 * Use it beside text, such as in an InlineNote, where the icon should follow the first line rather than the whole block.
 */
@Composable
fun TextLineIcon(
    icon: DrawableResource,
    tint: Color,
    lineStyle: TextStyle,
    modifier: Modifier = Modifier,
    baseSize: Dp = Android254Theme.sizes.iconMd,
) {
    val density = LocalDensity.current
    val lineHeight = with(density) { lineStyle.lineHeight.toDp() }
    Box(
        modifier = modifier.height(lineHeight),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(fontScaledSize(baseSize, density.fontScale)),
            tint = tint,
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun TextLineIconPreview() {
    ComponentPreviewWrapper {
        val style = MaterialTheme.typography.bodyLarge
        Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            TextLineIcon(
                icon = Android254Icons.Info,
                tint = MaterialTheme.colorScheme.primary,
                lineStyle = style,
            )
            Text("Centred on the first line of text", style = style)
        }
    }
}
