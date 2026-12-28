package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.diameter
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.MotionSpeed
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInFailure
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInOutcome
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

internal sealed interface CheckInPanelContent {
    data class Count(
        val checkedIn: Int?,
        val total: Int?,
        val failed: Boolean,
    ) : CheckInPanelContent

    data class Result(
        val outcome: CheckInOutcome,
        val typedCode: String? = null,
    ) : CheckInPanelContent

    data class NotChecked(
        val failure: CheckInFailure,
    ) : CheckInPanelContent
}

internal enum class CheckInPanelSize(
    val minHeight: Dp,
) {
    Compact(92.dp),
    Sheet(124.dp),
    Regular(152.dp),
}

@Composable
internal fun CheckInPanel(
    content: CheckInPanelContent,
    size: CheckInPanelSize,
    modifier: Modifier = Modifier,
    animatesIn: Boolean = false,
    onRetryCount: () -> Unit = {},
) {
    var shown by remember { mutableStateOf(content.takeUnless { animatesIn }) }
    LaunchedEffect(content) { shown = content }
    val containerSpec = Android254Theme.motion.effects<Color>(MotionSpeed.Slow)
    val container by animateColorAsState(panelColors(shown ?: content).container, containerSpec)
    val fadeInSpec = Android254Theme.motion.effects<Float>(MotionSpeed.Slow)
    val fadeOutSpec = Android254Theme.motion.effects<Float>(MotionSpeed.Fast)
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, MAX_HEIGHT_SCALE)
    val shape = Android254Theme.shapes.card
    Box(
        modifier
            .fillMaxWidth()
            .background(container, shape)
            .heightIn(min = size.minHeight * fontScale)
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = shown,
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = { fadeIn(fadeInSpec) togetherWith fadeOut(fadeOutSpec) using null },
            contentAlignment = Alignment.Center,
            contentKey = { target ->
                when (target) {
                    is CheckInPanelContent.Count -> CheckInPanelContent.Count::class
                    else -> target
                }
            },
        ) { target ->
            when (target) {
                is CheckInPanelContent.Count -> CountPanel(target, size, onRetryCount)
                is CheckInPanelContent.Result -> OutcomePanel(target, size)
                is CheckInPanelContent.NotChecked -> NotCheckedPanel(target, size)
                null -> Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CountPanel(
    count: CheckInPanelContent.Count,
    size: CheckInPanelSize,
    onRetry: () -> Unit,
) {
    val spacing = Android254Theme.spacing
    val colorScheme = MaterialTheme.colorScheme
    val isCompact = size == CheckInPanelSize.Compact
    Column(
        Modifier.fillMaxWidth().padding(horizontal = spacing.space20, vertical = spacing.space4),
        verticalArrangement =
            Arrangement.spacedBy(
                if (isCompact) {
                    spacing.space2
                } else {
                    spacing.space8
                },
            ),
    ) {
        if (count.failed) {
            CountFailedRow(onRetry)
            return@Column
        }
        Text(
            text = stringResource(Android254Strings.CheckInScannerCheckedIn),
            style = Android254Theme.monoTypography.overline,
            color = colorScheme.onSurfaceVariant,
        )
        if (count.checkedIn != null && count.total != null) {
            val numberStyle =
                if (isCompact) {
                    MaterialTheme.typography.headlineLarge
                } else {
                    MaterialTheme.typography.displayMedium
                }
            val line = stringResource(Android254Strings.CheckInScannerCount, count.checkedIn, count.total)
            val number = count.checkedIn.toString()
            val numberStart = line.indexOf(number).coerceAtLeast(0)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text =
                        buildAnnotatedString {
                            append(line)
                            addStyle(SpanStyle(color = colorScheme.onSurface, fontSize = numberStyle.fontSize), numberStart, numberStart + number.length)
                        },
                    style = MaterialTheme.typography.titleLarge.copy(lineHeight = numberStyle.lineHeight),
                    color = colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(Android254Strings.CheckInPanelStillToArrive, (count.total - count.checkedIn).coerceAtLeast(0)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = spacing.space8),
                )
            }
            CountProgress(count.checkedIn, count.total)
        }
    }
}

@Composable
private fun CountFailedRow(onRetry: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(Android254Strings.CheckInScannerCountFailed),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Button(
            text = stringResource(Android254Strings.CheckInScannerCountRetry),
            onClick = onRetry,
            style = ButtonStyle.Text,
        )
    }
}

@Composable
private fun CountProgress(
    checkedIn: Int,
    total: Int,
) {
    val colorScheme = MaterialTheme.colorScheme
    val progress =
        if (total <= 0) {
            0f
        } else {
            (checkedIn.toFloat() / total).coerceIn(0f, 1f)
        }
    LinearProgressIndicator(
        progress = { progress },
        modifier =
            Modifier
                .fillMaxWidth()
                .height(Android254Theme.sizes.stepProgressHeight)
                .clip(Android254Theme.shapes.pill)
                .clearAndSetSemantics {},
        color = colorScheme.primary,
        trackColor = colorScheme.outlineVariant,
        gapSize = Dp.Hairline,
        drawStopIndicator = {},
    )
}

@Composable
private fun AnimatedVisibilityScope.OutcomePanel(
    result: CheckInPanelContent.Result,
    size: CheckInPanelSize,
) {
    val outcome = result.outcome
    val colors = panelColors(result)
    when (outcome) {
        is CheckInOutcome.CheckedIn -> {
            PanelRow(
                chip = stringResource(Android254Strings.CheckInResultCheckedInChip, outcome.checkedInAt.formatEatClockTime()),
                headline = outcome.attendeeName,
                body = outcome.entryType?.let { stringResource(entryTypeLabel(it)) },
                colors = colors,
                size = size,
            ) { PersonMark(outcome.attendeeName, outcome.attendeeAvatarUrl, Android254Icons.Check, colors, size) }
        }

        is CheckInOutcome.AlreadyCheckedIn -> {
            PanelRow(
                chip = stringResource(Android254Strings.CheckInResultAlreadyChip, outcome.firstCheckedInAt.formatEatClockTime()),
                headline = outcome.attendeeName,
                body = stringResource(Android254Strings.CheckInResultAlreadyBody),
                colors = colors,
                size = size,
            ) { PersonMark(outcome.attendeeName, outcome.attendeeAvatarUrl, Android254Icons.Schedule, colors, size) }
        }

        CheckInOutcome.NotOnList -> {
            val isTyped = result.typedCode != null
            PanelRow(
                chip = result.typedCode ?: stringResource(Android254Strings.CheckInResultNotOnListChip),
                headline =
                    stringResource(
                        if (isTyped) {
                            Android254Strings.CheckInPanelNotOnList
                        } else {
                            Android254Strings.CheckInResultNotOnListName
                        },
                    ),
                body =
                    stringResource(
                        if (isTyped) {
                            Android254Strings.CheckInManualCodeRetype
                        } else {
                            Android254Strings.CheckInResultNotOnListBody
                        },
                    ),
                colors = colors,
                size = size,
            ) { IconMark(Android254Icons.Close, colors, size) }
        }
    }
}

@Composable
private fun AnimatedVisibilityScope.NotCheckedPanel(
    content: CheckInPanelContent.NotChecked,
    size: CheckInPanelSize,
) {
    val colors = panelColors(content)
    val (chip, icon) =
        if (content.failure == CheckInFailure.Server) {
            Android254Strings.CheckInPanelFailedServerChip to Android254Icons.Warning
        } else {
            Android254Strings.CheckInPanelFailedChip to Android254Icons.Wifi
        }
    PanelRow(
        chip = stringResource(chip),
        headline = stringResource(Android254Strings.CheckInFailedTitle),
        body = stringResource(Android254Strings.CheckInPanelFailedBody),
        colors = colors,
        size = size,
    ) { IconMark(icon, colors, size) }
}

@Composable
private fun AnimatedVisibilityScope.PanelRow(
    chip: String,
    headline: String,
    body: String?,
    colors: PanelColors,
    size: CheckInPanelSize,
    mark: @Composable () -> Unit,
) {
    val spacing = Android254Theme.spacing
    val typography = MaterialTheme.typography
    val isCompact = size == CheckInPanelSize.Compact
    val rise = with(LocalDensity.current) { spacing.space12.roundToPx() }
    val pop =
        if (Android254Theme.reduceMotion) {
            EnterTransition.None
        } else {
            scaleIn(Android254Theme.motion.toastSpring(), Android254Theme.motion.BADGE_POP_FROM_SCALE)
        }
    val (headlineStyle, gap, inset) =
        if (isCompact) {
            Triple(typography.titleMedium, Dp.Hairline, spacing.space2)
        } else {
            Triple(typography.headlineSmall, spacing.space2, spacing.space12)
        }
    val riseSpec = Android254Theme.motion.spatial<IntOffset>(MotionSpeed.Default)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(
                horizontal = spacing.space16,
                vertical = inset,
            ).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(spacing.space16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.animateEnterExit(enter = pop, exit = ExitTransition.None)) { mark() }
        Column(
            Modifier
                .weight(1f)
                .animateEnterExit(enter = slideInVertically(riseSpec) { rise }, exit = ExitTransition.None),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            Text(text = chip, style = typography.labelMedium, color = colors.content)
            Text(text = headline, style = headlineStyle, color = colors.content)
            body?.let { Text(text = it, style = typography.bodySmall, color = colors.content) }
        }
    }
}

@Composable
private fun PersonMark(
    name: String,
    avatarUrl: String?,
    badge: DrawableResource,
    colors: PanelColors,
    size: CheckInPanelSize,
) {
    Box(Modifier.clearAndSetSemantics {}) {
        Avatar(name = name, size = markSize(size), model = avatarUrl)
        Icon(
            painter = painterResource(badge),
            contentDescription = null,
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(BADGE_OVERHANG, BADGE_OVERHANG)
                    .size(BADGE_SIZE)
                    .clip(CircleShape)
                    .background(colors.badge)
                    .border(BADGE_BORDER, colors.container, CircleShape)
                    .padding(BADGE_BORDER + Android254Theme.spacing.space2),
            tint = colors.onBadge,
        )
    }
}

@Composable
private fun IconMark(
    icon: DrawableResource,
    colors: PanelColors,
    size: CheckInPanelSize,
) {
    Box(
        Modifier
            .size(markSize(size).diameter())
            .clip(CircleShape)
            .background(colors.badge),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(MARK_ICON_SIZE),
            tint = colors.onBadge,
        )
    }
}

private fun markSize(size: CheckInPanelSize): AvatarSize =
    when (size) {
        CheckInPanelSize.Compact -> AvatarSize.LG
        CheckInPanelSize.Sheet, CheckInPanelSize.Regular -> AvatarSize.XL
    }

private data class PanelColors(
    val container: Color,
    val content: Color,
    val badge: Color,
    val onBadge: Color,
)

@Composable
private fun panelColors(content: CheckInPanelContent): PanelColors {
    val scheme = MaterialTheme.colorScheme
    val extended = Android254Theme.extendedColors
    return when (content) {
        is CheckInPanelContent.Count -> {
            PanelColors(scheme.surfaceContainer, scheme.onSurface, scheme.primary, scheme.onPrimary)
        }

        is CheckInPanelContent.NotChecked -> {
            PanelColors(scheme.surfaceContainerHighest, scheme.onSurface, scheme.onSurfaceVariant, scheme.surfaceContainer)
        }

        is CheckInPanelContent.Result -> {
            when (content.outcome) {
                is CheckInOutcome.CheckedIn -> {
                    PanelColors(extended.successContainer, extended.onSuccessContainer, extended.success, extended.onSuccess)
                }

                is CheckInOutcome.AlreadyCheckedIn -> {
                    PanelColors(extended.warningContainer, extended.onWarningContainer, extended.warning, extended.onWarning)
                }

                CheckInOutcome.NotOnList -> {
                    PanelColors(scheme.errorContainer, scheme.onErrorContainer, scheme.error, scheme.onError)
                }
            }
        }
    }
}

private fun entryTypeLabel(entryType: EntryType): StringResource =
    when (entryType) {
        EntryType.General -> Android254Strings.TicketEntryGeneral
        EntryType.Speaker -> Android254Strings.TicketEntrySpeaker
        EntryType.Organiser -> Android254Strings.TicketEntryOrganiser
        EntryType.Sponsor -> Android254Strings.TicketEntrySponsor
        EntryType.Volunteer -> Android254Strings.TicketEntryVolunteer
    }

private class CheckInPanelProvider : PreviewParameterProvider<CheckInPanelContent> {
    private val at = Instant.parse("2026-12-15T06:21:00Z")

    override val values =
        sequenceOf(
            CheckInPanelContent.Count(checkedIn = 12, total = 90, failed = false),
            CheckInPanelContent.Count(checkedIn = null, total = null, failed = true),
            CheckInPanelContent.Result(CheckInOutcome.CheckedIn("Njeri Mwangi", EntryType.General, at)),
            CheckInPanelContent.Result(CheckInOutcome.CheckedIn("Wanjiru Nyambura Kamau-Otieno", EntryType.Speaker, at)),
            CheckInPanelContent.Result(CheckInOutcome.AlreadyCheckedIn("Njeri Mwangi", at)),
            CheckInPanelContent.Result(CheckInOutcome.NotOnList, typedCode = "ZZ99ZZ"),
            CheckInPanelContent.NotChecked(CheckInFailure.Connection),
            CheckInPanelContent.NotChecked(CheckInFailure.Server),
        )
}

@Android254ComponentPreviews
@Composable
private fun CheckInPanelPreview(
    @PreviewParameter(CheckInPanelProvider::class) content: CheckInPanelContent,
) {
    ComponentPreviewWrapper {
        Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            CheckInPanel(content, CheckInPanelSize.Regular)
            CheckInPanel(content, CheckInPanelSize.Compact)
        }
    }
}

private const val MAX_HEIGHT_SCALE = 1.5f
private val BADGE_SIZE = 26.dp
private val BADGE_BORDER = 3.dp
private val BADGE_OVERHANG = 5.dp
private val MARK_ICON_SIZE = 32.dp
