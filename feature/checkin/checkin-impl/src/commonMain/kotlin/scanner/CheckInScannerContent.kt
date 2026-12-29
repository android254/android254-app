package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.components.colors
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInFailure
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.min

@Composable
internal fun CheckInScannerContent(
    camera: CameraPanelState,
    checkedIn: Int?,
    totalAttendees: Int?,
    isChecking: Boolean,
    failure: CheckInFailure?,
    isOffline: Boolean,
    countFailed: Boolean,
    hasTorch: Boolean,
    torchOn: Boolean,
    onBack: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnterCode: () -> Unit,
    onRetry: () -> Unit,
    onDismissFailure: () -> Unit,
    onRetryCount: () -> Unit,
    onRetryCamera: () -> Unit,
    viewfinder: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Theme(darkTheme = true) {
        val spacing = Android254Theme.spacing
        Android254Scaffold(
            modifier = modifier,
            topBar = {
                TopBar(
                    title = stringResource(Android254Strings.CheckInScannerTitle),
                    onBack = onBack,
                    navigationIcon = Android254Icons.Close,
                    navigationDescription = stringResource(Android254Strings.TopBarClose),
                )
            },
        ) { padding ->
            val hasViewfinder = (camera.isLive || camera == CameraPanelState.Failed) && failure == null
            val count: @Composable () -> Unit = { CheckedInCount(checkedIn, totalAttendees, countFailed, onRetryCount) }
            var frameBounds by remember { mutableStateOf<Rect?>(null) }
            var cameraOrigin by remember { mutableStateOf(Offset.Zero) }
            val scrim = MaterialTheme.colorScheme.scrim
            val surround = scrim.copy(alpha = Android254StateLayer.SCANNER_SURROUND_OPACITY)
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
                    .onGloballyPositioned { cameraOrigin = it.positionInRoot() }
                    .background(scrim)
                    .clipToBounds()
                    .drawWithContent {
                        drawContent()
                        if (hasViewfinder) {
                            if (camera.isLive) {
                                drawSurround(surround, frameBounds?.translate(-cameraOrigin))
                            } else {
                                drawRect(scrim)
                            }
                        }
                    },
            ) {
                if (hasViewfinder) {
                    viewfinder()
                }
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                if (isOffline) {
                    OfflineNote(Modifier.padding(start = spacing.space16, end = spacing.space16, top = spacing.space12))
                }
                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    val availableHeight = maxHeight - spacing.space16 * 2
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = spacing.space16),
                        verticalArrangement = Arrangement.spacedBy(spacing.space32, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when {
                            failure != null -> {
                                count()
                                FailureMessage(
                                    failure = failure,
                                    isOffline = isOffline,
                                    onRetry = onRetry,
                                    onDismiss = onDismissFailure,
                                    onClose = onBack,
                                )
                            }

                            camera == CameraPanelState.Unavailable -> {
                                count()
                                viewfinder()
                            }

                            camera == CameraPanelState.Off -> {
                                count()
                                CameraMessage(
                                    title = stringResource(Android254Strings.CheckInDeniedTitle),
                                    body = stringResource(Android254Strings.CheckInDeniedBody),
                                )
                            }

                            camera == CameraPanelState.Failed -> {
                                count()
                                CameraMessage(
                                    title = stringResource(Android254Strings.CheckInCameraFailedTitle),
                                    body = stringResource(Android254Strings.CheckInCameraFailedBody),
                                )
                            }

                            else -> {
                                ScanningLayout(
                                    availableHeight = availableHeight,
                                    count = count,
                                    frame = {
                                        ScannerFrame(
                                            camera = camera,
                                            modifier = Modifier.onGloballyPositioned { frameBounds = it.boundsInRoot() },
                                        )
                                    },
                                    hint = {
                                        if (!isOffline || isChecking) {
                                            ScannerHint(camera = camera, isChecking = isChecking)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                ScannerActions(
                    camera = camera.takeUnless { failure != null },
                    hasTorch = hasTorch,
                    torchOn = torchOn,
                    onToggleTorch = onToggleTorch,
                    onOpenSettings = onOpenSettings,
                    onEnterCode = onEnterCode,
                    onRetryCamera = onRetryCamera,
                )
            }
        }
    }
}

@Composable
private fun FailureMessage(
    failure: CheckInFailure,
    isOffline: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onClose: () -> Unit,
) {
    val (title, body) = failureText(failure)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StateMessage(
            type = StateMessageType.Error,
            title = stringResource(title),
            body = stringResource(body),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        when {
            failure.canRetry -> {
                Button(
                    text = stringResource(Android254Strings.CheckInScannerCountRetry),
                    onClick = onRetry,
                    enabled = !isOffline,
                )
                Button(
                    text = stringResource(Android254Strings.CheckInResultScanNext),
                    onClick = onDismiss,
                    style = ButtonStyle.Text,
                )
            }

            failure.endsCheckIn -> {
                Button(text = stringResource(Android254Strings.TopBarClose), onClick = onClose)
            }

            else -> {
                Button(text = stringResource(Android254Strings.CheckInResultScanNext), onClick = onDismiss)
            }
        }
    }
}

private fun failureText(failure: CheckInFailure): Pair<StringResource, StringResource> =
    when (failure) {
        CheckInFailure.Connection -> Android254Strings.CheckInFailedTitle to Android254Strings.CheckInFailedBody
        CheckInFailure.Server -> Android254Strings.CheckInFailedTitle to Android254Strings.CheckInFailedServerBody
        CheckInFailure.NotATicket -> Android254Strings.CheckInFailedNotATicketTitle to Android254Strings.CheckInFailedNotATicketBody
        CheckInFailure.SignedOut -> Android254Strings.CheckInFailedSignedOutTitle to Android254Strings.CheckInFailedSignedOutBody
        CheckInFailure.NotOrganiser -> Android254Strings.CheckInFailedNotOrganiserTitle to Android254Strings.CheckInFailedNotOrganiserBody
        CheckInFailure.OnlineEvent -> Android254Strings.CheckInFailedOnlineEventTitle to Android254Strings.CheckInFailedOnlineEventBody
        CheckInFailure.EventNotFound -> Android254Strings.CheckInFailedEventNotFoundTitle to Android254Strings.CheckInFailedEventNotFoundBody
    }

@Composable
private fun CheckedInCount(
    checkedIn: Int?,
    totalAttendees: Int?,
    failed: Boolean,
    onRetry: () -> Unit,
) {
    if (failed) {
        CountFailedMessage(onRetry)
        return
    }
    if (checkedIn == null || totalAttendees == null) {
        return
    }
    Column(
        Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Android254Strings.CheckInScannerCheckedIn),
            style = Android254Theme.monoTypography.overline,
            color = Android254Theme.brand.onGradient,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(Android254Strings.CheckInScannerCount, checkedIn, totalAttendees),
            style = MaterialTheme.typography.headlineSmall,
            color = Android254Theme.brand.onGradient,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CountFailedMessage(onRetry: () -> Unit) {
    Column(
        Modifier.padding(horizontal = Android254Theme.spacing.space40),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Android254Strings.CheckInScannerCountFailed),
            style = MaterialTheme.typography.bodyMedium,
            color = Android254Theme.brand.onGradient,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Button(
            text = stringResource(Android254Strings.CheckInScannerCountRetry),
            onClick = onRetry,
            style = ButtonStyle.Text,
        )
    }
}

@Composable
private fun ScanningLayout(
    availableHeight: Dp,
    count: @Composable () -> Unit,
    frame: @Composable () -> Unit,
    hint: @Composable () -> Unit,
) {
    val sizes = Android254Theme.sizes
    val gap = Android254Theme.spacing.space32
    Layout(contents = listOf(count, frame, hint)) { (countMeasurables, frameMeasurables, hintMeasurables), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val above = countMeasurables.map { it.measure(loose) }
        val below = hintMeasurables.map { it.measure(loose) }
        val gapPx = gap.roundToPx()
        val taken = (above + below).sumOf { it.height + gapPx }
        val side =
            (availableHeight.roundToPx() - taken)
                .coerceIn(sizes.scannerFrameMin.roundToPx(), sizes.scannerFrame.roundToPx())
                .coerceAtMost(constraints.maxWidth)
        val square = frameMeasurables.map { it.measure(Constraints.fixed(side, side)) }
        val placeables = above + square + below
        val height = placeables.sumOf { it.height } + gapPx * (placeables.size - 1)
        layout(constraints.maxWidth, height) {
            var y = 0
            placeables.forEach { placeable ->
                placeable.placeRelative((constraints.maxWidth - placeable.width) / 2, y)
                y += placeable.height + gapPx
            }
        }
    }
}

@Composable
private fun ScannerFrame(
    camera: CameraPanelState,
    modifier: Modifier = Modifier,
) {
    val isStarting = camera == CameraPanelState.Starting
    val primary = MaterialTheme.colorScheme.primary
    val cornerColor =
        if (isStarting) {
            primary.copy(alpha = Android254StateLayer.DISABLED_CONTENT_OPACITY)
        } else {
            primary
        }
    Box(
        modifier.scannerCorners(cornerColor),
        contentAlignment = Alignment.Center,
    ) {
        if (isStarting) {
            StartingIndicator(Modifier.size(Android254Theme.sizes.scannerIndicator))
        }
    }
}

@Composable
private fun ScannerHint(
    camera: CameraPanelState,
    isChecking: Boolean,
) {
    Text(
        text =
            stringResource(
                when {
                    isChecking -> Android254Strings.CheckInScannerChecking
                    camera == CameraPanelState.Starting -> Android254Strings.CheckInScannerStarting
                    else -> Android254Strings.CheckInScannerHint
                },
            ),
        style = MaterialTheme.typography.bodyLarge,
        color = Android254Theme.brand.onGradient,
        textAlign = TextAlign.Center,
        modifier =
            Modifier
                .padding(horizontal = Android254Theme.spacing.space40)
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private fun DrawScope.drawSurround(
    color: Color,
    frame: Rect?,
) {
    if (frame == null) {
        drawRect(color)
        return
    }
    clipRect(frame.left, frame.top, frame.right, frame.bottom, ClipOp.Difference) {
        drawRect(color)
    }
}

@Composable
private fun Modifier.scannerCorners(color: Color): Modifier {
    val sizes = Android254Theme.sizes
    return drawBehind {
        val stroke = sizes.scannerStroke.toPx()
        val arm = min(sizes.scannerCorner.toPx(), size.minDimension / 3)
        val inset = stroke / 2
        val corners =
            listOf(
                Triple(Offset(inset, inset), 1f, 1f),
                Triple(Offset(size.width - inset, inset), -1f, 1f),
                Triple(Offset(inset, size.height - inset), 1f, -1f),
                Triple(Offset(size.width - inset, size.height - inset), -1f, -1f),
            )
        corners.forEach { (corner, horizontal, vertical) ->
            val path =
                Path().apply {
                    moveTo(corner.x, corner.y + vertical * arm)
                    lineTo(corner.x, corner.y)
                    lineTo(corner.x + horizontal * arm, corner.y)
                }
            drawPath(path, color, style = Stroke(width = stroke))
        }
    }
}

@Composable
private fun StartingIndicator(modifier: Modifier) {
    val color = MaterialTheme.colorScheme.primary
    if (Android254Theme.reduceMotion) {
        CircularProgressIndicator(
            progress = { STILL_PROGRESS },
            modifier = modifier,
            color = color,
            trackColor = Color.Transparent,
        )
    } else {
        CircularProgressIndicator(modifier = modifier, color = color)
    }
}

@Composable
private fun CameraMessage(
    title: String,
    body: String,
) {
    val spacing = Android254Theme.spacing
    val white = Android254Theme.brand.onGradient
    Column(
        Modifier.padding(horizontal = spacing.space40),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(Android254Icons.NoPhotography),
            contentDescription = null,
            modifier = Modifier.size(Android254Theme.sizes.scannerIndicator),
            tint = white,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = white,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = white,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ScannerActions(
    camera: CameraPanelState?,
    hasTorch: Boolean,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnterCode: () -> Unit,
    onRetryCamera: () -> Unit,
) {
    if (camera == null) {
        return
    }
    val spacing = Android254Theme.spacing
    val hasTorchButton = camera == CameraPanelState.Ready && hasTorch
    Android254Theme(darkTheme = false) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = spacing.space40, end = spacing.space40, bottom = spacing.space24),
            verticalArrangement = Arrangement.spacedBy(spacing.space12),
        ) {
            if (camera == CameraPanelState.Off) {
                Button(
                    text = stringResource(Android254Strings.CheckInDeniedAction),
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = Android254Icons.Settings,
                )
            }
            if (camera == CameraPanelState.Failed) {
                Button(
                    text = stringResource(Android254Strings.CheckInCameraFailedAction),
                    onClick = onRetryCamera,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SideBySideOrStacked(gap = spacing.space12) {
                if (hasTorchButton) {
                    TorchButton(torchOn, onToggleTorch)
                }
                Button(
                    text = stringResource(Android254Strings.CheckInScannerEnterCode),
                    onClick = onEnterCode,
                    colors = ButtonStyle.Inverse.colors(MaterialTheme.colorScheme),
                    horizontalPadding = spacing.space12,
                    leadingIcon = Android254Icons.Edit,
                )
            }
        }
    }
}

@Composable
private fun TorchButton(
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
) {
    val style =
        if (torchOn) {
            ButtonStyle.Filled
        } else {
            ButtonStyle.Inverse
        }
    Button(
        text = stringResource(Android254Strings.CheckInScannerTorch),
        onClick = onToggleTorch,
        colors = style.colors(MaterialTheme.colorScheme),
        horizontalPadding = Android254Theme.spacing.space12,
        modifier = Modifier.semantics { toggleableState = ToggleableState(torchOn) },
        leadingIcon =
            if (torchOn) {
                Android254Icons.FlashlightOn
            } else {
                Android254Icons.FlashlightOff
            },
    )
}

@Composable
private fun SideBySideOrStacked(
    gap: Dp,
    content: @Composable () -> Unit,
) {
    Layout(content = content) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val count = measurables.size.coerceAtLeast(1)
        val share = (constraints.maxWidth - gapPx * (count - 1)) / count
        val fits = measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= share }
        val width =
            if (fits) {
                share
            } else {
                constraints.maxWidth
            }
        val placeables = measurables.map { it.measure(Constraints.fixedWidth(width)) }
        val height =
            if (fits) {
                placeables.maxOfOrNull { it.height } ?: 0
            } else {
                placeables.sumOf { it.height } + gapPx * (placeables.size - 1)
            }
        layout(constraints.maxWidth, height) {
            var offset = 0
            placeables.forEach { placeable ->
                if (fits) {
                    placeable.placeRelative(offset, 0)
                    offset += placeable.width + gapPx
                } else {
                    placeable.placeRelative(0, offset)
                    offset += placeable.height + gapPx
                }
            }
        }
    }
}

private data class ScannerSample(
    val camera: CameraPanelState,
    val isChecking: Boolean = false,
    val failure: CheckInFailure? = null,
    val isOffline: Boolean = false,
    val countFailed: Boolean = false,
    val hasTorch: Boolean = false,
    val torchOn: Boolean = false,
)

private class ScannerSampleProvider : PreviewParameterProvider<ScannerSample> {
    override val values =
        sequenceOf(
            ScannerSample(CameraPanelState.Starting),
            ScannerSample(CameraPanelState.Ready, hasTorch = true, torchOn = true),
            ScannerSample(CameraPanelState.Ready, hasTorch = true),
            ScannerSample(CameraPanelState.Ready),
            ScannerSample(CameraPanelState.Ready, isChecking = true, hasTorch = true),
            ScannerSample(CameraPanelState.Off),
            ScannerSample(CameraPanelState.Failed),
            ScannerSample(CameraPanelState.Unavailable),
            ScannerSample(CameraPanelState.Ready, countFailed = true),
            ScannerSample(CameraPanelState.Failed, countFailed = true),
            ScannerSample(CameraPanelState.Ready, isOffline = true, hasTorch = true),
            ScannerSample(CameraPanelState.Off, isOffline = true),
            ScannerSample(CameraPanelState.Ready, failure = CheckInFailure.Connection, isOffline = true),
        ) + CheckInFailure.entries.map { ScannerSample(CameraPanelState.Ready, failure = it) }
}

@Android254ScreenPreviews
@Composable
private fun CheckInScannerContentPreview(
    @PreviewParameter(ScannerSampleProvider::class) sample: ScannerSample,
) {
    ScreenPreviewWrapper {
        CheckInScannerContent(
            camera = sample.camera,
            checkedIn = 12.takeUnless { sample.countFailed },
            totalAttendees = 141,
            isChecking = sample.isChecking,
            failure = sample.failure,
            isOffline = sample.isOffline,
            countFailed = sample.countFailed,
            hasTorch = sample.hasTorch,
            torchOn = sample.torchOn,
            onBack = {},
            onToggleTorch = {},
            onOpenSettings = {},
            onEnterCode = {},
            onRetry = {},
            onDismissFailure = {},
            onRetryCount = {},
            onRetryCamera = {},
            viewfinder = {
                if (sample.camera == CameraPanelState.Unavailable) {
                    StateMessage(
                        type = StateMessageType.Offline,
                        title = "Scanning isn't available on iOS yet",
                        body = "Open Android254 on Android to scan a code.",
                    )
                }
            },
        )
    }
}

@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 360)
@Preview(name = "Landscape 200%", showBackground = true, widthDp = 800, heightDp = 360, fontScale = 2f)
@Composable
private fun CheckInScannerContentShortPreview() {
    ScreenPreviewWrapper {
        CheckInScannerContent(
            camera = CameraPanelState.Ready,
            checkedIn = 12,
            totalAttendees = 141,
            isChecking = false,
            failure = null,
            isOffline = false,
            countFailed = false,
            hasTorch = true,
            torchOn = false,
            onBack = {},
            onToggleTorch = {},
            onOpenSettings = {},
            onEnterCode = {},
            onRetry = {},
            onDismissFailure = {},
            onRetryCount = {},
            onRetryCamera = {},
            viewfinder = {},
        )
    }
}

private const val STILL_PROGRESS = 0.75f
