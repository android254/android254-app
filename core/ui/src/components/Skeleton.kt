package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme

private const val SKELETON_MIN_ALPHA = 0.4f
private const val SKELETON_PULSE_MILLIS = 1000

/**
 * A loading placeholder block, sized by [modifier]. It pulses between alpha 0.4 and 1 over one second.
 * With reduce motion on, it stays at full alpha and doesn't pulse.
 * Use it where content will appear, so the loading state keeps the shape of the real layout.
 */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
) {
    if (Android254Theme.reduceMotion) {
        SkeletonBone(modifier, shape, alpha = 1f)
    } else {
        PulsingSkeleton(modifier, shape)
    }
}

@Composable
private fun PulsingSkeleton(
    modifier: Modifier,
    shape: Shape,
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = SKELETON_MIN_ALPHA,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = SKELETON_PULSE_MILLIS),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "skeletonAlpha",
    )
    SkeletonBone(modifier, shape, alpha)
}

@Composable
private fun SkeletonBone(
    modifier: Modifier,
    shape: Shape,
    alpha: Float,
) {
    Box(
        modifier
            .alpha(alpha)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, shape),
    )
}

/**
 * A loading placeholder for a list row: a rounded avatar block and two text lines.
 */
@Composable
fun SkeletonListItem(modifier: Modifier = Modifier) {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    Row(
        modifier
            .fillMaxWidth()
            .height(sizes.skeletonListItemHeight)
            .padding(horizontal = spacing.space16, vertical = spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        Skeleton(Modifier.size(sizes.iconContainer), shape = MaterialTheme.shapes.medium)
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            Skeleton(Modifier.fillMaxWidth(0.66f).height(sizes.skeletonLineLarge))
            Skeleton(Modifier.fillMaxWidth(0.88f).height(sizes.skeletonLineSmall))
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun SkeletonPreview() {
    val spacing = Android254Theme.spacing
    ComponentPreviewWrapper {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
            Skeleton(Modifier.size(spacing.space48))
            Skeleton(Modifier.width(spacing.space64).height(spacing.space12), shape = MaterialTheme.shapes.extraSmall)
            Skeleton(Modifier.fillMaxWidth().height(spacing.space24), shape = Android254Theme.shapes.button)
            Skeleton(Modifier.fillMaxWidth().height(spacing.space64), shape = Android254Theme.shapes.card)
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun SkeletonReduceMotionPreview() {
    val spacing = Android254Theme.spacing
    ComponentPreviewWrapper {
        CompositionLocalProvider(LocalReduceMotion provides true) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
                Skeleton(Modifier.fillMaxWidth().height(spacing.space24), shape = Android254Theme.shapes.button)
                Skeleton(Modifier.fillMaxWidth().height(spacing.space64), shape = Android254Theme.shapes.card)
                SkeletonListItem()
            }
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun SkeletonListItemPreview() {
    ComponentPreviewWrapper {
        Column(Modifier.fillMaxWidth()) {
            SkeletonListItem()
            SkeletonListItem()
            SkeletonListItem()
        }
    }
}
