package ke.kotlinke.android254.core.platform.qr

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import io.github.alexzhirkevich.qrose.options.QrBrush
import io.github.alexzhirkevich.qrose.options.QrColors
import io.github.alexzhirkevich.qrose.options.QrErrorCorrectionLevel
import io.github.alexzhirkevich.qrose.options.QrOptions
import io.github.alexzhirkevich.qrose.options.solid
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import ke.kotlinke.android254.core.ui.components.TicketCard
import ke.kotlinke.android254.core.ui.components.TicketCardCompact
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import ke.kotlinke.android254.core.ui.theme.Android254Theme

/**
 * A scannable QR code for [payload], filling [modifier]'s size. It has no plate: the caller supplies the white plate
 * (`TicketCard` does), which also gives the quiet zone. Dark modules are black in both themes, so door scanners read
 * the code in Dark too. Error correction is level M.
 *
 * [contentDescription] is read by TalkBack. Say what the code is, for example "Your Android254 member code".
 *
 * The QR is drawn from a generated matrix, so it's exact at any size and needs no asset.
 */
@Composable
fun QrCode(
    payload: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val darkColor = Android254Theme.extendedColors.qrModule
    val options =
        remember(darkColor) {
            QrOptions(
                colors = QrColors(dark = QrBrush.solid(darkColor)),
                errorCorrectionLevel = QrErrorCorrectionLevel.Medium,
            )
        }
    val painter = rememberQrCodePainter(data = payload, options = options)
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

private const val MEMBER_CODE_DESCRIPTION = "Your Android254 member code"

/** A sample member code for previews. */
private class QrCodePreviewProvider : PreviewParameterProvider<String> {
    override val values: Sequence<String> = sequenceOf("A254-7XK2QP")
}

@Android254ComponentPreviews
@Composable
private fun QrCodePreview(
    @PreviewParameter(QrCodePreviewProvider::class) payload: String,
) {
    ComponentPreviewWrapper {
        QrCode(
            payload = payload,
            contentDescription = MEMBER_CODE_DESCRIPTION,
            modifier = Modifier.size(Android254Sizes.ticketQrFull),
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun QrCodeInTicketCardPreview(
    @PreviewParameter(QrCodePreviewProvider::class) payload: String,
) {
    ComponentPreviewWrapper {
        TicketCard(
            overline = "YOUR TICKET · TODAY",
            name = "Zawadi Ochieng",
            eventLine = "January Android254 & Kotlin Meetup",
            dateLine = "Sun 24 Jan, 9:30 AM",
            footer = "FREE ENTRY · GENERAL ADMISSION · #A254-0141",
            qr = {
                QrCode(
                    payload = payload,
                    contentDescription = MEMBER_CODE_DESCRIPTION,
                    modifier = Modifier.size(Android254Sizes.ticketQrFull),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun QrCodeInTicketCardCompactPreview(
    @PreviewParameter(QrCodePreviewProvider::class) payload: String,
) {
    ComponentPreviewWrapper {
        TicketCardCompact(
            overline = "YOUR TICKET · TODAY",
            name = "Zawadi Ochieng",
            detail = "Free entry · Show at the door",
            qr = {
                QrCode(
                    payload = payload,
                    contentDescription = MEMBER_CODE_DESCRIPTION,
                    modifier = Modifier.size(Android254Sizes.ticketQrCompact),
                )
            },
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
