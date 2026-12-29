package ke.kotlinke.android254.feature.talks.impl.invite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.result.isNetworkFailure
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.SearchField
import ke.kotlinke.android254.core.ui.components.SegmentedButton
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Instant

/** A member the author can invite, as the sheet's rows show them. */
internal data class InviteCandidate(
    val id: MemberId,
    val name: String,
    val supporting: String,
    val avatarUrl: String?,
)

/** What the sheet's result list shows. */
internal sealed interface InviteResults {
    /** The search field is blank, so nothing is searched yet. */
    data object Idle : InviteResults

    /** The first page is loading. */
    data object Loading : InviteResults

    /** The search found no member. */
    data object Empty : InviteResults

    /** The search failed. */
    data class Failed(
        val offline: Boolean,
    ) : InviteResults

    /** The members found. */
    data class Found(
        val members: List<InviteCandidate>,
    ) : InviteResults
}

/**
 * The Invite a speaker sheet for [submissionId]. It builds its ViewModel with the submission id and shows the members
 * the search finds. When the sheet closes, however it was closed, it clears the search (the role resets with the sheet's own
 * state) and then runs [onDismiss].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InviteSpeakerSheet(
    submissionId: TalkSubmissionId,
    onDismiss: () -> Unit,
) {
    val viewModel: InviteSpeakerViewModel = koinViewModel(parameters = { parametersOf(submissionId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val items = viewModel.results.collectAsLazyPagingItems()
    var role by remember { mutableStateOf(PanelRole.Panelist) }
    val refresh = items.loadState.refresh
    val results =
        when {
            state.query.isBlank() -> InviteResults.Idle
            refresh is LoadState.Loading -> InviteResults.Loading
            refresh is LoadState.Error -> InviteResults.Failed(offline = refresh.error.isNetworkFailure())
            items.itemCount == 0 -> InviteResults.Empty
            else -> InviteResults.Found((0 until items.itemCount).mapNotNull { items[it]?.toCandidate() })
        }
    Android254BottomSheet(
        onDismissRequest = {
            viewModel.onEvent(InviteSpeakerEvent.Closed)
            onDismiss()
        },
        title = stringResource(Android254Strings.TalksInviteTitle),
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
    ) {
        InviteSpeakerBody(
            state = state,
            results = results,
            role = role,
            onRoleChange = { role = it },
            onEvent = viewModel::onEvent,
            onRetry = items::retry,
        )
    }
}

private fun Member.toCandidate(): InviteCandidate =
    InviteCandidate(
        id = id,
        name = displayName,
        supporting = headline ?: homeChapter?.name ?: "@$githubHandle",
        avatarUrl = avatarUrl,
    )

/**
 * The sheet's content below its header: the speaker count, the search field, the role the next invite gets, and the
 * results. An invite that failed shows a note above the results.
 */
@Composable
internal fun InviteSpeakerBody(
    state: InviteSpeakerUiState,
    results: InviteResults,
    role: PanelRole,
    onRoleChange: (PanelRole) -> Unit,
    onEvent: (InviteSpeakerEvent) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val colors = MaterialTheme.colorScheme
    val roleOptions = listOf(PanelRole.Panelist, PanelRole.Moderator)
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        Text(
            text = stringResource(Android254Strings.TalksInviteOverline, state.activeCount + 1).uppercase(),
            style = Android254Theme.monoTypography.overline,
            color = colors.primary,
        )
        SearchField(
            query = state.query,
            onQueryChange = { onEvent(InviteSpeakerEvent.QueryChanged(it)) },
            placeholder = stringResource(Android254Strings.TalksInviteSearchHint),
        )
        Text(
            text = stringResource(Android254Strings.TalksInviteRoleLabel),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
        )
        SegmentedButton(
            options = roleOptions.map { stringResource(roleLabelOf(it)) },
            selectedIndex = roleOptions.indexOf(role),
            onSelect = { onRoleChange(roleOptions[it]) },
        )
        if (state.inviteFailed) {
            InlineNote(
                title = stringResource(Android254Strings.TalksPanelInviteFailedTitle),
                text = failureText(state.inviteOffline, whenOffline = Android254Strings.TalksPanelInviteFailedBody),
                tone = InlineNoteTone.Error,
            )
        }
        if (!state.canInvite) {
            InlineNote(
                title = stringResource(Android254Strings.TalksInviteFullTitle),
                text = stringResource(Android254Strings.TalksInviteFullBody),
            )
        }
        InviteResultsList(state = state, results = results, role = role, onEvent = onEvent, onRetry = onRetry)
    }
}

@Composable
private fun InviteResultsList(
    state: InviteSpeakerUiState,
    results: InviteResults,
    role: PanelRole,
    onEvent: (InviteSpeakerEvent) -> Unit,
    onRetry: () -> Unit,
) {
    when (results) {
        InviteResults.Idle -> {
            Text(
                text = stringResource(Android254Strings.TalksInvitePrompt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        InviteResults.Loading -> {
            repeat(SKELETON_ROWS) { SkeletonListItem() }
        }

        InviteResults.Empty -> {
            StateMessage(
                type = StateMessageType.Empty,
                title = stringResource(Android254Strings.TalksInviteEmptyTitle),
                body = stringResource(Android254Strings.TalksInviteEmptyBody),
            )
        }

        is InviteResults.Failed -> {
            StateMessage(
                type = StateMessageType.Error,
                title = stringResource(Android254Strings.TalksInviteLoadErrorTitle),
                body = failureText(results.offline, whenOffline = Android254Strings.TalksInviteLoadErrorBody),
                actionLabel = stringResource(Android254Strings.TalksSubmitTryAgain),
                onAction = onRetry,
            )
        }

        is InviteResults.Found -> {
            results.members.forEach { candidate ->
                InviteCandidateRow(
                    candidate = candidate,
                    invited = candidate.id in state.invitedMemberIds,
                    sending = candidate.id in state.inviting,
                    canInvite = state.canInvite,
                    role = role,
                    onInvite = { onEvent(InviteSpeakerEvent.Invite(candidate.id, role)) },
                )
            }
        }
    }
}

@Composable
private fun InviteCandidateRow(
    candidate: InviteCandidate,
    invited: Boolean,
    sending: Boolean,
    canInvite: Boolean,
    role: PanelRole,
    onInvite: () -> Unit,
) {
    val invitable = canInvite && !invited && !sending
    val roleLabel = stringResource(roleLabelOf(role)).lowercase()
    val rowLabel = stringResource(Android254Strings.TalksInviteRowLabel, candidate.name, roleLabel)
    val status: (@Composable () -> Unit)? =
        when {
            invited -> {
                {
                    StatusBadge(stringResource(Android254Strings.TalksPanelStatusInvited), tone = StatusBadgeTone.Primary)
                }
            }

            sending -> {
                { StatusBadge(stringResource(Android254Strings.TalksPanelStatusSending)) }
            }

            else -> {
                null
            }
        }
    ListItem(
        headline = candidate.name,
        supporting = candidate.supporting,
        leading = { Avatar(name = candidate.name, model = candidate.avatarUrl) },
        status = status,
        onClick =
            if (invitable) {
                onInvite
            } else {
                null
            },
        modifier =
            if (invitable) {
                Modifier.semantics { contentDescription = rowLabel }
            } else {
                Modifier
            },
    )
}

private fun roleLabelOf(role: PanelRole): StringResource =
    when (role) {
        PanelRole.Panelist -> Android254Strings.TalksPanelRolePanelist
        PanelRole.Moderator -> Android254Strings.TalksPanelRoleModerator
    }

private const val SKELETON_ROWS = 3

private val previewExpiry = Instant.fromEpochSeconds(1_762_000_000)

private val previewMembers =
    listOf(
        InviteCandidate(MemberId("brian"), "Brian Kimani", "Android · Nairobi", null),
        InviteCandidate(MemberId("wanjiru"), "Wanjiru Mwangi", "Compose · Nairobi", null),
        InviteCandidate(MemberId("kevin"), "Kevin Odhiambo", "Kotlin · Online", null),
    )

// A long name and supporting line, to check the row at 200% font.
private val previewLongMember =
    InviteCandidate(
        MemberId("nyambura"),
        "Nyambura Wanjiku-Kamau of the Nairobi Kotlin community",
        "Kotlin Multiplatform and Compose Multiplatform · Nairobi chapter",
        null,
    )

private fun previewInvite(
    id: String,
    status: PanelInviteStatus,
) = PanelInvite(
    member = MemberSummary(MemberId(id), id, id, null, tags = emptyList()),
    status = status,
    role = PanelRole.Panelist,
    expiresAt = previewExpiry,
    sync = SyncStatus.Synced,
)

/** One InviteSpeakerBody preview state. */
internal data class InviteSpeakerSample(
    val state: InviteSpeakerUiState,
    val results: InviteResults,
)

private class InviteSpeakerPreviewProvider : PreviewParameterProvider<InviteSpeakerSample> {
    private val onePanelist = listOf(previewInvite("brian", PanelInviteStatus.Pending))

    override val values: Sequence<InviteSpeakerSample> =
        sequenceOf(
            // 435:46269 (and 443:49197 in dark)
            InviteSpeakerSample(
                InviteSpeakerUiState(query = "a", panel = onePanelist),
                InviteResults.Found(previewMembers),
            ),
            // 441:46683
            InviteSpeakerSample(InviteSpeakerUiState(query = "zzz", panel = onePanelist), InviteResults.Empty),
            // 443:49150
            InviteSpeakerSample(
                InviteSpeakerUiState(query = "a", panel = onePanelist, inviteFailed = true),
                InviteResults.Found(previewMembers),
            ),
            InviteSpeakerSample(InviteSpeakerUiState(query = "a", panel = onePanelist), InviteResults.Loading),
            InviteSpeakerSample(InviteSpeakerUiState(panel = onePanelist), InviteResults.Idle),
            InviteSpeakerSample(
                InviteSpeakerUiState(query = "a", panel = onePanelist, inviting = setOf(MemberId("wanjiru"))),
                InviteResults.Found(previewMembers),
            ),
            InviteSpeakerSample(InviteSpeakerUiState(query = "a", panel = onePanelist), InviteResults.Failed(offline = true)),
            InviteSpeakerSample(InviteSpeakerUiState(query = "a", panel = onePanelist), InviteResults.Failed(offline = false)),
            InviteSpeakerSample(
                InviteSpeakerUiState(
                    query = "a",
                    panel = listOf(previewInvite("nyambura", PanelInviteStatus.Pending)),
                    inviting = setOf(MemberId("kevin")),
                ),
                InviteResults.Found(listOf(previewLongMember) + previewMembers),
            ),
            InviteSpeakerSample(
                InviteSpeakerUiState(
                    query = "a",
                    panel = listOf("a", "b", "c", "d").map { previewInvite(it, PanelInviteStatus.Accepted) },
                ),
                InviteResults.Found(previewMembers),
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun InviteSpeakerSheetPreview(
    @PreviewParameter(InviteSpeakerPreviewProvider::class) sample: InviteSpeakerSample,
) {
    // core/ui has no sheet scene wrapper, so the sheet content sits in the component wrapper.
    ComponentPreviewWrapper {
        BottomSheetContent(
            title = stringResource(Android254Strings.TalksInviteTitle),
            onClose = {},
            closeContentDescription = stringResource(Android254Strings.TopBarClose),
        ) {
            InviteSpeakerBody(
                state = sample.state,
                results = sample.results,
                role = PanelRole.Panelist,
                onRoleChange = {},
                onEvent = {},
                onRetry = {},
            )
        }
    }
}
