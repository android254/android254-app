package ke.kotlinke.android254.feature.profile.impl.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.result.isNetworkFailure
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal data class ProfileTalks(
    val items: List<ProfileTalk> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false,
    val offline: Boolean = false,
)

internal data class ProfileTalk(
    val id: TalkSubmissionId,
    val title: String,
    val format: TalkFormat,
    val status: TalkSubmissionStatus,
)

internal fun LazyPagingItems<TalkSubmission>.toProfileTalks(): ProfileTalks =
    ProfileTalks(
        items =
            (0 until itemCount).mapNotNull { index ->
                this[index]?.let { ProfileTalk(id = it.id, title = it.title, format = it.format, status = it.status) }
            },
        loading = loadState.refresh is LoadState.Loading,
        failed = loadState.refresh is LoadState.Error,
        offline = (loadState.refresh as? LoadState.Error)?.error?.isNetworkFailure() == true,
    )

@Composable
internal fun ProfileTalksSection(
    talks: ProfileTalks,
    onAllTalksClick: () -> Unit,
    onTalkClick: (TalkSubmissionId) -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        SectionHeader(
            title = stringResource(Android254Strings.ProfileTalks),
            actionLabel = stringResource(Android254Strings.ProfileAllTalks),
            onAction = onAllTalksClick,
        )
        when {
            talks.items.isNotEmpty() -> {
                talks.items.forEach { talk -> TalkRow(talk = talk, onClick = { onTalkClick(talk.id) }) }
            }

            talks.loading -> {
                SkeletonListItem()
            }

            talks.failed -> {
                InlineNote(
                    text = failureText(talks.offline, whenOffline = Android254Strings.ProfileTalksError),
                    tone = InlineNoteTone.Error,
                    actionLabel = stringResource(Android254Strings.ProfileTryAgain),
                    onAction = onRetryClick,
                )
            }

            else -> {
                InlineNote(
                    title = stringResource(Android254Strings.ProfileNoTalksTitle),
                    text = stringResource(Android254Strings.ProfileNoTalksBody),
                )
            }
        }
    }
}

@Composable
private fun TalkRow(
    talk: ProfileTalk,
    onClick: () -> Unit,
) {
    ListItem(
        headline = talk.title.ifBlank { stringResource(Android254Strings.ProfileTalkUntitled) },
        modifier = Modifier.bleed(Android254Theme.spacing.screenMargin),
        overline = stringResource(talk.status.label()),
        supporting =
            stringResource(
                Android254Strings.ProfileTalkMeta,
                stringResource(talk.format.label()),
                talk.format.minutes,
            ),
        leading = { ListItemIcon(icon = talk.status.icon()) },
        trailing = {
            Icon(
                painter = painterResource(Android254Icons.ChevronRight),
                contentDescription = null,
                modifier = Modifier.size(Android254Theme.sizes.iconMd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        onClick = onClick,
    )
}

private fun TalkSubmissionStatus.label(): StringResource =
    when (this) {
        is TalkSubmissionStatus.Draft -> Android254Strings.ProfileTalkDraft
        is TalkSubmissionStatus.Submitted -> Android254Strings.ProfileTalkSubmitted
        is TalkSubmissionStatus.Accepted -> Android254Strings.ProfileTalkAccepted
        is TalkSubmissionStatus.Declined -> Android254Strings.ProfileTalkDeclined
    }

private fun TalkSubmissionStatus.icon(): DrawableResource =
    when (this) {
        is TalkSubmissionStatus.Draft -> Android254Icons.Edit
        is TalkSubmissionStatus.Submitted -> Android254Icons.Schedule
        is TalkSubmissionStatus.Accepted -> Android254Icons.CheckCircle
        is TalkSubmissionStatus.Declined -> Android254Icons.Info
    }

private fun TalkFormat.label(): StringResource =
    when (this) {
        TalkFormat.Lightning -> Android254Strings.TalksFormatLightning
        TalkFormat.FullSession -> Android254Strings.TalksFormatFull
        TalkFormat.Workshop -> Android254Strings.TalksFormatWorkshop
        TalkFormat.Panel -> Android254Strings.TalksFormatPanel
    }

@Android254ComponentPreviews
@Composable
private fun ProfileTalksSectionPreview() {
    ComponentPreviewWrapper {
        ProfileTalksSection(talks = ProfilePreviewData.talks, onAllTalksClick = {}, onTalkClick = {}, onRetryClick = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun ProfileNoTalksPreview() {
    ComponentPreviewWrapper {
        ProfileTalksSection(talks = ProfileTalks(), onAllTalksClick = {}, onTalkClick = {}, onRetryClick = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun ProfileTalksErrorPreview() {
    ComponentPreviewWrapper {
        ProfileTalksSection(talks = ProfileTalks(failed = true), onAllTalksClick = {}, onTalkClick = {}, onRetryClick = {})
    }
}
