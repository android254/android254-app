package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import ke.kotlinke.android254.core.ui.icons.Android254Icons
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.motion.TimelinePlayback
import ke.kotlinke.android254.core.ui.motion.TimelineWindow
import ke.kotlinke.android254.core.ui.motion.rememberTimelinePlayback
import ke.kotlinke.android254.core.ui.motion.springEasing
import ke.kotlinke.android254.core.ui.motion.timelineFadeIn
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254ShapeTokens
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.SpringToken
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/*
 * RAMBLE SKETCH (ramble/celebration-animations). Figma's Celebration (151:652) on a single timeline: one
 * progress value, 0 → 1 over CELEBRATION_TIMELINE_MILLIS, drives every layer through its own TimelineWindow,
 * the way Figma's keyframes do. Sizes, colours, resting positions and timings come from the component.
 */

/** Figma's timeline length. It plays once; Figma loops it only for the prototype. */
const val CELEBRATION_TIMELINE_MILLIS = 2000

// Burst (151:653): a 240x136 box, everything centred on (120, 68).
private val BurstWidth = 240.dp
private val BurstHeight = 136.dp
private val HaloRadius = 60.dp
private val MedallionRadius = 48.dp
private val IconSize = 44.dp

// Medallion (151:654): fades in, then springs 0.3 → 1 (about 9% overshoot, which spatialFast matches).
private val MedallionFade = TimelineWindow(250, 150, EaseOut)
private val MedallionScale = TimelineWindow(250, 500, springEasing(Android254MotionTokens.spatialFast, 500))

// Halo (151:655): fades in, swells 0.6 → 1.12, then settles to 1.
private val HaloFade = TimelineWindow(300, 250, EaseOut)
private val HaloSwell = TimelineWindow(300, 450, EaseOut)
private val HaloSettle = TimelineWindow(750, 400, EaseInOut)

// Icon (151:656): tilts -25° → 0° and pops 0 → 1 on a bouncier spring than any token (about 16% overshoot).
private val IconPopSpring = SpringToken(dampingRatio = 0.5f, stiffness = 1100f)
private val IconTilt = TimelineWindow(400, 450, EaseOut)
private val IconScale = TimelineWindow(400, 450, springEasing(IconPopSpring, 450))
private const val ICON_FROM_DEGREES = -25f

// Title and Body (151:670, 151:671): fade up 12dp over duration/medium, the body two stagger steps behind.
private val TextRise = 12.dp
private val TitleFadeIn = TimelineWindow(700, Android254MotionTokens.DURATION_MEDIUM_MILLIS, EaseOut)
private val BodyFadeIn =
    TimelineWindow(
        700 + 2 * Android254MotionTokens.STAGGER_STEP_MILLIS,
        Android254MotionTokens.DURATION_MEDIUM_MILLIS,
        EaseOut,
    )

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
    val cornerRadius: Float = 2f,
)

// Confetti (151:658–151:669) in burst order. Rest = the layer's centre minus (120, 68); rotations from radians.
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

/** A confetti piece's windows on its timeline: it fades in fast, flies out and grows, and spins a little longer. */
private class ConfettiWindows(
    start: Int,
    flightMillis: Int,
    spinMillis: Int,
) {
    val fade = TimelineWindow(start, 80, EaseOut)
    val flight = TimelineWindow(start, flightMillis, Android254MotionTokens.emphasizedDecelerate)
    val grow = TimelineWindow(start, flightMillis, EaseOut)
    val spin = TimelineWindow(start, spinMillis, EaseOut)
}

// The burst's pieces start 450ms in, one stagger step apart.
private val PieceWindows =
    Pieces.indices.map { ConfettiWindows(450 + it * Android254MotionTokens.STAGGER_STEP_MILLIS, 550, 950) }

private const val CONFETTI_FROM_SCALE = 0.4f

/** The confetti colours from the theme. */
@Composable
private fun confettiColors(): Map<ConfettiColor, Color> {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = Android254Theme.extendedColors
    return ConfettiColor.entries.associateWith {
        when (it) {
            ConfettiColor.Primary -> colorScheme.primary
            ConfettiColor.InversePrimary -> colorScheme.inversePrimary
            ConfettiColor.Success -> extendedColors.success
            ConfettiColor.Warning -> extendedColors.warning
            ConfettiColor.Error -> colorScheme.error
        }
    }
}

/** Draws [pieces] around [centre] as they are [timeMillis] into their [windows]. */
private fun DrawScope.drawConfetti(
    pieces: List<ConfettiPiece>,
    windows: List<ConfettiWindows>,
    timeMillis: Float,
    centre: Offset,
    colors: Map<ConfettiColor, Color>,
) {
    pieces.forEachIndexed { i, piece ->
        val window = windows[i]
        val alpha = window.fade.fractionAt(timeMillis)
        if (alpha <= 0f) {
            return@forEachIndexed
        }
        val remaining = 1f - window.flight.fractionAt(timeMillis)
        val x = centre.x + (piece.restX + piece.fromX * remaining).dp.toPx()
        val y = centre.y + (piece.restY + piece.fromY * remaining).dp.toPx()
        val scale = lerp(CONFETTI_FROM_SCALE, 1f, window.grow.fractionAt(timeMillis))
        val degrees = lerp(piece.fromDegrees, piece.toDegrees, window.spin.fractionAt(timeMillis))
        val color = colors.getValue(piece.color)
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
                    cornerRadius = CornerRadius(piece.cornerRadius.dp.toPx()),
                    alpha = alpha,
                )
            }
        }
    }
}

// Figma: haptic CONFIRM at the burst's peak, when the medallion's spring overshoots (about 140ms into its pop).
private val HapticAtMillis = MedallionScale.startMillis + 140

/**
 * Plays the celebration once, with a confirm haptic at the burst's peak; change [key] to replay. Under reduce
 * motion its resting frame crossfades in, and the haptic still plays: it isn't motion.
 */
@Composable
fun rememberCelebrationPlayback(key: Any? = Unit): TimelinePlayback {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(key) {
        delay(HapticAtMillis.toLong())
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    return rememberTimelinePlayback(CELEBRATION_TIMELINE_MILLIS, key)
}

/**
 * Figma's Celebration, the body of a bottom sheet for an achievement: the [CelebrationMedallion], then [title]
 * (a heading) and [body], which fade up once the burst has landed. All of it follows [playback].
 */
@Composable
fun CelebrationSection(
    title: String,
    body: String,
    playback: TimelinePlayback,
    modifier: Modifier = Modifier,
    icon: DrawableResource = Android254Icons.Event,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier = modifier.padding(top = spacing.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        CelebrationMedallion(playback, icon = icon)
        Text(
            text = title,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics { heading() }
                    .timelineFadeIn(playback, CELEBRATION_TIMELINE_MILLIS, TitleFadeIn, riseBy = TextRise),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .timelineFadeIn(playback, CELEBRATION_TIMELINE_MILLIS, BodyFadeIn, riseBy = TextRise),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * The burst: a primaryContainer halo, a Kotlin-gradient medallion with a white [icon] that lands with a twist, and
 * confetti in token colours that bursts out and settles around it. Decorative, so it has no semantics. [playback]
 * is read only while drawing, so a running animation redraws this composable without recomposing it.
 */
@Composable
fun CelebrationMedallion(
    playback: TimelinePlayback,
    modifier: Modifier = Modifier,
    icon: DrawableResource = Android254Icons.Event,
) {
    val haloColor = MaterialTheme.colorScheme.primaryContainer
    val medallionBrush = Android254Theme.brand.kotlinGradient
    // Figma fixes the icon to neutral-100 (white) in both themes, for contrast on the gradient.
    val iconTint = ColorFilter.tint(Android254Theme.brand.onGradient)
    val confettiColors = confettiColors()
    val painter = painterResource(icon)

    Spacer(
        modifier
            .size(BurstWidth, BurstHeight)
            // The lambda form of graphicsLayer reads alpha in the draw phase too: the crossfade never recomposes.
            .graphicsLayer { alpha = playback.alpha() }
            .drawWithCache {
                // Runs once per size (and per colour change), not every frame.
                val centre = Offset(size.width / 2, size.height / 2)
                val medallionRadius = MedallionRadius.toPx()
                val haloRadius = HaloRadius.toPx()
                val iconPx = IconSize.toPx()

                onDrawBehind {
                    val t = playback.timeMillis(CELEBRATION_TIMELINE_MILLIS)

                    // Halo first, so everything else sits on it.
                    val haloScale =
                        if (t < HaloSwell.endMillis) {
                            lerp(0.6f, 1.12f, HaloSwell.fractionAt(t))
                        } else {
                            lerp(1.12f, 1f, HaloSettle.fractionAt(t))
                        }
                    drawCircle(haloColor, radius = haloRadius * haloScale, center = centre, alpha = HaloFade.fractionAt(t))

                    // Confetti before the medallion, so pieces emerge from behind it.
                    drawConfetti(Pieces, PieceWindows, t, centre, confettiColors)

                    // The brand gradient spans whatever it's drawn into. inset() shrinks the draw scope to the
                    // medallion's bounds, so the gradient runs edge to edge across the circle, not the whole burst.
                    val medallionScale = lerp(0.3f, 1f, MedallionScale.fractionAt(t))
                    withTransform({
                        scale(medallionScale, medallionScale, pivot = centre)
                        inset(
                            left = centre.x - medallionRadius,
                            top = centre.y - medallionRadius,
                            right = size.width - centre.x - medallionRadius,
                            bottom = size.height - centre.y - medallionRadius,
                        )
                    }) {
                        drawCircle(medallionBrush, alpha = MedallionFade.fractionAt(t))
                    }

                    val iconScale = IconScale.fractionAt(t)
                    val iconDegrees = lerp(ICON_FROM_DEGREES, 0f, IconTilt.fractionAt(t))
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

/*
 * The Celebrate toast's badge (Toast, Tone=Celebrate, 289:1182): a Kotlin-gradient badge with a white star and five
 * confetti specks just outside it. Figma draws it at rest with no keyframes, so the burst below is ours: the specks
 * fly out of the badge as it pops, on the same windows as the big burst at toast scale.
 */

/** The Celebrate toast's timeline: the badge pop, then the specks' burst. */
internal const val CELEBRATE_TOAST_TIMELINE_MILLIS = 700

// BadgeWrap's specks (289:1183), in dp from the badge centre. Each one bursts out of the centre.
private val ToastPieces =
    listOf(
        ConfettiPiece(-21f, -15f, 21f, 15f, 150f, 0f, 6f, 6f, round = true, ConfettiColor.Success),
        ConfettiPiece(18.2f, -21.8f, -18.2f, 21.8f, -180f, -30f, 5f, 8f, round = false, ConfettiColor.Warning, 1.5f),
        ConfettiPiece(21f, 13f, -21f, -13f, -150f, 0f, 6f, 6f, round = true, ConfettiColor.InversePrimary),
        ConfettiPiece(-18.8f, 14.2f, 18.8f, -14.2f, 120f, -30f, 5f, 8f, round = false, ConfettiColor.Error, 1.5f),
        ConfettiPiece(0f, -25f, 0f, 25f, 150f, 0f, 4f, 4f, round = true, ConfettiColor.Primary),
    )

// The specks start two stagger steps in, once the badge has begun its pop, and land over duration/medium.
private val ToastPieceWindows =
    ToastPieces.indices.map {
        ConfettiWindows(
            start = (2 + it) * Android254MotionTokens.STAGGER_STEP_MILLIS,
            flightMillis = Android254MotionTokens.DURATION_MEDIUM_MILLIS,
            spinMillis = 450,
        )
    }

/** A Celebrate toast at rest, for the static toast and settled previews. */
internal val SettledCelebrateToast = TimelinePlayback(progress = { 1f })

/** Plays the Celebrate toast's burst once per [key]. Under reduce motion the specks are drawn at rest. */
@Composable
internal fun rememberCelebrateToastPlayback(key: Any?): TimelinePlayback = rememberTimelinePlayback(CELEBRATE_TOAST_TIMELINE_MILLIS, key)

/**
 * The Celebrate toast's badge. The specks are drawn behind the badge and outside its 40dp bounds, as in Figma, and
 * before [badgeModifier], so the host's badge pop scales the badge but not the confetti. Only [playback]'s
 * progress is used: the toast does its own fading.
 */
@Composable
internal fun CelebrateToastBadge(
    playback: TimelinePlayback,
    icon: DrawableResource,
    badgeModifier: Modifier,
) {
    val sizes = Android254Theme.sizes
    val confettiColors = confettiColors()
    Box(
        Modifier
            .size(sizes.iconContainer)
            .drawBehind {
                drawConfetti(ToastPieces, ToastPieceWindows, playback.timeMillis(CELEBRATE_TOAST_TIMELINE_MILLIS), center, confettiColors)
            }.then(badgeModifier)
            .background(Android254Theme.brand.kotlinGradient, Android254ShapeTokens.pill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(sizes.iconLg),
            // Figma's star is white on the gradient in both themes.
            tint = Android254Theme.brand.onGradient,
        )
    }
}

private const val SAMPLE_TITLE = "You’re in!"
private const val SAMPLE_BODY = "See you at iHub on Sun, 24 Jan at 9:30 AM. We’ll remind you the day before."

// Figma's Celebration is 312dp wide, the width of a bottom sheet's content on a phone.
private val PreviewWidth = 312.dp

private class CelebrationFrameProvider : PreviewParameterProvider<Float> {
    // 300ms medallion popping, 600ms confetti mid-flight, 900ms title rising, 2000ms settled.
    override val values = sequenceOf(0.15f, 0.3f, 0.45f, 1f)
}

/** The timeline frozen at a few frames. */
@PreviewLightDark
@Composable
private fun CelebrationSectionFramePreview(
    @PreviewParameter(CelebrationFrameProvider::class) progress: Float,
) {
    ComponentPreviewWrapper {
        CelebrationSection(
            title = SAMPLE_TITLE,
            body = SAMPLE_BODY,
            playback = TimelinePlayback(progress = { progress }),
            modifier = Modifier.width(PreviewWidth),
        )
    }
}

private class CelebrationAchievement(
    val icon: DrawableResource,
    val title: String,
    val body: String,
)

private class CelebrationAchievementProvider : PreviewParameterProvider<CelebrationAchievement> {
    // Figma's achievements: RSVP confirmed, talk accepted, first connection, onboarding complete.
    override val values =
        sequenceOf(
            CelebrationAchievement(
                Android254Icons.Event,
                SAMPLE_TITLE,
                SAMPLE_BODY,
            ),
            CelebrationAchievement(
                Android254Icons.Mic,
                "Your talk is in!",
                "“Compose Multiplatform in production” is on the DevFest agenda. Check your email for speaker details.",
            ),
            CelebrationAchievement(
                Android254Icons.Groups,
                "First connection",
                "You and Amani Kimani are connected. Say hi before the next meetup.",
            ),
            CelebrationAchievement(
                Android254Icons.RocketLaunch,
                "You’re all set",
                "Your profile is ready. Find an event near you to get started.",
            ),
        )
}

/** The resting frame for each achievement, at 100% and 200% text, where long titles wrap. */
@Android254ComponentPreviews
@Composable
private fun CelebrationSectionAchievementPreview(
    @PreviewParameter(CelebrationAchievementProvider::class) achievement: CelebrationAchievement,
) {
    ComponentPreviewWrapper {
        CelebrationSection(
            title = achievement.title,
            body = achievement.body,
            playback = TimelinePlayback(progress = { 1f }),
            modifier = Modifier.width(PreviewWidth),
            icon = achievement.icon,
        )
    }
}

private class CelebrationCrossfadeProvider : PreviewParameterProvider<Float> {
    // 50ms, 100ms and 150ms into the reduce-motion crossfade.
    override val values = sequenceOf(0.33f, 0.66f, 1f)
}

/** Reduce motion: no timeline, the resting frame fades in. */
@PreviewLightDark
@Composable
private fun CelebrationSectionReduceMotionPreview(
    @PreviewParameter(CelebrationCrossfadeProvider::class) alpha: Float,
) {
    ComponentPreviewWrapper {
        CelebrationSection(
            title = SAMPLE_TITLE,
            body = SAMPLE_BODY,
            playback = TimelinePlayback(progress = { 1f }, alpha = { alpha }),
            modifier = Modifier.width(PreviewWidth),
        )
    }
}

/** Interactive mode: Replay plays it, the slider scrubs the timeline, and the switch tries the reduce-motion path. */
@PreviewLightDark
@Composable
private fun CelebrationSectionPlaygroundPreview() {
    ComponentPreviewWrapper {
        var replays by remember { mutableIntStateOf(0) }
        var scrub by remember { mutableStateOf<Float?>(null) }
        var reduceMotion by remember { mutableStateOf(false) }
        CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
            val playing = rememberCelebrationPlayback(replays)
            Column(
                modifier = Modifier.width(PreviewWidth),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
            ) {
                CelebrationSection(
                    title = SAMPLE_TITLE,
                    body = SAMPLE_BODY,
                    playback = TimelinePlayback(progress = { scrub ?: playing.progress() }, alpha = playing.alpha),
                )
                Slider(value = scrub ?: 0f, onValueChange = { scrub = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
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
