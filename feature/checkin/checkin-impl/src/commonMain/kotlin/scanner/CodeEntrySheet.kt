package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.platform.appearance.ResizeForKeyboard
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.ManualCodeField
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInFailure
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInOutcome
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerEvent
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerUiState
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.ManualEntryMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Instant

@Composable
internal fun CodeEntrySheet(
    state: CheckInScannerUiState,
    onEvent: (CheckInScannerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOpen = state.isManualEntryOpen
    val lastOpen = remember { LastOpenState(state) }
    if (isOpen) {
        lastOpen.state = state
        ResizeForKeyboard()
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            onBackCompleted = { onEvent(CheckInScannerEvent.ManualEntryDismissed) },
        )
    }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(isOpen) {
        if (!isOpen) {
            focusManager.clearFocus()
        }
    }
    val slide = sheetSpec<IntOffset>()
    val fade = Android254Theme.motion.effects<Float>()
    AnimatedVisibility(
        visible = isOpen,
        modifier = modifier,
        enter = fadeIn(fade),
        exit = fadeOut(sheetSpec()),
    ) {
        GrowingSheet(
            state = lastOpen.state,
            isOpen = isOpen,
            onEvent = onEvent,
            sheetModifier = Modifier.animateEnterExit(slideInVertically(slide) { it }, slideOutVertically(slide) { it }),
        )
    }
}

private class LastOpenState(
    var state: CheckInScannerUiState,
)

@Composable
private fun GrowingSheet(
    state: CheckInScannerUiState,
    isOpen: Boolean,
    onEvent: (CheckInScannerEvent) -> Unit,
    sheetModifier: Modifier = Modifier,
) {
    val isFull = state.manualEntry == ManualEntryMode.Full
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val (targetGrowth, targetContainer) =
        if (isFull) {
            1f to colorScheme.surface
        } else {
            0f to colorScheme.surfaceContainerLow
        }
    val grown by animateFloatAsState(targetGrowth, sheetSpec())
    val container by animateColorAsState(targetContainer, sheetSpec())
    var drag by remember { mutableFloatStateOf(0f) }
    val settle = sheetSpec<Float>()
    var settling by remember { mutableStateOf<Job?>(null) }
    val paneTitle = stringResource(Android254Strings.CheckInScannerEnterCode)
    val statusBar = WindowInsets.statusBars.getTop(density)
    LaunchedEffect(isOpen) {
        if (isOpen) {
            drag = 0f
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val panelSize =
            if (maxHeight < COMPACT_BELOW) {
                CheckInPanelSize.Compact
            } else {
                CheckInPanelSize.Regular
            }
        val pinsPanel = maxHeight >= PIN_PANEL_FROM * density.fontScale
        Scrim(onDismiss = { onEvent(CheckInScannerEvent.ManualEntryDismissed) })
        Box(
            sheetModifier
                .align(Alignment.BottomCenter)
                .offset { IntOffset(0, drag.coerceAtLeast(0f).roundToInt()) }
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = SHEET_CORNER * (1f - grown), topEnd = SHEET_CORNER * (1f - grown)))
                .background(container)
                .semantics {
                    this.paneTitle = paneTitle
                    isTraversalGroup = true
                }.pointerInput(Unit) {}
                .draggable(
                    state = rememberDraggableState { drag += it },
                    orientation = Orientation.Vertical,
                    enabled = isOpen && !isFull,
                    onDragStarted = { settling?.cancel() },
                    onDragStopped = { velocity ->
                        val distance = with(density) { DRAG_DISTANCE.toPx() }
                        val fling = with(density) { FLING_SPEED.toPx() }
                        when {
                            drag < -distance || (drag < 0f && velocity < -fling) -> onEvent(CheckInScannerEvent.ManualEntryExpanded)
                            drag > distance || (drag > 0f && velocity > fling) -> onEvent(CheckInScannerEvent.ManualEntryDismissed)
                            else -> settling = scope.launch { animate(drag, 0f, animationSpec = settle) { value, _ -> drag = value } }
                        }
                    },
                ).growing(isFull = isFull, grown = { grown }, stretch = { -drag.coerceAtMost(0f) }, topInset = statusBar),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = with(density) { (statusBar * grown).toDp() })
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SheetHeader(isFull = isFull, showsExpand = !state.showsManualResult, onEvent = onEvent)
                if (pinsPanel) {
                    FullPanel(isFull, state, panelSize, onEvent)
                }
                SheetBody(
                    state = state,
                    isFull = isFull,
                    isOpen = isOpen,
                    onEvent = onEvent,
                    modifier = Modifier.weight(1f, fill = isFull),
                    unpinnedPanel = {
                        if (!pinsPanel) {
                            FullPanel(isFull, state, panelSize, onEvent)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun Scrim(onDismiss: () -> Unit) {
    val description = stringResource(Android254Strings.SheetClose)
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA))
            .clickable(interactionSource = null, indication = null, onClick = onDismiss)
            .semantics { contentDescription = description },
    )
}

@Composable
private fun Modifier.growing(
    isFull: Boolean,
    grown: () -> Float,
    stretch: () -> Float,
    topInset: Int,
): Modifier {
    val quick = remember { QuickHeight() }
    return layout { measurable, constraints ->
        val max = constraints.maxHeight
        val limit = (max - topInset).coerceAtLeast(0)
        val fraction = grown()
        val isQuick = !isFull && fraction == 0f
        val placeable =
            measurable.measure(
                if (isQuick) {
                    constraints.copy(minHeight = 0, maxHeight = limit)
                } else {
                    constraints.copy(minHeight = max)
                },
            )
        if (isQuick) {
            quick.value = placeable.height
        }
        val start = (quick.value + stretch().roundToInt()).coerceAtMost(limit)
        layout(placeable.width, lerp(start, max, fraction)) { placeable.place(0, 0) }
    }
}

private class QuickHeight {
    var value = 0
}

@Composable
private fun SheetHeader(
    isFull: Boolean,
    showsExpand: Boolean,
    onEvent: (CheckInScannerEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    val fade = Android254Theme.motion.effects<Float>()
    val resize = sheetSpec<IntSize>()
    Column(Modifier.fillMaxWidth()) {
        AnimatedVisibility(!isFull, enter = EnterTransition.None, exit = shrinkVertically(resize) + fadeOut(fade)) {
            Box(
                Modifier.fillMaxWidth().padding(top = spacing.space12, bottom = spacing.space4),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(HANDLE_WIDTH, HANDLE_HEIGHT)
                        .clip(Android254Theme.shapes.pill)
                        .background(MaterialTheme.colorScheme.outline),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = HEADER_HEIGHT).padding(horizontal = spacing.space4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(isFull, enter = expandHorizontally(resize) + fadeIn(fade), exit = shrinkHorizontally(resize)) {
                IconButton(
                    icon = Android254Icons.ArrowBack,
                    contentDescription = stringResource(Android254Strings.TopBarBack),
                    onClick = { onEvent(CheckInScannerEvent.ManualEntryDismissed) },
                )
            }
            Text(
                text = stringResource(Android254Strings.CheckInScannerEnterCode),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(horizontal = spacing.space12).semantics { heading() },
            )
            AnimatedVisibility(!isFull && showsExpand, enter = fadeIn(fade), exit = fadeOut(fade)) {
                IconButton(
                    icon = Android254Icons.OpenInFull,
                    contentDescription = stringResource(Android254Strings.CheckInManualCodeExpand),
                    onClick = { onEvent(CheckInScannerEvent.ManualEntryExpanded) },
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.FullPanel(
    isFull: Boolean,
    state: CheckInScannerUiState,
    size: CheckInPanelSize,
    onEvent: (CheckInScannerEvent) -> Unit,
) {
    AnimatedVisibility(
        visible = isFull,
        enter = expandVertically(sheetSpec(), expandFrom = Alignment.Top) + fadeIn(Android254Theme.motion.effects()),
    ) {
        CheckInPanel(
            content = panelContent(state),
            size = size,
            modifier = Modifier.widthIn(max = Android254Theme.sizes.cardMaxWidth).padding(horizontal = Android254Theme.spacing.space16),
            onRetryCount = { onEvent(CheckInScannerEvent.CountRetried) },
        )
    }
}

private fun panelContent(state: CheckInScannerUiState): CheckInPanelContent =
    when {
        state.manualFailure != null -> CheckInPanelContent.NotChecked(state.manualFailure)
        state.manualResult != null -> CheckInPanelContent.Result(state.manualResult, state.manualCode)
        else -> CheckInPanelContent.Count(state.checkedIn, state.totalAttendees, state.countFailed)
    }

@Composable
private fun SheetBody(
    state: CheckInScannerUiState,
    isFull: Boolean,
    isOpen: Boolean,
    onEvent: (CheckInScannerEvent) -> Unit,
    modifier: Modifier = Modifier,
    unpinnedPanel: @Composable ColumnScope.() -> Unit,
) {
    val fade = Android254Theme.motion.effects<Float>()
    val resize = sheetSpec<IntSize>()
    AnimatedContent(
        targetState = state.showsManualResult,
        modifier = modifier.widthIn(max = Android254Theme.sizes.cardMaxWidth).fillMaxWidth(),
        transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) using SizeTransform(clip = false) { _, _ -> resize } },
        contentAlignment = Alignment.TopCenter,
    ) { showsResult ->
        val scrollState = rememberScrollState()
        val spacing = Android254Theme.spacing
        LaunchedEffect(state.manualResult, state.manualFailure) {
            if (state.manualResult != null || state.manualFailure != null) {
                scrollState.animateScrollTo(0)
            }
        }
        val canScroll by remember { derivedStateOf { scrollState.maxValue > 0 } }
        Column(
            Modifier.fillMaxWidth().verticalScroll(scrollState, enabled = canScroll),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showsResult) {
                val outcome = remember { state.manualResult }
                QuickResult(outcome, onEvent)
            } else {
                unpinnedPanel()
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = spacing.space16, vertical = spacing.space12),
                    verticalArrangement = Arrangement.spacedBy(spacing.space16),
                ) {
                    CodeForm(state, isFull, isOpen, onEvent)
                }
                if (isFull) {
                    RecentCheckIns(state.recentCheckIns)
                }
            }
        }
    }
}

@Composable
private fun CodeForm(
    state: CheckInScannerUiState,
    isFull: Boolean,
    isOpen: Boolean,
    onEvent: (CheckInScannerEvent) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(isOpen) {
        // A field that is recreated with text starts with its cursor before it, so only an empty one is focused.
        if (isOpen && state.manualCode.isEmpty()) {
            focusRequester.requestFocus()
        }
    }
    if (state.isOffline) {
        OfflineNote()
    }
    ManualCodeField(
        value = state.manualCode,
        onValueChange = { onEvent(CheckInScannerEvent.ManualCodeChanged(it)) },
        label = stringResource(Android254Strings.CheckInManualCodeLabel),
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        placeholder = stringResource(Android254Strings.CheckInManualCodePlaceholder),
        supportingText = stringResource(Android254Strings.CheckInManualCodeHelp),
        errorText =
            when {
                state.manualFailure == CheckInFailure.Server && !isFull -> stringResource(Android254Strings.CheckInManualCodeFailedServer)
                state.manualFailure != null && !isFull -> stringResource(Android254Strings.CheckInManualCodeFailed)
                state.manualResult != CheckInOutcome.NotOnList -> null
                isFull -> stringResource(Android254Strings.CheckInManualCodeRetype)
                else -> stringResource(Android254Strings.CheckInManualCodeNotOnList)
            },
        onDone = { onEvent(CheckInScannerEvent.ManualCodeSubmitted) },
    )
    Button(
        text =
            stringResource(
                when {
                    state.isChecking -> Android254Strings.CheckInScannerChecking
                    state.manualFailure != null -> Android254Strings.CheckInScannerCountRetry
                    else -> Android254Strings.CheckInManualCodeSubmit
                },
            ),
        onClick = { onEvent(CheckInScannerEvent.ManualCodeSubmitted) },
        modifier = Modifier.fillMaxWidth(),
        enabled = state.canSubmitCode,
    )
}

@Composable
private fun QuickResult(
    outcome: CheckInOutcome?,
    onEvent: (CheckInScannerEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(
        Modifier.fillMaxWidth().padding(start = spacing.space16, end = spacing.space16, top = spacing.space8, bottom = spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.space12),
    ) {
        outcome?.let { CheckInPanel(CheckInPanelContent.Result(it), CheckInPanelSize.Sheet, animatesIn = true) }
        Button(
            text = stringResource(Android254Strings.CheckInResultScanNext),
            onClick = { onEvent(CheckInScannerEvent.ManualEntryDismissed) },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            text = stringResource(Android254Strings.CheckInManualCodeAnother),
            onClick = { onEvent(CheckInScannerEvent.ManualEntryExpanded) },
            modifier = Modifier.fillMaxWidth(),
            style = ButtonStyle.Outlined,
        )
    }
}

@Composable
private fun RecentCheckIns(people: List<CheckInOutcome.CheckedIn>) {
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val isKeyboardOpen by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    if (people.isEmpty() || isKeyboardOpen) {
        return
    }
    val spacing = Android254Theme.spacing
    val colorScheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(horizontal = spacing.space16, vertical = spacing.space8),
        verticalArrangement = Arrangement.spacedBy(spacing.space4),
    ) {
        Text(
            text = stringResource(Android254Strings.CheckInRecentTitle),
            style = MaterialTheme.typography.labelLarge,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        people.forEach { person ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Android254Theme.sizes.listItemOneLine)
                    .semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(spacing.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(name = person.attendeeName, size = AvatarSize.MD, model = person.attendeeAvatarUrl, modifier = Modifier.clearAndSetSemantics {})
                Text(
                    text = person.attendeeName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = person.checkedInAt.formatEatClockTime(),
                    style = Android254Theme.monoTypography.meta,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun <T> sheetSpec(): FiniteAnimationSpec<T> =
    if (Android254Theme.reduceMotion) {
        snap()
    } else {
        tween(SHEET_MILLIS, easing = Android254Theme.motion.emphasizedDecelerate)
    }

private class CodeEntryStateProvider : PreviewParameterProvider<CheckInScannerUiState> {
    private val at = Instant.parse("2027-01-23T06:21:00Z")
    private val person = CheckInOutcome.CheckedIn("Njeri Mwangi", EntryType.General, at)
    private val again = CheckInOutcome.AlreadyCheckedIn("Njeri Mwangi", at)
    private val quick = CheckInScannerUiState(checkedIn = 12, totalAttendees = 90, manualEntry = ManualEntryMode.Quick)
    private val full = quick.copy(manualEntry = ManualEntryMode.Full, recentCheckIns = listOf(person))
    private val rejected = "ZZ99ZZ"

    override val values =
        sequenceOf(
            quick.copy(manualCode = "M4X"),
            quick.copy(manualCode = rejected, manualResult = CheckInOutcome.NotOnList),
            quick.copy(manualCode = rejected, manualFailure = CheckInFailure.Connection),
            quick.copy(manualCode = rejected, manualFailure = CheckInFailure.Server),
            quick.copy(manualCode = rejected, isOffline = true),
            quick.copy(manualResult = person),
            quick.copy(manualResult = again),
            full,
            full.copy(manualResult = person),
            full.copy(manualResult = again),
            full.copy(manualCode = rejected, manualResult = CheckInOutcome.NotOnList),
            full.copy(manualCode = rejected, manualFailure = CheckInFailure.Connection),
            full.copy(manualCode = rejected, manualFailure = CheckInFailure.Server),
            full.copy(manualCode = rejected, isOffline = true),
            full.copy(manualCode = rejected, isChecking = true),
            full.copy(checkedIn = null, countFailed = true),
        )
}

@Android254ScreenPreviews
@Preview(name = "Short 360x640", showBackground = true, widthDp = 360, heightDp = 640)
@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun CodeEntrySheetPreview(
    @PreviewParameter(CodeEntryStateProvider::class) state: CheckInScannerUiState,
) {
    ScreenPreviewWrapper {
        CodeEntrySheet(state = state, onEvent = {})
    }
}

private const val SHEET_MILLIS = 360
private const val SCRIM_ALPHA = 0.45f
private val SHEET_CORNER = 24.dp
private val HANDLE_WIDTH = 32.dp
private val HANDLE_HEIGHT = 4.dp
private val HEADER_HEIGHT = 56.dp
private val DRAG_DISTANCE = 48.dp
private val FLING_SPEED = 800.dp
private val COMPACT_BELOW = 700.dp
private val PIN_PANEL_FROM = 480.dp
