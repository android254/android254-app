package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource

/**
 * The compact ticket row on Home for event day: a white QR plate, a mono [overline], the [name], a [detail] line and
 * a chevron. The whole row is one button (tap opens the Ticket screen), with the pressed state and the shared focus
 * ring.
 *
 * [qr] is the caller's. It's laid out at 64dp on a white plate that stays white in Dark, so door scanners can read it.
 * Give the QR a contentDescription such as "Your Android254 member code". The row merges its descendants, so that
 * description joins the row's TalkBack label.
 */
@Composable
fun TicketCardCompact(
    overline: String,
    name: String,
    detail: String,
    qr: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val colorScheme = MaterialTheme.colorScheme
    Android254Card(modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space16),
        ) {
            QrPlate(
                size = Android254Theme.sizes.ticketQrCompact,
                padding = Android254Theme.sizes.ticketQrPlateCompact,
                shape = MaterialTheme.shapes.medium,
                qr = qr,
            )
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.space2),
            ) {
                Text(
                    text = overline,
                    style = Android254Theme.monoTypography.overline,
                    color = colorScheme.primary,
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(Android254Icons.ChevronRight),
                contentDescription = null,
                modifier = Modifier.size(Android254Sizes.iconLg),
                tint = colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The full ticket on the Ticket screen: a mono [overline], a large white QR plate with the [qr] code, the [name], the
 * [detail] line under it, and a mono [footer] line. Everything is centred. The card isn't a click target.
 *
 * [qr] is the caller's. It's laid out at 216dp on a white plate that stays white in Dark, so door scanners can read it.
 * Give the QR a contentDescription such as "Your Android254 member code", since it's its own TalkBack node here.
 * Pass `Modifier.fillMaxWidth()` for a full-width ticket. [badge] sits between the overline and the QR, usually a
 * [StatusBadge] saying the holder is checked in.
 */
@Composable
fun TicketCard(
    overline: String,
    name: String,
    detail: String,
    footer: String,
    qr: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    badge: (@Composable () -> Unit)? = null,
) {
    val spacing = Android254Theme.spacing
    val colorScheme = MaterialTheme.colorScheme
    Android254Card(modifier) {
        // The card pads by cardPadding (16dp). The ticket needs 24dp, so this adds 8dp more.
        Column(
            Modifier.fillMaxWidth().padding(spacing.space8),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
        ) {
            Text(
                text = overline,
                style = Android254Theme.monoTypography.overline,
                color = colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            badge?.invoke()
            QrPlate(
                size = Android254Theme.sizes.ticketQrFull,
                padding = Android254Theme.sizes.ticketQrPlateFull,
                shape = Android254Theme.shapes.tile,
                qr = qr,
            )
            Text(
                text = name,
                style = MaterialTheme.typography.headlineSmall,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                text = footer,
                style = Android254Theme.monoTypography.meta,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** The white plate behind a QR code. The QR is laid out at [size] inside [padding], clipped to [shape]. */
@Composable
private fun QrPlate(
    size: Dp,
    padding: Dp,
    shape: Shape,
    qr: @Composable () -> Unit,
) {
    Box(
        Modifier
            .clip(shape)
            .background(Android254Theme.extendedColors.qrPlate)
            .padding(padding),
    ) {
        Box(Modifier.size(size)) {
            qr()
        }
    }
}

/** A grey placeholder box in place of the real QR, which the app renders at runtime. */
@Composable
private fun QrPlaceholder(size: Dp) {
    Box(
        Modifier
            .size(size)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
    )
}

private const val PREVIEW_OVERLINE = "YOUR TICKET · TODAY"
private const val PREVIEW_NAME = "Zawadi Ochieng"

@Android254ComponentPreviews
@Composable
private fun TicketCardCompactPreview() {
    ComponentPreviewWrapper {
        TicketCardCompact(
            overline = PREVIEW_OVERLINE,
            name = PREVIEW_NAME,
            detail = "Free entry · Show at the door",
            qr = { QrPlaceholder(Android254Theme.sizes.ticketQrCompact) },
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun TicketCardPreview() {
    ComponentPreviewWrapper {
        TicketCard(
            overline = PREVIEW_OVERLINE,
            name = PREVIEW_NAME,
            detail = "January Android254 & Kotlin Meetup · Sun 24 Jan, 9:30 AM",
            footer = "FREE ENTRY · GENERAL ADMISSION · #A254-0141",
            qr = { QrPlaceholder(Android254Theme.sizes.ticketQrFull) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun TicketCardCheckedInPreview() {
    ComponentPreviewWrapper {
        TicketCard(
            overline = PREVIEW_OVERLINE,
            name = PREVIEW_NAME,
            detail = "January Android254 & Kotlin Meetup · Sun 24 Jan, 9:30 AM",
            footer = "FREE ENTRY · GENERAL ADMISSION · #A254-0141",
            qr = { QrPlaceholder(Android254Theme.sizes.ticketQrFull) },
            modifier = Modifier.fillMaxWidth(),
            badge = {
                StatusBadge(
                    label = "Checked in · 9:41 AM",
                    tone = StatusBadgeTone.Success,
                    showIcon = true,
                    maxLines = Int.MAX_VALUE,
                )
            },
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun TicketCardShortFooterPreview() {
    ComponentPreviewWrapper {
        TicketCard(
            overline = PREVIEW_OVERLINE,
            name = PREVIEW_NAME,
            detail = "Android254 Meetup · Sun 24 Jan, 9:30 AM",
            footer = "FREE ENTRY",
            qr = { QrPlaceholder(Android254Theme.sizes.ticketQrFull) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
