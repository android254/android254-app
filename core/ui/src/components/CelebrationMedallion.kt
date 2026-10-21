package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.icons.Android254Icons
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * RAMBLE SKETCH (ramble/celebration-animations). Single-timeline version of Figma's Celebrate medallion
 * (section 72:276, layers 151:654–151:669). One progress value, 0 → 1 over TIMELINE_MILLIS, drives every
 * layer; each layer maps it to its own window and easing, the way Figma's keyframes do.
 * Sizes, colours and resting positions come from the Celebration component (151:652).
 */

/** Figma's timeline length. In the app it plays once; Figma loops it only for the prototype. */
private const val TIMELINE_MILLIS = 2000

// Figma Celebration (151:652) › Burst (151:653): a 240x136 box, everything centred on (120, 68).
private val CanvasWidth = 240.dp
private val CanvasHeight = 136.dp
private val HaloRadius = 60.dp
private val MedallionRadius = 48.dp
private val IconSize = 44.dp
private val ConfettiCornerRadius = 2.dp

// CSS easings Figma exported: ease-out, ease-in-out, and M3 emphasized decelerate for the confetti flight.
private val EaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)
private val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * A spring's step response squeezed into an [Easing] over [durationMillis], like Figma's `linear(...)` curves.
 * Only for underdamped springs (damping below 1). It returns exactly 1 at the end so the last frame settles.
 */
private fun springEasing(
    dampingRatio: Float,
    stiffness: Float,
    durationMillis: Int,
): Easing {
    val omega = sqrt(stiffness)
    val dampedOmega = omega * sqrt(1f - dampingRatio * dampingRatio)
    return Easing { fraction ->
        if (fraction >= 1f) {
            1f
        } else {
            val seconds = fraction * durationMillis / 1000f
            val decay = exp(-dampingRatio * omega * seconds)
            1f - decay * (cos(dampedOmega * seconds) + dampingRatio * omega / dampedOmega * sin(dampedOmega * seconds))
        }
    }
}

/** One keyframe window on the timeline: 0 before [startMillis], 1 after [endMillis], eased in between. */
private class Track(
    val startMillis: Int,
    val endMillis: Int,
    val easing: Easing = LinearEasing,
) {
    fun at(timeMillis: Float): Float = eased(timeMillis, startMillis, endMillis - startMillis, easing)
}

private fun lerp(
    start: Float,
    stop: Float,
    fraction: Float,
): Float = start + (stop - start) * fraction

// Medallion (151:654): fades in 250–400ms, scales 0.3 → 1 on a ~0.6 damping spring (spatialFast is close).
private val MedallionFade = Track(250, 400, EaseOut)
private val MedallionScale =
    Track(
        250,
        750,
        springEasing(Android254MotionTokens.spatialFast.dampingRatio, Android254MotionTokens.spatialFast.stiffness, 500),
    )

// Halo (151:655): fades in 300–550ms, swells 0.6 → 1.12 by 750ms, then settles to 1 by 1150ms.
private val HaloFade = Track(300, 550, EaseOut)
private val HaloSwell = Track(300, 750, EaseOut)
private val HaloSettle = Track(750, 1150, EaseInOut)

// Icon (151:656): tilts -25° → 0° and pops 0 → 1 on a bouncier spring (~0.5 damping, ~16% overshoot), 400–850ms.
private val IconTilt = Track(400, 850, EaseOut)
private val IconScale = Track(400, 850, springEasing(0.5f, 1100f, 450))
private const val ICON_FROM_DEGREES = -25f

// Confetti (151:658–669): piece i starts at 450 + 40i ms. Fade 80ms, flight and scale 550ms, spin 950ms.
private const val CONFETTI_START_MILLIS = 450
private const val CONFETTI_FADE_MILLIS = 80
private const val CONFETTI_FLIGHT_MILLIS = 550
private const val CONFETTI_SPIN_MILLIS = 950
private const val CONFETTI_FROM_SCALE = 0.4f

/** The confetti token colours Figma uses: primary, inversePrimary, success, warning, error. */
private enum class ConfettiColor { Primary, InversePrimary, Success, Warning, Error }

/**
 * A confetti piece, in dp from the burst centre. It rests at ([restX], [restY]), sized [width] x [height]
 * (a dot when [round]), and starts the burst offset by ([fromX], [fromY]) from there, as Figma's keyframes do.
 */
private class ConfettiPiece(
    val restX: Float,
    val restY: Float,
    val fromX: Float,
    val fromY: Float,
    val fromDegrees: Float,
    val toDegrees: Float,
    val width: Float,
    val height: Float,
    val round: Boolean,
    val color: ConfettiColor,
)

/** [easing] applied to how far [timeMillis] is through the window that starts at [startMillis]. */
private fun eased(
    timeMillis: Float,
    startMillis: Int,
    lengthMillis: Int,
    easing: Easing,
): Float = easing.transform(((timeMillis - startMillis) / lengthMillis).coerceIn(0f, 1f))

// Figma 151:658–151:669 in burst order. Rest = the layer's centre minus (120, 68); rotations from radians.
private val Pieces =
    listOf(
        ConfettiPiece(-97f, -33f, 97f, 33f, 120f, 0f, 10f, 10f, round = true, ConfettiColor.Primary),
        ConfettiPiece(-73.4f, 32.7f, 76f, -35f, -182f, -25f, 8f, 14f, round = false, ConfettiColor.Success),
        ConfettiPiece(-87f, -3f, 87f, 3f, 194f, 0f, 6f, 6f, round = true, ConfettiColor.Warning),
        ConfettiPiece(81f, -39f, -81f, 39f, -231f, 0f, 10f, 10f, round = true, ConfettiColor.Success),
        ConfettiPiece(90f, 24.1f, -94f, -23f, 178f, 30f, 8f, 14f, round = false, ConfettiColor.Primary),
        ConfettiPiece(65f, 47f, -65f, -47f, -185f, 0f, 6f, 6f, round = true, ConfettiColor.Error),
        ConfettiPiece(-56.3f, -58f, 58f, 54f, 177f, -45f, 8f, 8f, round = false, ConfettiColor.Warning),
        ConfettiPiece(51f, -59f, -51f, 59f, -139f, 0f, 6f, 6f, round = true, ConfettiColor.Primary),
        ConfettiPiece(-108f, 46f, 108f, -46f, 176f, 0f, 8f, 8f, round = true, ConfettiColor.InversePrimary),
        ConfettiPiece(106.2f, -13.9f, -105f, 13f, -228f, -15f, 6f, 10f, round = false, ConfettiColor.Warning),
        ConfettiPiece(-63f, 59f, 63f, -59f, 130f, 0f, 6f, 6f, round = true, ConfettiColor.Success),
        ConfettiPiece(35.7f, 58f, -34f, -62f, -212f, -45f, 8f, 8f, round = false, ConfettiColor.Primary),
    )

/**
 * Where a celebration is: [progress] through the timeline (0 → 1), and [alpha], the crossfade that replaces the
 * timeline under reduce motion. Both are lambdas so they're read only while drawing.
 */
@Stable
class CelebrationPlayback(
    val progress: () -> Float,
    val alpha: () -> Float = { 1f },
)

/**
 * Plays the celebration once. Change [key] to replay. Under reduce motion the timeline skips to its resting frame,
 * which crossfades in over duration/short (150ms), as Figma's Celebration notes ask.
 */
@Composable
fun rememberCelebrationPlayback(key: Any? = Unit): CelebrationPlayback {
    val reduceMotion = Android254Theme.reduceMotion
    val progress = remember(key) { Animatable(0f) }
    val alpha = remember(key) { Animatable(1f) }
    LaunchedEffect(progress, alpha, reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
            alpha.snapTo(0f)
            alpha.animateTo(1f, tween(Android254MotionTokens.DURATION_SHORT_MILLIS))
        } else {
            alpha.snapTo(1f)
            progress.animateTo(1f, tween(TIMELINE_MILLIS, easing = LinearEasing))
        }
    }
    return remember(progress, alpha) { CelebrationPlayback(progress = { progress.value }, alpha = { alpha.value }) }
}

/**
 * The Celebrate medallion: a primaryContainer halo, a Kotlin-gradient medallion with a white [icon] that lands with
 * a twist, and confetti in token colours that bursts out and settles around it. Stateless: [playback] is read only
 * while drawing, so a running animation redraws this composable without recomposing it.
 */
@Composable
fun CelebrationMedallion(
    playback: CelebrationPlayback,
    modifier: Modifier = Modifier,
    icon: DrawableResource = Android254Icons.Event,
    contentDescription: String? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = Android254Theme.extendedColors
    val haloColor = colorScheme.primaryContainer
    val medallionBrush = Android254Theme.brand.kotlinGradient
    // Figma fixes the icon to neutral-100 (white) in both themes, for contrast on the gradient.
    val iconTint = ColorFilter.tint(Color.White)
    val confettiColors =
        ConfettiColor.entries.associateWith {
            when (it) {
                ConfettiColor.Primary -> colorScheme.primary
                ConfettiColor.InversePrimary -> colorScheme.inversePrimary
                ConfettiColor.Success -> extendedColors.success
                ConfettiColor.Warning -> extendedColors.warning
                ConfettiColor.Error -> colorScheme.error
            }
        }
    val painter = painterResource(icon)

    Spacer(
        modifier
            .size(CanvasWidth, CanvasHeight)
            // The lambda form of graphicsLayer reads alpha in the draw phase too: the crossfade never recomposes.
            .graphicsLayer { alpha = playback.alpha() }
            .then(
                if (contentDescription != null) {
                    Modifier.semantics {
                        this.contentDescription = contentDescription
                        role = Role.Image
                    }
                } else {
                    Modifier
                },
            ).drawWithCache {
                // Runs once per size (and per colour change), not every frame.
                val centre = Offset(size.width / 2, size.height / 2)
                val medallionRadius = MedallionRadius.toPx()
                val haloRadius = HaloRadius.toPx()
                val iconPx = IconSize.toPx()
                val cornerRadius = CornerRadius(ConfettiCornerRadius.toPx())

                onDrawBehind {
                    val t = playback.progress() * TIMELINE_MILLIS

                    // Halo first, so everything else sits on it.
                    val haloScale =
                        if (t < HaloSwell.endMillis) {
                            lerp(0.6f, 1.12f, HaloSwell.at(t))
                        } else {
                            lerp(1.12f, 1f, HaloSettle.at(t))
                        }
                    drawCircle(haloColor, radius = haloRadius * haloScale, center = centre, alpha = HaloFade.at(t))

                    // Confetti before the medallion, so pieces emerge from behind it.
                    Pieces.forEachIndexed { i, piece ->
                        val start = CONFETTI_START_MILLIS + i * Android254MotionTokens.STAGGER_STEP_MILLIS
                        val alpha = eased(t, start, CONFETTI_FADE_MILLIS, EaseOut)
                        if (alpha <= 0f) return@forEachIndexed
                        val remaining = 1f - eased(t, start, CONFETTI_FLIGHT_MILLIS, EmphasizedDecelerate)
                        val x = centre.x + (piece.restX + piece.fromX * remaining).dp.toPx()
                        val y = centre.y + (piece.restY + piece.fromY * remaining).dp.toPx()
                        val scale = lerp(CONFETTI_FROM_SCALE, 1f, eased(t, start, CONFETTI_FLIGHT_MILLIS, EaseOut))
                        val degrees = lerp(piece.fromDegrees, piece.toDegrees, eased(t, start, CONFETTI_SPIN_MILLIS, EaseOut))
                        val color = confettiColors.getValue(piece.color)
                        val pieceSize = Size(piece.width.dp.toPx(), piece.height.dp.toPx())
                        withTransform({
                            translate(x, y)
                            rotate(degrees, pivot = Offset.Zero)
                            scale(scale, scale, pivot = Offset.Zero)
                        }) {
                            if (piece.round) {
                                drawCircle(color, radius = pieceSize.width / 2, center = Offset.Zero, alpha = alpha)
                            } else {
                                drawRoundRect(
                                    color,
                                    topLeft = Offset(-pieceSize.width / 2, -pieceSize.height / 2),
                                    size = pieceSize,
                                    cornerRadius = cornerRadius,
                                    alpha = alpha,
                                )
                            }
                        }
                    }

                    // The brand gradient spans whatever it's drawn into. inset() shrinks the draw scope to the
                    // medallion's bounds, so the gradient runs edge to edge across the circle, not the whole burst.
                    val medallionScale = lerp(0.3f, 1f, MedallionScale.at(t))
                    withTransform({
                        scale(medallionScale, medallionScale, pivot = centre)
                        inset(
                            left = centre.x - medallionRadius,
                            top = centre.y - medallionRadius,
                            right = size.width - centre.x - medallionRadius,
                            bottom = size.height - centre.y - medallionRadius,
                        )
                    }) {
                        drawCircle(medallionBrush, alpha = MedallionFade.at(t))
                    }

                    val iconScale = IconScale.at(t)
                    val iconDegrees = lerp(ICON_FROM_DEGREES, 0f, IconTilt.at(t))
                    withTransform({
                        translate(centre.x - iconPx / 2, centre.y - iconPx / 2)
                        rotate(iconDegrees, pivot = Offset(iconPx / 2, iconPx / 2))
                        scale(iconScale, iconScale, pivot = Offset(iconPx / 2, iconPx / 2))
                    }) {
                        with(painter) { draw(Size(iconPx, iconPx), colorFilter = iconTint) }
                    }
                }
            },
    )
}

private class CelebrationFrameProvider : PreviewParameterProvider<Float> {
    // 300ms medallion popping, 600ms confetti mid-flight, 900ms confetti spinning, 2000ms settled.
    override val values = sequenceOf(0.15f, 0.3f, 0.45f, 1f)
}

/** The timeline frozen at a few frames. */
@PreviewLightDark
@Composable
private fun CelebrationMedallionFramePreview(
    @PreviewParameter(CelebrationFrameProvider::class) progress: Float,
) {
    ComponentPreviewWrapper {
        CelebrationMedallion(CelebrationPlayback(progress = { progress }))
    }
}

private class CelebrationAchievementProvider : PreviewParameterProvider<DrawableResource> {
    // Figma's achievements: RSVP confirmed, talk accepted, first connection, onboarding complete.
    override val values =
        sequenceOf(Android254Icons.Event, Android254Icons.Mic, Android254Icons.Groups, Android254Icons.RocketLaunch)
}

/** The resting frame with each achievement's icon. */
@PreviewLightDark
@Composable
private fun CelebrationMedallionAchievementPreview(
    @PreviewParameter(CelebrationAchievementProvider::class) icon: DrawableResource,
) {
    ComponentPreviewWrapper {
        CelebrationMedallion(CelebrationPlayback(progress = { 1f }), icon = icon)
    }
}

private class CelebrationCrossfadeProvider : PreviewParameterProvider<Float> {
    // 50ms, 100ms and 150ms into the reduce-motion crossfade.
    override val values = sequenceOf(0.33f, 0.66f, 1f)
}

/** Reduce motion: no timeline, the resting frame fades in. */
@PreviewLightDark
@Composable
private fun CelebrationMedallionReduceMotionPreview(
    @PreviewParameter(CelebrationCrossfadeProvider::class) alpha: Float,
) {
    ComponentPreviewWrapper {
        CelebrationMedallion(CelebrationPlayback(progress = { 1f }, alpha = { alpha }))
    }
}

/** Interactive mode: Replay plays it, the slider scrubs the timeline, and the switch tries the reduce-motion path. */
@PreviewLightDark
@Composable
private fun CelebrationMedallionPlaygroundPreview() {
    ComponentPreviewWrapper {
        var replays by remember { mutableIntStateOf(0) }
        var scrub by remember { mutableStateOf<Float?>(null) }
        var reduceMotion by remember { mutableStateOf(false) }
        CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
            val playing = rememberCelebrationPlayback(replays)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
            ) {
                CelebrationMedallion(CelebrationPlayback(progress = { scrub ?: playing.progress() }, alpha = playing.alpha))
                Slider(value = scrub ?: 0f, onValueChange = { scrub = it }, modifier = Modifier.width(CanvasWidth))
                Row(
                    modifier = Modifier.width(CanvasWidth),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Reduce motion",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Switch(
                        checked = reduceMotion,
                        onCheckedChange = {
                            reduceMotion = it
                            scrub = null
                            replays++
                        },
                    )
                }
                Button(
                    text = "Replay",
                    onClick = {
                        scrub = null
                        replays++
                    },
                )
            }
        }
    }
}
