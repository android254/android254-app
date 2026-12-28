package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

sealed interface OrganiserCheckInCardState {
    data class BeforeDoors(
        val opensAt: String,
        val expected: Int,
    ) : OrganiserCheckInCardState

    data class Open(
        val checkedIn: Int?,
        val total: Int,
        val countFailed: Boolean = false,
    ) : OrganiserCheckInCardState

    data class Closed(
        val checkedIn: Int?,
        val total: Int,
        val countFailed: Boolean = false,
    ) : OrganiserCheckInCardState
}

@Composable
fun OrganiserCheckInCard(
    state: OrganiserCheckInCardState,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    val shapes = Android254Theme.shapes
    val colorScheme = MaterialTheme.colorScheme
    val title =
        when (state) {
            is OrganiserCheckInCardState.BeforeDoors -> stringResource(Android254Strings.OrganiserCheckInOpensAt, state.opensAt)
            is OrganiserCheckInCardState.Open -> stringResource(Android254Strings.OrganiserCheckInOpen)
            is OrganiserCheckInCardState.Closed -> stringResource(Android254Strings.OrganiserCheckInClosed)
        }
    val body =
        when (state) {
            is OrganiserCheckInCardState.BeforeDoors -> stringResource(Android254Strings.OrganiserCheckInExpected, state.expected)
            is OrganiserCheckInCardState.Open -> countLine(state.checkedIn, state.total, state.countFailed)
            is OrganiserCheckInCardState.Closed -> countLine(state.checkedIn, state.total, state.countFailed)
        }
    val progress =
        when (state) {
            is OrganiserCheckInCardState.BeforeDoors -> null
            is OrganiserCheckInCardState.Open -> state.checkedIn?.let { fractionOf(it, state.total) }
            is OrganiserCheckInCardState.Closed -> state.checkedIn?.let { fractionOf(it, state.total) }
        }
    val showButton = state !is OrganiserCheckInCardState.Closed
    Column(
        modifier
            .widthIn(max = sizes.cardMaxWidth)
            .background(Android254Theme.extendedColors.checkInCardContainer, shapes.card)
            .border(sizes.outlineBorder, colorScheme.outlineVariant, shapes.card)
            .padding(spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.stackGap),
        ) {
            Box(
                Modifier
                    .size(sizes.iconContainer)
                    .clip(MaterialTheme.shapes.medium)
                    .background(colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(Android254Icons.QrCodeScanner),
                    contentDescription = null,
                    modifier = Modifier.size(sizes.iconMd),
                    tint = colorScheme.onPrimary,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Android254Strings.OrganiserCheckInOverline),
                    style = Android254Theme.monoTypography.overline,
                    color = colorScheme.onPrimaryContainer,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onPrimaryContainer,
                )
            }
        }
        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onPrimaryContainer,
            )
        }
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(sizes.stepProgressHeight)
                        .clip(shapes.pill),
                color = colorScheme.primary,
                trackColor = colorScheme.surface,
                gapSize = Dp.Hairline,
                drawStopIndicator = {},
            )
        }
        if (showButton) {
            Button(
                text = stringResource(Android254Strings.OrganiserCheckInOpenScanner),
                onClick = onOpenScanner,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = Android254Icons.QrCodeScanner,
            )
        }
    }
}

@Composable
private fun countLine(
    checkedIn: Int?,
    total: Int,
    failed: Boolean,
): String? =
    when {
        checkedIn != null -> stringResource(Android254Strings.OrganiserCheckInProgress, checkedIn, total)
        failed -> stringResource(Android254Strings.OrganiserCheckInCountFailed)
        else -> null
    }

private fun fractionOf(
    checkedIn: Int,
    total: Int,
): Float =
    if (total <= 0) {
        0f
    } else {
        (checkedIn.toFloat() / total).coerceIn(0f, 1f)
    }

class OrganiserCheckInCardPreviewProvider : PreviewParameterProvider<OrganiserCheckInCardState> {
    override val values: Sequence<OrganiserCheckInCardState> =
        sequenceOf(
            OrganiserCheckInCardState.BeforeDoors(opensAt = "9:15 AM", expected = 141),
            OrganiserCheckInCardState.Open(checkedIn = 12, total = 141),
            OrganiserCheckInCardState.Open(checkedIn = null, total = 141),
            OrganiserCheckInCardState.Open(checkedIn = null, total = 141, countFailed = true),
            OrganiserCheckInCardState.Closed(checkedIn = 128, total = 141),
        )
}

@Android254ComponentPreviews
@Composable
private fun OrganiserCheckInCardPreview(
    @PreviewParameter(OrganiserCheckInCardPreviewProvider::class) state: OrganiserCheckInCardState,
) {
    ComponentPreviewWrapper {
        OrganiserCheckInCard(state = state, onOpenScanner = {}, modifier = Modifier.fillMaxWidth())
    }
}
