package ke.kotlinke.android254.feature.jobs.impl.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import ke.kotlinke.android254.core.domain.community.JobResponsibility
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.motion.SharedMorphKind
import ke.kotlinke.android254.core.ui.motion.sharedMorph
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.jobs.impl.jobLogoKey
import ke.kotlinke.android254.feature.jobs.impl.jobTitleKey
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ke.kotlinke.android254.core.ui.components.SponsorRow as SponsorRowItem

/**
 * The company logo, the title, the company line with the Verified check, the tags and the meta line. With [jobId], the
 * logo and title take part in the shared-element morph from the board's card.
 */
@Composable
internal fun JobDetailHeader(
    title: String,
    company: String,
    logoUrl: String?,
    companyLine: String,
    verified: Boolean,
    tags: List<String>,
    highlightedTag: String?,
    metaLine: String,
    modifier: Modifier = Modifier,
    jobId: JobId? = null,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        Avatar(
            name = company,
            size = AvatarSize.LG,
            model = logoUrl,
            modifier = Modifier.sharedMorph(jobId?.let(::jobLogoKey), SharedMorphKind.Bounds),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.sharedMorph(jobId?.let(::jobTitleKey), SharedMorphKind.Text),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.space4)) {
            Text(
                text = companyLine,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (verified) {
                Icon(
                    painter = painterResource(Android254Icons.CheckCircle),
                    contentDescription = stringResource(Android254Strings.JobVerified),
                    modifier = Modifier.size(Android254Theme.sizes.iconSm),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
            verticalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            tags.forEach { tag ->
                StatusBadge(
                    label = tag,
                    tone =
                        if (tag == highlightedTag) {
                            StatusBadgeTone.Success
                        } else {
                            StatusBadgeTone.Neutral
                        },
                )
            }
        }
        Text(text = metaLine, style = Android254Theme.monoTypography.meta, color = MaterialTheme.colorScheme.primary)
    }
}

/** The note shown once applications have closed, with the Browse similar roles action. */
@Composable
internal fun JobClosedNote(
    company: String,
    onBrowseSimilar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        InlineNote(
            title = stringResource(Android254Strings.JobsDetailClosedTitle),
            text = stringResource(Android254Strings.JobsDetailClosedBody, company),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            text = stringResource(Android254Strings.JobsDetailBrowseSimilar),
            onClick = onBrowseSimilar,
            style = ButtonStyle.Text,
        )
    }
}

/** A titled paragraph, such as About the role. */
@Composable
internal fun JobTextSection(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        SectionHeader(title = title)
        Text(text = body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** What you'll do: one checked row per responsibility. */
@Composable
internal fun JobResponsibilitiesSection(
    responsibilities: List<JobResponsibility>,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        SectionHeader(
            title = stringResource(Android254Strings.JobsDetailResponsibilities),
            modifier = Modifier.padding(horizontal = spacing.screenMargin),
        )
        responsibilities.forEach { item ->
            ListItem(
                headline = item.title,
                supporting = item.detail,
                leading = { ListItemIcon(icon = Android254Icons.Check) },
            )
        }
    }
}

/** The job's stack as neutral badges. */
@Composable
internal fun JobStackSection(
    topics: List<Topic>,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.space12),
    ) {
        SectionHeader(title = stringResource(Android254Strings.JobsDetailStack))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
            verticalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            topics.forEach { StatusBadge(label = it.name) }
        }
    }
}

/** About the company, with the sponsor row for a featured job. */
@Composable
internal fun JobCompanySection(
    company: String,
    about: String?,
    sponsor: SponsorRow?,
    onOpenSponsor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.space12)) {
        if (about != null) {
            JobTextSection(title = stringResource(Android254Strings.JobsDetailAboutCompany, company), body = about)
        }
        if (sponsor != null) {
            SponsorRowItem(
                label = stringResource(Android254Strings.JobsDetailSponsorLabel),
                name = sponsor.name,
                roleLine = stringResource(Android254Strings.JobsDetailSponsorRole),
                onClick = onOpenSponsor,
            )
        }
    }
}

/** Placeholder blocks in the shape of the header card and two rows. */
@Composable
internal fun JobDetailSkeleton(modifier: Modifier = Modifier) {
    val spacing = Android254Theme.spacing
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.space12),
    ) {
        Skeleton(Modifier.fillMaxWidth(SKELETON_WIDE).height(spacing.space24))
        Skeleton(Modifier.fillMaxWidth(SKELETON_MEDIUM).height(spacing.space16))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
            repeat(SKELETON_TAGS) { Skeleton(Modifier.size(spacing.space32), shape = Android254Theme.shapes.pill) }
        }
        Skeleton(Modifier.fillMaxWidth().height(spacing.space48), shape = Android254Theme.shapes.pill)
        repeat(SKELETON_ROWS) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space16)) {
                Skeleton(Modifier.size(spacing.space40))
                Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    Skeleton(Modifier.fillMaxWidth(SKELETON_MEDIUM).height(spacing.space12))
                    Skeleton(Modifier.fillMaxWidth().height(spacing.space12))
                }
            }
        }
    }
}

private const val SKELETON_WIDE = 0.8f
private const val SKELETON_MEDIUM = 0.5f
private const val SKELETON_TAGS = 3
private const val SKELETON_ROWS = 2
