package ke.kotlinke.android254.feature.ratings.impl.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import ke.kotlinke.android254.core.domain.ratings.models.CommentStatusDomain
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.StatTile
import ke.kotlinke.android254.core.ui.components.StatTileTone
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackAnswer
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackBar
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackComment
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackEvent
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackResults
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val PERCENT = 100
private const val LARGE_FONT_SCALE = 1.5f

@Composable
internal fun FeedbackNumbers(results: FeedbackResults) {
    val spacing = Android254Theme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space12)) {
        if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
            FeedbackTiles(results, Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                FeedbackTiles(results, Modifier.weight(1f))
            }
        }
        results.firstMeetupCount?.takeIf { it > 0 }?.let { count ->
            Text(
                text = pluralStringResource(Android254Strings.FeedbackFirstMeetup, count, count),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FeedbackTiles(
    results: FeedbackResults,
    modifier: Modifier,
) {
    StatTile(
        value = results.average,
        label = stringResource(Android254Strings.FeedbackAverage),
        modifier = modifier,
        tone = StatTileTone.Primary,
    )
    StatTile(
        value = results.ratingCount.toString(),
        label = stringResource(Android254Strings.FeedbackRatings),
        modifier = modifier,
    )
    StatTile(
        value = results.attendedCount.toString(),
        label = stringResource(Android254Strings.FeedbackAttended),
        modifier = modifier,
    )
}

@Composable
internal fun FeedbackBars(results: FeedbackResults) {
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16)) {
        SectionHeader(
            title = stringResource(Android254Strings.FeedbackHowRated),
            overline = pluralStringResource(Android254Strings.FeedbackRatingsOverline, results.ratingCount, results.ratingCount).uppercase(),
        )
        results.bars.forEach { FeedbackBarRow(it) }
    }
}

@Composable
private fun FeedbackBarRow(bar: FeedbackBar) {
    val spacing = Android254Theme.spacing
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(bar.answer.label()),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(Android254Strings.FeedbackPercent, (bar.share * PERCENT).roundToInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(spacing.space8)
                .clip(Android254Theme.shapes.pill)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(bar.share)
                    .fillMaxHeight()
                    .clip(Android254Theme.shapes.pill)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
        Text(
            text = pluralStringResource(Android254Strings.FeedbackPeople, bar.people, bar.people),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun FeedbackAnswer.label(): StringResource =
    when (this) {
        FeedbackAnswer.LovedIt -> Android254Strings.FeedbackLovedIt
        FeedbackAnswer.Good -> Android254Strings.FeedbackGood
        FeedbackAnswer.Okay -> Android254Strings.FeedbackOkay
        FeedbackAnswer.Meh -> Android254Strings.FeedbackMeh
    }

@Composable
internal fun FeedbackComments(
    comments: List<FeedbackComment>,
    savingCommentId: String?,
    onEvent: (FeedbackEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(
            title = stringResource(Android254Strings.FeedbackWhatSaid),
            overline = pluralStringResource(Android254Strings.FeedbackCommentsOverline, comments.size, comments.size).uppercase(),
        )
        if (comments.isEmpty()) {
            Text(
                text = stringResource(Android254Strings.FeedbackNoComments),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        comments.forEach { comment ->
            Android254Card(modifier = Modifier.fillMaxWidth(), elevated = false) {
                Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
                    Text(
                        text = stringResource(Android254Strings.FeedbackQuote, comment.text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    comment.status?.let { status ->
                        CommentScreening(
                            status = status,
                            saving = savingCommentId == comment.id,
                            enabled = savingCommentId == null,
                            onScreen = { show -> onEvent(FeedbackEvent.CommentScreened(comment.id, show)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentScreening(
    status: CommentStatusDomain,
    saving: Boolean,
    enabled: Boolean,
    onScreen: (Boolean) -> Unit,
) {
    StatusBadge(
        label =
            when {
                saving -> stringResource(Android254Strings.FeedbackCommentSaving)
                status == CommentStatusDomain.Pending -> stringResource(Android254Strings.FeedbackCommentPending)
                status == CommentStatusDomain.Approved -> stringResource(Android254Strings.FeedbackCommentApproved)
                else -> stringResource(Android254Strings.FeedbackCommentHidden)
            },
        tone =
            when {
                saving -> StatusBadgeTone.Neutral
                status == CommentStatusDomain.Pending -> StatusBadgeTone.Warning
                status == CommentStatusDomain.Approved -> StatusBadgeTone.Success
                else -> StatusBadgeTone.Neutral
            },
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        if (status != CommentStatusDomain.Approved) {
            Button(
                text = stringResource(Android254Strings.FeedbackCommentShow),
                onClick = { onScreen(true) },
                style = ButtonStyle.Tonal,
                enabled = enabled,
            )
        }
        if (status != CommentStatusDomain.Hidden) {
            Button(
                text = stringResource(Android254Strings.FeedbackCommentHide),
                onClick = { onScreen(false) },
                style = ButtonStyle.Outlined,
                enabled = enabled,
            )
        }
    }
}
