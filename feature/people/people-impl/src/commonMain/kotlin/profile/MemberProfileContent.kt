package ke.kotlinke.android254.feature.people.impl.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.MenuItem
import ke.kotlinke.android254.core.ui.components.OverflowMenuButton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.people.impl.connect.ConnectRequestSheetContent
import ke.kotlinke.android254.feature.people.impl.connectionrequests.BlockMemberDialog
import ke.kotlinke.android254.feature.people.impl.connectionrequests.ConnectionRequestCard
import ke.kotlinke.android254.feature.people.impl.connectionrequests.ReportMemberSheet
import ke.kotlinke.android254.feature.people.impl.connectionrequests.SharedTopicsLabels
import ke.kotlinke.android254.feature.people.impl.connectionrequests.sharedTopicsLine
import ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel.ReportModel
import org.jetbrains.compose.resources.stringResource

/**
 * The Member profile screen: a top bar with Back, Share and, on someone else's profile, more options, then the member (header, Connect, what you have in common,
 * talks, mentorship), a loading skeleton or an error message. Empty sections are hidden.
 *
 * @param state what to show.
 * @param onEvent sends what the person did to the ViewModel.
 * @param onBack goes back. Beside the list it closes the profile and leaves the list in place.
 */
@Composable
internal fun MemberProfileContent(
    state: MemberProfileUiState,
    onEvent: (MemberProfileEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title =
                    when ((state as? MemberProfileUiState.Loaded)?.blocking) {
                        true -> stringResource(Android254Strings.PeopleBlockBlocking)
                        else -> stringResource(Android254Strings.PeopleProfileTitle)
                    },
                onBack = onBack,
                actions = {
                    IconButton(
                        icon = Android254Icons.Share,
                        contentDescription = stringResource(Android254Strings.PeopleProfileShare),
                        onClick = { onEvent(MemberProfileEvent.Share) },
                    )
                    if (state is MemberProfileUiState.Loaded && state.canReportOrBlock && !state.blocking) {
                        OverflowMenuButton(
                            items =
                                listOf(
                                    MenuItem(
                                        stringResource(Android254Strings.PeopleRequestReport),
                                        onClick = { onEvent(MemberProfileEvent.Report) },
                                    ),
                                    MenuItem(
                                        stringResource(Android254Strings.PeopleRequestBlock, state.name.trim().substringBefore(' ')),
                                        onClick = { onEvent(MemberProfileEvent.Block) },
                                        destructive = true,
                                    ),
                                ),
                        )
                    }
                },
            )
        },
    ) { padding ->
        when (state) {
            MemberProfileUiState.Loading -> {
                ProfileSkeleton(Modifier.padding(padding).padding(top = Android254Theme.spacing.space16))
            }

            is MemberProfileUiState.Error -> {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.PeopleProfileErrorTitle),
                    body = failureText(state.offline, whenOffline = Android254Strings.PeopleProfileErrorBody),
                    actionLabel = stringResource(Android254Strings.PeopleTryAgain),
                    onAction = { onEvent(MemberProfileEvent.Retry) },
                    modifier = Modifier.padding(padding).fillMaxSize(),
                )
            }

            is MemberProfileUiState.Loaded -> {
                MemberProfileBody(state, padding, onEvent)
            }
        }
    }
}

@Composable
private fun MemberProfileBody(
    state: MemberProfileUiState.Loaded,
    padding: PaddingValues,
    onEvent: (MemberProfileEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    val firstName = state.name.trim().substringBefore(' ')
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(top = spacing.space8, bottom = spacing.space24),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space16)) {
                ProfileHeader(
                    name = state.name,
                    avatarUrl = state.avatarUrl,
                    headline = state.headline,
                    tagBadge = state.tagBadge,
                    links = state.links,
                    onOpenLink = { onEvent(MemberProfileEvent.OpenLink(it)) },
                )
                if (!state.isMe && state.receivedRequest != null) {
                    ConnectionRequestCard(
                        name = state.name,
                        avatarUrl = state.avatarUrl,
                        age = state.receivedRequest.age,
                        headline = state.headline,
                        sharedTopicsLine = inCommonLine(state.inCommon),
                        note = state.receivedRequest.note,
                        onAccept = { onEvent(MemberProfileEvent.AcceptRequest) },
                        onIgnore = { onEvent(MemberProfileEvent.IgnoreRequest) },
                        modifier = Modifier.padding(horizontal = spacing.screenMargin),
                        title = stringResource(Android254Strings.PeopleRequestWantsToConnect, firstName, state.receivedRequest.age),
                        busy = state.connection == ConnectionStatus.Busy,
                    )
                } else if (!state.isMe) {
                    ConnectButton(
                        status = state.connection,
                        onConnect = { onEvent(MemberProfileEvent.Connect) },
                        onConnected = { onEvent(MemberProfileEvent.ConnectedTapped) },
                        onRequested = { onEvent(MemberProfileEvent.RequestedTapped) },
                    )
                }
            }
        }
        if (state.inCommon.isNotEmpty()) {
            item(key = "in_common") { InCommonSection(state.inCommon) }
        }
        if (state.talks.isNotEmpty()) {
            item(key = "talks") { TalksSection(state.talks, onTalkClick = { onEvent(MemberProfileEvent.TalkClicked(it)) }) }
        }
        if (state.mentorshipVisible) {
            item(key = "mentorship") {
                MentorshipSection(
                    firstName = firstName,
                    requesting = state.requestingMentorship,
                    onRequest = { onEvent(MemberProfileEvent.RequestMentorship) },
                )
            }
        }
    }
    if (state.confirmingRemove) {
        ConfirmDialog(
            title = stringResource(Android254Strings.PeopleProfileRemoveTitle),
            body = stringResource(Android254Strings.PeopleProfileRemoveBody, firstName),
            confirmLabel = stringResource(Android254Strings.PeopleProfileRemoveConfirm),
            dismissLabel = stringResource(Android254Strings.PeopleProfileRemoveCancel),
            onConfirm = { onEvent(MemberProfileEvent.ConfirmRemove) },
            onDismiss = { onEvent(MemberProfileEvent.CancelRemove) },
            destructive = true,
        )
    }
    if (state.confirmingWithdraw) {
        ConfirmDialog(
            title = stringResource(Android254Strings.PeopleWithdrawTitle),
            body = stringResource(Android254Strings.PeopleWithdrawBody, firstName),
            confirmLabel = stringResource(Android254Strings.PeopleWithdrawConfirm),
            dismissLabel = stringResource(Android254Strings.PeopleWithdrawKeep),
            onConfirm = { onEvent(MemberProfileEvent.ConfirmWithdraw) },
            onDismiss = { onEvent(MemberProfileEvent.KeepRequest) },
        )
    }
    if (state.confirmingBlock) {
        BlockMemberDialog(
            firstName = firstName,
            onConfirm = { onEvent(MemberProfileEvent.ConfirmBlock) },
            onDismiss = { onEvent(MemberProfileEvent.CancelBlock) },
        )
    }
    state.reporting?.let { reporting ->
        ReportMemberSheet(
            firstName = reporting.firstName,
            selected = reporting.reason,
            sending = reporting.sending,
            onSelect = { onEvent(MemberProfileEvent.ReasonPicked(it)) },
            onSend = { onEvent(MemberProfileEvent.SendReport) },
            onCancel = { onEvent(MemberProfileEvent.CancelReport) },
        )
    }
    if (state.connectSheet != null) {
        ConnectSheet(
            sheet = state.connectSheet,
            firstName = firstName,
            sharedTopicsLine = inCommonLine(state.inCommon),
            onEvent = onEvent,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectSheet(
    sheet: ConnectSheetModel,
    firstName: String,
    sharedTopicsLine: String?,
    onEvent: (MemberProfileEvent) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = { onEvent(MemberProfileEvent.CancelSheet) },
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
        ConnectRequestSheetContent(
            firstName = firstName,
            sharedTopicsLine = sharedTopicsLine,
            note = sheet.note,
            onNoteChange = { onEvent(MemberProfileEvent.NoteChanged(it)) },
            sending = sheet.sending,
            failed = sheet.failed,
            offline = sheet.offline,
            onSend = { onEvent(MemberProfileEvent.SendRequest) },
            onCancel = { onEvent(MemberProfileEvent.CancelSheet) },
        )
    }
}

@Composable
private fun inCommonLine(topicNames: List<String>): String? =
    sharedTopicsLine(
        topicNames = topicNames,
        labels =
            SharedTopicsLabels(
                one = stringResource(Android254Strings.PeopleTopicsInCommonOne),
                many = stringResource(Android254Strings.PeopleTopicsInCommonMany),
            ),
    )

private const val SHEET_SCRIM_ALPHA = 0.32f

private val previewNotConnected =
    MemberProfileUiState.Loaded(
        name = "Amani Kimani",
        avatarUrl = null,
        headline = "Staff mobile engineer, M-KOPA",
        tagBadge = "GDE · Mentor",
        links =
            listOf(
                LinkModel(ProfileLinkType.GitHub, "github.com/amani", "https://github.com/amani"),
                LinkModel(ProfileLinkType.LinkedIn, "linkedin.com/in/amani", "https://linkedin.com/in/amani"),
                LinkModel(ProfileLinkType.X, "x.com/amani", "https://x.com/amani"),
            ),
        isMe = false,
        connection = ConnectionStatus.NotConnected,
        confirmingRemove = false,
        inCommon = listOf("Compose", "Coroutines", "KMP", "Architecture", "Testing", "Ktor"),
        talks =
            listOf(
                TalkModel(SessionId("session-preview-upcoming"), "UPCOMING · 24 JAN", "Kotlin coroutines in production: patterns & pitfalls", "January meetup · 45 min"),
                TalkModel(SessionId("session-preview-past"), "PAST · OCT 2026", "Testing coroutines without flaky tests", "October meetup · 35 min"),
            ),
        mentorshipVisible = false,
        requestingMentorship = false,
        canReportOrBlock = true,
    )

private val previewReceivedRequest =
    ReceivedRequestModel(note = "Loved your coroutines talk. I'd like to swap notes on KMP.", age = "2h")

private class MemberProfilePreviewProvider : PreviewParameterProvider<MemberProfileUiState> {
    override val values: Sequence<MemberProfileUiState> =
        sequenceOf(
            previewNotConnected,
            previewNotConnected.copy(connection = ConnectionStatus.Connected),
            previewNotConnected.copy(mentorshipVisible = true),
            previewNotConnected.copy(connection = ConnectionStatus.Connected, confirmingRemove = true),
            previewNotConnected.copy(connection = ConnectionStatus.Requested),
            previewNotConnected.copy(connectSheet = ConnectSheetModel(note = "", sending = false, failed = false)),
            previewNotConnected.copy(
                connectSheet = ConnectSheetModel(note = previewReceivedRequest.note.orEmpty(), sending = false, failed = true),
            ),
            previewNotConnected.copy(connection = ConnectionStatus.Requested, confirmingWithdraw = true),
            previewNotConnected.copy(connection = ConnectionStatus.RequestReceived, receivedRequest = previewReceivedRequest),
            previewNotConnected.copy(reporting = ReportModel(MemberId("amani"), "Amani")),
            previewNotConnected.copy(confirmingBlock = true),
            previewNotConnected.copy(blocking = true),
            previewNotConnected.copy(isMe = true, canReportOrBlock = false),
            MemberProfileUiState.Loading,
            MemberProfileUiState.Error(offline = true),
            MemberProfileUiState.Error(offline = false),
        )
}

@Android254ScreenPreviews
@Composable
private fun MemberProfileContentPreview(
    @PreviewParameter(MemberProfilePreviewProvider::class) state: MemberProfileUiState,
) {
    ScreenPreviewWrapper {
        MemberProfileContent(state = state, onEvent = {}, onBack = {})
    }
}
