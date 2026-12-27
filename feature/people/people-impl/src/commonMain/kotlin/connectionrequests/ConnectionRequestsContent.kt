package ke.kotlinke.android254.feature.people.impl.connectionrequests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.safety.models.ReportReasonDomain
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel.ConnectionRequestsEvent
import ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel.ConnectionRequestsUiState
import ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel.ReportModel
import ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel.RequestModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 4
private const val SHEET_SCRIM_ALPHA = 0.32f

@Composable
internal fun ConnectionRequestsContent(
    state: ConnectionRequestsUiState,
    onEvent: (ConnectionRequestsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.PeopleRequestsTitle), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = spacing.screenMargin, vertical = spacing.space8),
            verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
        ) {
            when (state) {
                ConnectionRequestsUiState.Loading -> {
                    items(count = SKELETON_ROWS, key = { "skeleton-$it" }) { SkeletonListItem() }
                }

                ConnectionRequestsUiState.Error -> {
                    item(key = "error") {
                        Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            StateMessage(
                                type = StateMessageType.Error,
                                title = stringResource(Android254Strings.PeopleRequestsErrorTitle),
                                body = stringResource(Android254Strings.PeopleRequestsErrorBody),
                                actionLabel = stringResource(Android254Strings.PeopleRequestsTryAgain),
                                onAction = { onEvent(ConnectionRequestsEvent.Retry) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                is ConnectionRequestsUiState.Loaded -> {
                    loaded(state, onEvent)
                }
            }
        }
    }
    if (state is ConnectionRequestsUiState.Loaded) {
        state.reporting?.let { ReportSheet(it, onEvent) }
        state.confirmingBlock?.let { request ->
            ConfirmDialog(
                title = stringResource(Android254Strings.PeopleBlockTitle, request.firstName),
                body = stringResource(Android254Strings.PeopleBlockBody, request.firstName),
                confirmLabel = stringResource(Android254Strings.PeopleBlockConfirm),
                dismissLabel = stringResource(Android254Strings.PeopleBlockCancel),
                onConfirm = { onEvent(ConnectionRequestsEvent.ConfirmBlock) },
                onDismiss = { onEvent(ConnectionRequestsEvent.CancelBlock) },
                destructive = true,
            )
        }
    }
}

private fun LazyListScope.loaded(
    state: ConnectionRequestsUiState.Loaded,
    onEvent: (ConnectionRequestsEvent) -> Unit,
) {
    if (state.requests.isEmpty()) {
        item(key = "empty") {
            StateMessage(
                type = StateMessageType.Empty,
                title = stringResource(Android254Strings.PeopleRequestsEmptyTitle),
                body = stringResource(Android254Strings.PeopleRequestsEmptyBody),
                icon = Android254Icons.Groups,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        item(key = "header") {
            Text(
                text = pluralStringResource(Android254Strings.PeopleRequestsHeader, state.requests.size, state.requests.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Android254Theme.spacing.space8),
            )
        }
        items(state.requests, key = { "request-${it.memberId.value}" }) { request ->
            RequestCard(request, onEvent)
        }
    }
    item(key = "sent") {
        SentRequestsRow(state.sentCount)
    }
}

@Composable
private fun RequestCard(
    request: RequestModel,
    onEvent: (ConnectionRequestsEvent) -> Unit,
) {
    ConnectionRequestCard(
        name = request.name,
        avatarUrl = request.avatarUrl,
        age = request.age,
        headline = request.headline,
        sharedTopicsLine =
            sharedTopicsLine(
                topicNames = request.sharedTopics,
                labels =
                    SharedTopicsLabels(
                        one = stringResource(Android254Strings.PeopleTopicsInCommonOne),
                        many = stringResource(Android254Strings.PeopleTopicsInCommonMany),
                    ),
            ),
        note = request.note,
        onAccept = { onEvent(ConnectionRequestsEvent.Accept(request.memberId)) },
        onIgnore = { onEvent(ConnectionRequestsEvent.Ignore(request.memberId)) },
        onReport = { onEvent(ConnectionRequestsEvent.Report(request.memberId)) },
        onBlock = { onEvent(ConnectionRequestsEvent.Block(request.memberId)) },
        busy = request.busy,
    )
}

@Composable
private fun SentRequestsRow(sentCount: Int) {
    ListItem(
        headline = stringResource(Android254Strings.PeopleRequestsSentTitle),
        leading = { ListItemIcon(icon = Android254Icons.Schedule) },
        status = {
            Text(
                text = stringResource(Android254Strings.PeopleRequestsSentPending, sentCount),
                style = Android254Theme.monoTypography.overline,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailing = { Icon(painterResource(Android254Icons.ChevronRight), contentDescription = null) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportSheet(
    reporting: ReportModel,
    onEvent: (ConnectionRequestsEvent) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = { onEvent(ConnectionRequestsEvent.CancelReport) },
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        shape = Android254Theme.shapes.sheet,
        containerColor = colorScheme.surfaceContainerLow,
        scrimColor = colorScheme.scrim.copy(alpha = SHEET_SCRIM_ALPHA),
        dragHandle = null,
    ) {
        ReportMemberSheetContent(
            firstName = reporting.firstName,
            selected = reporting.reason,
            onSelect = { onEvent(ConnectionRequestsEvent.ReasonPicked(it)) },
            onSend = { onEvent(ConnectionRequestsEvent.SendReport) },
            onCancel = { onEvent(ConnectionRequestsEvent.CancelReport) },
            sending = reporting.sending,
        )
    }
}

private val previewBrian =
    RequestModel(
        memberId = MemberId("brian"),
        name = "Brian Mwangi",
        avatarUrl = null,
        headline = "Backend developer, Nairobi",
        age = "2h",
        sharedTopics = listOf("Ktor", "KMP", "Testing"),
        note = "Hi Zawadi, I enjoyed your Compose talk. Would you be up for pairing on a Ktor + KMP side project?",
    )

private val previewWanjiru =
    RequestModel(
        memberId = MemberId("wanjiru"),
        name = "Wanjiru Kamau",
        avatarUrl = null,
        headline = "Product designer, Nairobi",
        age = "1d",
        sharedTopics = listOf("Compose", "Accessibility"),
        note = null,
    )

private class ConnectionRequestsPreviewProvider : PreviewParameterProvider<ConnectionRequestsUiState> {
    override val values: Sequence<ConnectionRequestsUiState> =
        sequenceOf(
            ConnectionRequestsUiState.Loaded(listOf(previewBrian, previewWanjiru), sentCount = 1),
            ConnectionRequestsUiState.Loaded(listOf(previewBrian), sentCount = 3),
            ConnectionRequestsUiState.Loaded(emptyList(), sentCount = 1),
            ConnectionRequestsUiState.Error,
            ConnectionRequestsUiState.Loading,
            ConnectionRequestsUiState.Loaded(
                listOf(previewBrian, previewWanjiru),
                sentCount = 1,
                reporting = ReportModel(previewBrian.memberId, "Brian", ReportReasonDomain.Harassment),
            ),
            ConnectionRequestsUiState.Loaded(
                listOf(previewBrian, previewWanjiru),
                sentCount = 1,
                confirmingBlock = previewBrian,
            ),
        )
}

@Android254ScreenPreviews
@Composable
private fun ConnectionRequestsContentPreview(
    @PreviewParameter(ConnectionRequestsPreviewProvider::class) state: ConnectionRequestsUiState,
) {
    ScreenPreviewWrapper {
        ConnectionRequestsContent(state = state, onEvent = {}, onBack = {})
    }
}
