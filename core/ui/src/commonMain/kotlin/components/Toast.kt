package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.motion.TimelinePlayback
import ke.kotlinke.android254.core.ui.motion.motionSpringsOn
import ke.kotlinke.android254.core.ui.motion.toastEnterSpec
import ke.kotlinke.android254.core.ui.motion.toastFadeSpec
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254ShapeTokens
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.BrandColors
import ke.kotlinke.android254.core.ui.theme.BrandColorsDefault
import ke.kotlinke.android254.core.ui.theme.ExtendedColors
import ke.kotlinke.android254.core.ui.theme.elevation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private const val DRAFT_SAVED_MESSAGE = "Draft saved"

/** The tones of a Toast, from Figma's Toast component (node 289:1199). */
enum class ToastTone { Success, Info, Warning, Error, Celebrate }

/** Where the toast host shows toasts. Top is Figma's anchor: 8dp below the status bar. */
enum class ToastPlacement { Top, Bottom }

/** The badge's container colour and the colour its icon is tinted with. */
@Immutable
data class ToastBadgeColors(
    val container: Color,
    val content: Color,
)

/**
 * Figma's badge colours for each tone, from theme colour roles. Success uses the extended success role, Info uses
 * primary, Warning uses the extended warning role and Error uses error. Celebrate's badge is drawn by
 * [CelebrateToastBadge] (the Kotlin gradient with confetti), so only its icon colour, the brand's `onGradient`, is used here.
 */
fun ToastTone.badgeColors(
    colorScheme: ColorScheme,
    extendedColors: ExtendedColors,
    brandColors: BrandColors = BrandColorsDefault,
): ToastBadgeColors =
    when (this) {
        ToastTone.Success -> ToastBadgeColors(extendedColors.success, extendedColors.onSuccess)
        ToastTone.Info -> ToastBadgeColors(colorScheme.primary, colorScheme.onPrimary)
        ToastTone.Warning -> ToastBadgeColors(extendedColors.warning, extendedColors.onWarning)
        ToastTone.Error -> ToastBadgeColors(colorScheme.error, colorScheme.onError)
        ToastTone.Celebrate -> ToastBadgeColors(Color.Transparent, brandColors.onGradient)
    }

/**
 * The tone's icon from [Android254Icons]. Celebrate uses the filled star, drawn white on its gradient badge.
 */
fun ToastTone.icon(): DrawableResource =
    when (this) {
        ToastTone.Success -> Android254Icons.CheckCircle
        ToastTone.Info -> Android254Icons.Info
        ToastTone.Warning -> Android254Icons.Warning
        ToastTone.Error -> Android254Icons.Error
        ToastTone.Celebrate -> Android254Icons.StarFilled
    }

/**
 * How long a toast of this tone stays before it dismisses itself, in milliseconds: 4s for Success, Info and
 * Celebrate, and 6s for Warning and Error (Figma, node 289:1199). Figma also says a toast with an action isn't
 * auto-dismissed while TalkBack is on. That needs a platform signal common code doesn't have, so it isn't built
 * here, and [hasAction] doesn't change the time yet.
 */
@Suppress("UNUSED_PARAMETER")
fun ToastTone.defaultDuration(hasAction: Boolean): Long =
    when (this) {
        ToastTone.Warning, ToastTone.Error -> Android254MotionTokens.LONG_TOAST_TIMEOUT_MILLIS
        ToastTone.Success, ToastTone.Info, ToastTone.Celebrate -> Android254MotionTokens.TOAST_TIMEOUT_MILLIS
    }

/**
 * A floating pill with a badge, a [message] and an optional action, styled from Figma. Use the typed overload [Toast]
 * with a [ToastTone] by default. This overload takes the badge directly, for tones or icons Figma doesn't draw.
 * The action shows only when both [actionLabel] and [onAction] are set, with a 48dp touch target.
 *
 * Toasts are for short messages. A [message] longer than [maxLines] is cut off with an ellipsis (default 2 lines).
 */
@Composable
fun Toast(
    message: String,
    badgeColors: ToastBadgeColors,
    icon: DrawableResource?,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    maxLines: Int = 2,
) {
    ToastPill(
        message = message,
        badgeColors = badgeColors,
        icon = icon,
        modifier = modifier,
        actionLabel = actionLabel,
        onAction = onAction,
        maxLines = maxLines,
        badgeModifier = Modifier,
    )
}

/** The pill itself. [badgeModifier] lets the host pop the badge without changing the pill's layout. */
@Composable
internal fun ToastPill(
    message: String,
    badgeColors: ToastBadgeColors,
    icon: DrawableResource?,
    modifier: Modifier,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    maxLines: Int,
    badgeModifier: Modifier,
    celebrate: TimelinePlayback? = null,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    val shape = Android254Theme.shapes.toast
    val colors = MaterialTheme.colorScheme
    val hasAction = actionLabel != null && onAction != null
    val stacked = stacksToastAction(hasAction, LocalDensity.current.fontScale)
    val badge: @Composable () -> Unit = {
        if (celebrate != null && icon != null) {
            CelebrateToastBadge(celebrate, icon, badgeModifier)
        } else {
            Box(
                Modifier
                    .size(sizes.iconContainer)
                    .then(badgeModifier)
                    .background(badgeColors.container, Android254ShapeTokens.pill),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        modifier = Modifier.size(sizes.iconLg),
                        tint = badgeColors.content,
                    )
                }
            }
        }
    }
    val actionButton: @Composable () -> Unit = {
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.defaultMinSize(minWidth = sizes.touchMin, minHeight = sizes.touchMin),
                contentPadding = PaddingValues(horizontal = spacing.space12),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.inversePrimary),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .elevation(Android254Theme.elevation.level3, shape)
            .background(colors.inverseSurface, shape)
            .defaultMinSize(minHeight = sizes.toastMinHeight)
            .padding(spacing.space8),
        horizontalArrangement = Arrangement.spacedBy(spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        badge()
        if (stacked) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(
                    text = message,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inverseOnSurface,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                actionButton()
            }
        } else {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inverseOnSurface,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
            actionButton()
        }
    }
}

internal const val TOAST_STACKED_ACTION_FONT_SCALE = 1.5f

internal fun stacksToastAction(
    hasAction: Boolean,
    fontScale: Float,
): Boolean = hasAction && fontScale >= TOAST_STACKED_ACTION_FONT_SCALE

/**
 * A toast for [tone], styled from Figma: the tone's badge colour and icon, and the default pill. This is the default
 * way to use Toast. It calls the styled overload with the tone's colours and icon.
 *
 * Toasts are for short messages. A [message] longer than [maxLines] is cut off with an ellipsis (default 2 lines).
 */
@Composable
fun Toast(
    message: String,
    modifier: Modifier = Modifier,
    tone: ToastTone = ToastTone.Success,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    maxLines: Int = 2,
) {
    ToastPill(
        message = message,
        badgeColors =
            tone.badgeColors(MaterialTheme.colorScheme, Android254Theme.extendedColors, Android254Theme.brand),
        icon = tone.icon(),
        modifier = modifier,
        actionLabel = actionLabel,
        onAction = onAction,
        maxLines = maxLines,
        badgeModifier = Modifier,
        celebrate = SettledCelebrateToast.takeIf { tone == ToastTone.Celebrate },
    )
}

/**
 * The haptic a toast of this tone plays as it appears (Figma, node 289:1199): confirm for Success and Celebrate,
 * reject for Error, none for Info and Warning.
 */
fun ToastTone.haptic(): HapticFeedbackType? =
    when (this) {
        ToastTone.Success, ToastTone.Celebrate -> HapticFeedbackType.Confirm
        ToastTone.Error -> HapticFeedbackType.Reject
        ToastTone.Info, ToastTone.Warning -> null
    }

/**
 * Snackbar visuals that carry a [ToastTone] and its timing to [Android254ToastHost]. Send them with [showToast], which
 * builds them. [durationMillis] defaults to the tone's [defaultDuration]. The host does the timing, so the Snackbar's
 * own timeout is [SnackbarDuration.Indefinite].
 */
class Android254ToastVisuals(
    override val message: String,
    val tone: ToastTone = ToastTone.Success,
    override val actionLabel: String? = null,
    val durationMillis: Long = tone.defaultDuration(actionLabel != null),
) : SnackbarVisuals {
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Indefinite
}

/** The tone of these visuals. Plain [SnackbarVisuals] have no tone, so they get [ToastTone.Success]. */
fun SnackbarVisuals.toastTone(): ToastTone = (this as? Android254ToastVisuals)?.tone ?: ToastTone.Success

/**
 * Shows a toast for [message] in this host, with [tone] and an optional [actionLabel]. Use this instead of
 * `showSnackbar` so the tone reaches the toast. [durationMillis] defaults to the tone's [defaultDuration]. Suspends
 * until the toast is dismissed, times out or its action is pressed.
 */
suspend fun SnackbarHostState.showToast(
    message: String,
    tone: ToastTone = ToastTone.Success,
    actionLabel: String? = null,
    durationMillis: Long? = null,
): SnackbarResult =
    showSnackbar(
        Android254ToastVisuals(
            message = message,
            tone = tone,
            actionLabel = actionLabel,
            durationMillis = durationMillis ?: tone.defaultDuration(actionLabel != null),
        ),
    )

/**
 * Shows each snackbar in [hostState] as a [Toast] with the tone from its visuals, placed at the top (default) or the
 * bottom of the space it's given. The top placement sits 8dp below the status bar. Each toast drops in with a spring
 * and its badge pops, then it exits up and fades. Drag it up or sideways past 48dp to dismiss it, or use the TalkBack
 * "Dismiss" action. Tapping the action performs it and dismisses the toast. With reduce motion on, it only fades.
 */
@Composable
fun Android254ToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    placement: ToastPlacement = ToastPlacement.Top,
) {
    val spacing = Android254Theme.spacing
    val top = placement == ToastPlacement.Top
    Box(
        modifier
            .fillMaxWidth()
            .then(
                if (top) {
                    Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(top = spacing.space8)
                } else {
                    Modifier
                },
            ),
        contentAlignment =
            if (top) {
                Alignment.TopCenter
            } else {
                Alignment.BottomCenter
            },
    ) {
        // Render the current snackbar ourselves rather than through SnackbarHost, whose own fade and scale would
        // stack on the toast's motion. The queue and dismissal still come from hostState.
        val data = hostState.currentSnackbarData
        if (data != null) {
            key(data) { ToastMotion(data) }
        }
    }
}

/** Tracks whether a toast has started to leave, so a second dismissal does nothing. */
private class ToastExit {
    var started = false
}

/**
 * Figma's toast motion for one snackbar: the drop-in, the badge pop, the timeout, the drag and the exit. [settled]
 * starts at the resting state with no timers, for previews.
 */
@Composable
private fun ToastMotion(
    data: SnackbarData,
    settled: Boolean = false,
) {
    val visuals = data.visuals
    val tone = visuals.toastTone()
    val hasAction = visuals.actionLabel != null
    val defaultMillis = (visuals as? Android254ToastVisuals)?.durationMillis ?: tone.defaultDuration(hasAction)
    // TalkBack and other accessibility services lengthen the timeout, more when the toast has controls.
    val accessibilityManager = LocalAccessibilityManager.current
    val durationMillis =
        accessibilityManager?.calculateRecommendedTimeoutMillis(
            defaultMillis,
            containsIcons = true,
            containsText = true,
            containsControls = hasAction,
        ) ?: defaultMillis
    val motion = Android254Theme.motion
    val reduceMotion = Android254Theme.reduceMotion
    val screenMargin = Android254Theme.spacing.screenMargin
    val density = LocalDensity.current
    val travelPx = with(density) { motion.toastTravel.toPx() }
    val swipeDistancePx = with(density) { motion.swipeDismissDistance.toPx() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val exitState = remember { ToastExit() }
    // Enter progress runs 0 to 1 and may overshoot under the spring. Exit runs 0 to 1 as the toast leaves.
    val enter =
        remember {
            Animatable(
                if (settled) {
                    1f
                } else {
                    0f
                },
            )
        }
    val exit = remember { Animatable(0f) }
    val badgeScale =
        remember {
            Animatable(
                if (reduceMotion || settled) {
                    1f
                } else {
                    motion.BADGE_POP_FROM_SCALE
                },
            )
        }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    // Celebrate's confetti bursts out of the badge as it pops. Under reduce motion it's drawn at rest.
    val celebrate =
        when {
            tone != ToastTone.Celebrate -> null
            settled -> SettledCelebrateToast
            else -> rememberCelebrateToastPlayback(data)
        }

    suspend fun leave(finish: () -> Unit) {
        if (exitState.started) {
            return
        }
        exitState.started = true
        exit.animateTo(1f, toastFadeSpec())
        finish()
    }

    suspend fun snapBack() {
        if (motionSpringsOn(reduceMotion)) {
            drag.animateTo(Offset.Zero, motion.toastSpring())
        } else {
            drag.snapTo(Offset.Zero)
        }
    }

    if (!settled) {
        LaunchedEffect(data) {
            tone.haptic()?.let(haptics::performHapticFeedback)
            val enterSpec: AnimationSpec<Float> = toastEnterSpec(reduceMotion)
            launch { enter.animateTo(1f, enterSpec) }
            if (motionSpringsOn(reduceMotion)) {
                launch {
                    delay(motion.STAGGER_STEP_MILLIS.toLong())
                    badgeScale.animateTo(1f, motion.toastSpring())
                }
            }
            delay(durationMillis)
            leave { data.dismiss() }
        }
    }

    val dragModifier =
        Modifier.pointerInput(data) {
            detectDragGestures(
                onDragEnd = {
                    val offset = drag.value
                    if (abs(offset.x) > swipeDistancePx || -offset.y > swipeDistancePx) {
                        scope.launch { leave { data.dismiss() } }
                    } else {
                        scope.launch { snapBack() }
                    }
                },
                onDragCancel = { scope.launch { snapBack() } },
                onDrag = { change, amount ->
                    change.consume()
                    scope.launch {
                        // Dragging down is held at the resting place: the toast only moves up or sideways.
                        val target = Offset(drag.value.x + amount.x, (drag.value.y + amount.y).coerceAtMost(0f))
                        drag.snapTo(target)
                    }
                },
            )
        }

    val dismissLabel = stringResource(Android254Strings.ToastDismiss)

    // Announced politely, never taking focus. TalkBack users dismiss with the Dismiss action, since they can't drag.
    val accessibilityModifier =
        Modifier.semantics {
            liveRegion = LiveRegionMode.Polite
            customActions =
                listOf(
                    CustomAccessibilityAction(label = dismissLabel) {
                        scope.launch { leave { data.dismiss() } }
                        true
                    },
                )
        }

    val action = visuals.actionLabel
    ToastPill(
        message = visuals.message,
        badgeColors =
            tone.badgeColors(MaterialTheme.colorScheme, Android254Theme.extendedColors, Android254Theme.brand),
        icon = tone.icon(),
        modifier =
            Modifier
                .padding(horizontal = screenMargin)
                .graphicsLayer {
                    val exitProgress = exit.value.coerceIn(0f, 1f)
                    val enterProgress = enter.value
                    // Reduce motion removes the travel and keeps the fade.
                    val travelY =
                        if (reduceMotion) {
                            0f
                        } else {
                            (enterProgress - 1f - exit.value) * travelPx
                        }
                    translationX = drag.value.x
                    translationY = travelY + drag.value.y
                    alpha = enterProgress.coerceIn(0f, 1f) * (1f - exitProgress)
                }.then(dragModifier)
                .then(accessibilityModifier),
        actionLabel = action,
        onAction =
            if (action != null) {
                ({ scope.launch { leave { data.performAction() } } })
            } else {
                null
            },
        maxLines = 2,
        badgeModifier =
            Modifier.graphicsLayer {
                scaleX = badgeScale.value
                scaleY = badgeScale.value
            },
        celebrate = celebrate,
    )
}

/** One Toast sample for previews. */
data class ToastSample(
    val tone: ToastTone,
    val message: String,
    val actionLabel: String?,
)

class ToastPreviewProvider : PreviewParameterProvider<ToastSample> {
    override val values: Sequence<ToastSample> =
        sequenceOf(
            ToastSample(ToastTone.Success, message = DRAFT_SAVED_MESSAGE, actionLabel = null),
            ToastSample(ToastTone.Info, message = "You can rate until Friday from Events.", actionLabel = null),
            ToastSample(ToastTone.Warning, message = "This booth code has expired.", actionLabel = null),
            ToastSample(ToastTone.Error, message = "Couldn’t connect to GitHub.", actionLabel = null),
            ToastSample(ToastTone.Celebrate, message = "Connected with Amani Kimani", actionLabel = null),
            ToastSample(ToastTone.Success, message = DRAFT_SAVED_MESSAGE, actionLabel = "Undo"),
            ToastSample(
                ToastTone.Error,
                message = "That isn’t an Android254 member code. Check the code on your badge, or find them by name instead.",
                actionLabel = "Search",
            ),
            ToastSample(
                ToastTone.Warning,
                message =
                    "Your session at the Kotlin track has moved to Hall B because the original room is being " +
                        "reset for the workshop, and the booth code you scanned earlier no longer works there. " +
                        "Ask at the registration desk for a new code before you go.",
                actionLabel = null,
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun ToastPreview(
    @PreviewParameter(ToastPreviewProvider::class) sample: ToastSample,
) {
    ComponentPreviewWrapper {
        Toast(
            message = sample.message,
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

@Android254ComponentPreviews
@Composable
private fun ToastBaseOverloadPreview() {
    ComponentPreviewWrapper {
        Toast(
            message = "Saved to your schedule",
            badgeColors = ToastBadgeColors(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer),
            icon = Android254Icons.StarFilled,
            actionLabel = "View",
            onAction = {},
        )
    }
}

/** A snackbar that is already on screen, for previews. Its actions do nothing. */
private class PreviewSnackbarData(
    override val visuals: SnackbarVisuals,
) : SnackbarData {
    override fun dismiss() = Unit

    override fun performAction() = Unit
}

/** The settled toast of each tone, as the host draws it at rest. */
@Android254ComponentPreviews
@Composable
private fun ToastHostPreview(
    @PreviewParameter(ToastPreviewProvider::class) sample: ToastSample,
) {
    ComponentPreviewWrapper {
        ToastMotion(
            data = PreviewSnackbarData(Android254ToastVisuals(sample.message, sample.tone, sample.actionLabel)),
            settled = true,
        )
    }
}

/** The settled toast under reduce motion. The motion is off, so it looks the same as the static toast. */
@Android254ComponentPreviews
@Composable
private fun ToastHostReduceMotionPreview() {
    ComponentPreviewWrapper {
        CompositionLocalProvider(LocalReduceMotion provides true) {
            ToastMotion(
                data =
                    PreviewSnackbarData(
                        Android254ToastVisuals("Couldn’t connect to GitHub.", ToastTone.Error, actionLabel = "Retry"),
                    ),
                settled = true,
            )
        }
    }
}

/**
 * Buttons that send a toast per tone, plus one with an action, through [Android254ToastHost]. A reduce-motion switch
 * sets [LocalReduceMotion] for the toasts it sends, so the spring path and the fade-only path can be compared. It
 * starts from the platform setting. Meant for interactive mode: the drop-in, the badge pop, the swipe and the
 * per-tone timeouts only play when you press the buttons.
 */
@Android254ComponentPreviews
@Composable
private fun ToastHostInteractivePreview() {
    ComponentPreviewWrapper {
        val platformReduceMotion = Android254Theme.reduceMotion
        var reduceMotion by rememberSaveable { mutableStateOf(platformReduceMotion) }
        val hostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val spacing = Android254Theme.spacing
        Box(Modifier.fillMaxSize()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Reduce motion",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Switch(checked = reduceMotion, onCheckedChange = { reduceMotion = it })
                }
                CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
                        ToastTone.entries.forEach { tone ->
                            Button(
                                text = "Show ${tone.name.lowercase()}",
                                onClick = {
                                    scope.launch { hostState.showToast("${tone.name} toast", tone = tone) }
                                },
                            )
                        }
                        Button(
                            text = "Show with action",
                            onClick = {
                                scope.launch {
                                    hostState.showToast(DRAFT_SAVED_MESSAGE, ToastTone.Success, actionLabel = "Undo")
                                }
                            },
                        )
                    }
                }
            }
            CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
                Android254ToastHost(hostState = hostState, modifier = Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun ToastCelebrateActionPreview() {
    ComponentPreviewWrapper {
        Toast(
            message = "A seat opened up. You’re in!",
            tone = ToastTone.Celebrate,
            actionLabel = "View ticket",
            onAction = {},
        )
    }
}
