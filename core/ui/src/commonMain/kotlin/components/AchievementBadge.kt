package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.core.EaseOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import ke.kotlinke.android254.core.ui.motion.TimelinePlayback
import ke.kotlinke.android254.core.ui.motion.TimelineWindow
import ke.kotlinke.android254.core.ui.motion.rememberTimelinePlayback
import ke.kotlinke.android254.core.ui.motion.springEasing
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.SpringToken
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val UNLOCK_MILLIS = 2000
private const val LOCK_TURN_DEGREES = 35f
private const val EARNED_FROM_SCALE = 0.7f
private const val DEFAULT_TEXT_LINES = 2
private const val LARGE_FONT_SCALE = 1.5f

private val LockRise = TimelineWindow(400, 150, EaseOut)
private val LockDrop = TimelineWindow(550, 150)
private val LockTurn = TimelineWindow(400, 300, EaseOut)
private val LockShrink = TimelineWindow(550, 150)
private val LockedFade = TimelineWindow(650, 200)
private val EarnedFade = TimelineWindow(650, 150)
private val EarnedScale = TimelineWindow(650, 550, springEasing(SpringToken(dampingRatio = 0.5f, stiffness = 1100f), 550))

private val Settled = TimelinePlayback(progress = { 1f })

@Composable
fun AchievementBadge(
    title: String,
    caption: String,
    icon: DrawableResource,
    earned: Boolean,
    modifier: Modifier = Modifier,
    unlocking: Boolean = false,
) {
    val playback =
        when {
            !earned -> null
            unlocking -> rememberTimelinePlayback(UNLOCK_MILLIS)
            else -> Settled
        }
    AchievementBadgeContent(title = title, caption = caption, icon = icon, playback = playback, modifier = modifier)
}

@Composable
private fun AchievementBadgeContent(
    title: String,
    caption: String,
    icon: DrawableResource,
    playback: TimelinePlayback?,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    val colorScheme = MaterialTheme.colorScheme
    val earned = playback != null
    val spoken =
        stringResource(
            if (earned) {
                Android254Strings.AchievementEarned
            } else {
                Android254Strings.AchievementLocked
            },
            title,
            caption,
        )
    val maxLines =
        if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
            Int.MAX_VALUE
        } else {
            DEFAULT_TEXT_LINES
        }
    Column(
        modifier
            .clearAndSetSemantics { contentDescription = spoken }
            .defaultMinSize(minHeight = sizes.achievementMinHeight)
            .background(Android254Theme.extendedColors.surfaceCard, Android254Theme.shapes.tile)
            .border(sizes.outlineBorder, colorScheme.outlineVariant, Android254Theme.shapes.tile)
            .padding(horizontal = spacing.space8, vertical = spacing.space16),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        Medallion(icon = icon, playback = playback)
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color =
                if (earned) {
                    colorScheme.onSurface
                } else {
                    colorScheme.onSurfaceVariant
                },
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Medallion(
    icon: DrawableResource,
    playback: TimelinePlayback?,
) {
    Box(Modifier.size(Android254Theme.sizes.achievementMedallion)) {
        LockedMedallion(
            icon = icon,
            modifier = Modifier.graphicsLayer { alpha = 1f - LockedFade.at(playback) },
        )
        if (playback != null) {
            EarnedMedallion(
                icon = icon,
                modifier =
                    Modifier.graphicsLayer {
                        alpha = EarnedFade.at(playback) * playback.alpha()
                        val scale = lerp(EARNED_FROM_SCALE, 1f, EarnedScale.at(playback))
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
        LockMark(playback)
    }
}

@Composable
private fun BoxScope.LockedMedallion(
    icon: DrawableResource,
    modifier: Modifier = Modifier,
) {
    val sizes = Android254Theme.sizes
    val colorScheme = MaterialTheme.colorScheme
    val outline = colorScheme.outline
    Box(
        modifier
            .matchParentSize()
            .background(colorScheme.surfaceContainerHigh, Android254Theme.shapes.pill)
            .drawBehind {
                val stroke = sizes.outlineBorder.toPx()
                val dash = sizes.achievementDash.toPx()
                drawCircle(
                    color = outline,
                    radius = (size.minDimension - stroke) / 2,
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        MedallionIcon(icon = icon, tint = Android254Theme.extendedColors.surfaceCard)
    }
}

@Composable
private fun BoxScope.EarnedMedallion(
    icon: DrawableResource,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .matchParentSize()
            .background(Android254Theme.brand.kotlinGradient, Android254Theme.shapes.pill),
        contentAlignment = Alignment.Center,
    ) {
        MedallionIcon(icon = icon, tint = Android254Theme.brand.onGradient)
    }
}

@Composable
private fun MedallionIcon(
    icon: DrawableResource,
    tint: Color,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(Android254Theme.sizes.achievementIcon),
        tint = tint,
    )
}

@Composable
private fun BoxScope.LockMark(playback: TimelinePlayback?) {
    val sizes = Android254Theme.sizes
    val colorScheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .align(Alignment.BottomEnd)
            .offset(sizes.achievementLockOffset, sizes.achievementLockOffset)
            .graphicsLayer {
                val rise = LockRise.at(playback) * sizes.achievementLockRise.toPx()
                val drop = LockDrop.at(playback) * (sizes.achievementLockRise + sizes.achievementLockDrop).toPx()
                val scale = 1f - LockShrink.at(playback)
                translationY = drop - rise
                rotationZ = LOCK_TURN_DEGREES * LockTurn.at(playback)
                scaleX = scale
                scaleY = scale
            }.size(sizes.achievementLock)
            .background(Android254Theme.extendedColors.surfaceCard, Android254Theme.shapes.pill)
            .padding(sizes.achievementLockBorder)
            .background(colorScheme.inverseSurface, Android254Theme.shapes.pill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(Android254Icons.Lock),
            contentDescription = null,
            modifier = Modifier.size(sizes.iconSm),
            tint = colorScheme.inverseOnSurface,
        )
    }
}

private fun TimelineWindow.at(playback: TimelinePlayback?): Float = playback?.let { fractionAt(it.timeMillis(UNLOCK_MILLIS)) } ?: 0f

private class UnlockFrameProvider : PreviewParameterProvider<Float> {
    override val values: Sequence<Float> = sequenceOf(0.2f, 0.275f, 0.34f, 0.4f, 1f)
}

@Android254ComponentPreviews
@Composable
private fun AchievementBadgePreview() {
    ComponentPreviewWrapper {
        Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            AchievementBadge(
                title = "Compose Champion",
                caption = "10+ Compose sessions",
                icon = Android254Icons.Bolt,
                earned = true,
                modifier = Modifier.width(PreviewWidth),
            )
            AchievementBadge(
                title = "First talk",
                caption = "Give your first talk",
                icon = Android254Icons.Mic,
                earned = false,
                modifier = Modifier.width(PreviewWidth),
            )
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun AchievementBadgeUnlockFramePreview(
    @PreviewParameter(UnlockFrameProvider::class) progress: Float,
) {
    ComponentPreviewWrapper {
        AchievementBadgeContent(
            title = "First talk",
            caption = "Earned today",
            icon = Android254Icons.Mic,
            playback = TimelinePlayback(progress = { progress }),
            modifier = Modifier.width(PreviewWidth),
        )
    }
}

private val PreviewWidth = 104.dp
