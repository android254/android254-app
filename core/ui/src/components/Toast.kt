package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254ShapeTokens
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.ExtendedColors
import ke.kotlinke.android254.core.ui.theme.elevation

/** The tones of a Toast, from Figma's Toast component (node 289:1199). */
enum class ToastTone { Success, Info, Warning, Error, Celebrate }

/** The badge's container colour and the colour its icon is tinted with. */
@Immutable
data class ToastBadgeColors(val container: Color, val content: Color)

/**
 * Figma's badge colours for each tone, from theme colour roles. Success uses the extended success role, Info uses
 * primary, Warning uses the extended warning role and Error uses error. Celebrate's badge is bare (transparent),
 * with an inversePrimary icon, until its Celebrate visuals land.
 */
fun ToastTone.badgeColors(colorScheme: ColorScheme, extendedColors: ExtendedColors): ToastBadgeColors = when (this) {
    ToastTone.Success -> ToastBadgeColors(extendedColors.success, extendedColors.onSuccess)
    ToastTone.Info -> ToastBadgeColors(colorScheme.primary, colorScheme.onPrimary)
    ToastTone.Warning -> ToastBadgeColors(extendedColors.warning, extendedColors.onWarning)
    ToastTone.Error -> ToastBadgeColors(colorScheme.error, colorScheme.onError)
    ToastTone.Celebrate -> ToastBadgeColors(Color.Transparent, colorScheme.inversePrimary)
}

/**
 * The tone's icon. Error uses Clear, since Material's core set has no error glyph (as InlineNote does).
 * Celebrate uses Star, a plain icon in place of Figma's confetti medallion.
 */
fun ToastTone.icon(): ImageVector = when (this) {
    ToastTone.Success -> Icons.Filled.CheckCircle
    ToastTone.Info -> Icons.Filled.Info
    ToastTone.Warning -> Icons.Filled.Warning
    ToastTone.Error -> Icons.Filled.Clear
    ToastTone.Celebrate -> Icons.Filled.Star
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
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    maxLines: Int = 2,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    val shape = Android254Theme.shapes.toast
    val colors = MaterialTheme.colorScheme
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
        Box(
            Modifier
                .size(sizes.iconContainer)
                .background(badgeColors.container, Android254ShapeTokens.pill),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(sizes.iconLg),
                    tint = badgeColors.content,
                )
            }
        }
        Text(
            text = message,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inverseOnSurface,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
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
}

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
    Toast(
        message = message,
        badgeColors = tone.badgeColors(MaterialTheme.colorScheme, Android254Theme.extendedColors),
        icon = tone.icon(),
        modifier = modifier,
        actionLabel = actionLabel,
        onAction = onAction,
        maxLines = maxLines,
    )
}

/**
 * Snackbar visuals that carry a [ToastTone] to [Android254ToastHost]. Send them with [showToast], which builds them.
 * Per-tone durations and Figma's toast motion are not part of this yet, so [duration] is the only timing.
 */
class Android254ToastVisuals(
    override val message: String,
    val tone: ToastTone = ToastTone.Success,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
) : SnackbarVisuals

/** The tone of these visuals. Plain [SnackbarVisuals] have no tone, so they get [ToastTone.Success]. */
fun SnackbarVisuals.toastTone(): ToastTone = (this as? Android254ToastVisuals)?.tone ?: ToastTone.Success

/**
 * Shows a toast for [message] in this host, with [tone] and an optional [actionLabel]. Use this instead of
 * `showSnackbar` so the tone reaches the toast. Suspends until the toast is dismissed or its action is pressed.
 */
suspend fun SnackbarHostState.showToast(
    message: String,
    tone: ToastTone = ToastTone.Success,
    actionLabel: String? = null,
    duration: SnackbarDuration = SnackbarDuration.Short,
): SnackbarResult = showSnackbar(
    Android254ToastVisuals(message = message, tone = tone, actionLabel = actionLabel, duration = duration),
)

/**
 * Shows each snackbar in [hostState] as a [Toast] with the tone from its visuals. Uses SnackbarHost's default
 * placement and motion. Tapping the action performs it and dismisses the toast.
 */
@Composable
fun Android254ToastHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    val screenMargin = Android254Theme.spacing.screenMargin
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        val visuals = data.visuals
        Toast(
            message = visuals.message,
            modifier = Modifier.padding(horizontal = screenMargin),
            tone = visuals.toastTone(),
            actionLabel = visuals.actionLabel,
            onAction = if (visuals.actionLabel != null) ({ data.performAction() }) else null,
        )
    }
}

/** One Toast sample for previews. */
data class ToastSample(
    val tone: ToastTone,
    val message: String,
    val actionLabel: String?,
)

class ToastPreviewProvider : PreviewParameterProvider<ToastSample> {
    override val values: Sequence<ToastSample> = sequenceOf(
        ToastSample(ToastTone.Success, message = "Draft saved", actionLabel = null),
        ToastSample(ToastTone.Info, message = "You can rate until Friday from Events.", actionLabel = null),
        ToastSample(ToastTone.Warning, message = "This booth code has expired.", actionLabel = null),
        ToastSample(ToastTone.Error, message = "Couldn’t connect to GitHub.", actionLabel = null),
        ToastSample(ToastTone.Celebrate, message = "Connected with Amani Kimani", actionLabel = null),
        ToastSample(ToastTone.Success, message = "Draft saved", actionLabel = "Undo"),
        ToastSample(
            ToastTone.Error,
            message = "That isn’t an Android254 member code. Check the code on your badge, or find them by name instead.",
            actionLabel = "Search",
        ),
        ToastSample(
            ToastTone.Warning,
            message = "Your session at the Kotlin track has moved to Hall B because the original room is being " +
                "reset for the workshop, and the booth code you scanned earlier no longer works there. " +
                "Ask at the registration desk for a new code before you go.",
            actionLabel = null,
        ),
    )
}

@Android254ComponentPreviews
@Composable
private fun ToastPreview(@PreviewParameter(ToastPreviewProvider::class) sample: ToastSample) {
    ComponentPreviewWrapper {
        Toast(
            message = sample.message,
            tone = sample.tone,
            actionLabel = sample.actionLabel,
            onAction = if (sample.actionLabel != null) ({}) else null,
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
            icon = Icons.Filled.Star,
            actionLabel = "View",
            onAction = {},
        )
    }
}
