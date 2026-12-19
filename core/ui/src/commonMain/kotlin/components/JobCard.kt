package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import coil3.compose.SubcomposeAsyncImage
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val REMOTE_OK_TAG = "Remote OK"

/** The tone of a JobCard tag: [highlightedTag] reads as Success ("Remote OK"), and every other tag is Neutral. */
internal fun jobTagTone(
    tag: String,
    highlightedTag: String?,
): StatusBadgeTone =
    if (tag == highlightedTag) {
        StatusBadgeTone.Success
    } else {
        StatusBadgeTone.Neutral
    }

/**
 * A job listing on Android254Card: the company logo, the job [title], the [companyLine], a row of [tags] (the one equal
 * to [highlightedTag] is Success, the rest are Neutral), the mono [salary] and the [postedAge].
 *
 * The bookmark is an IconButton in the top corner, with [saved] as its selected state. TalkBack announces it as selected
 * or not selected, through IconButton's toggle semantics. It's its own node, so it's separate from the card. The rest of the card is one button, and [onClick] runs when it's tapped. [logo] fills
 * the logo tile when there's one, else Coil loads [logoUrl] into it. Without either, or while the URL loads or if it fails, [logoInitials] are drawn instead. The logo is decorative, because the
 * company name is in the text.
 *
 * [featuredLabel], when set, sits above the header in the primary mono overline style with a star. [verified] adds a
 * check after the company line, described as "Verified company". With the defaults the card has neither.
 *
 * [logoModifier] goes on the logo tile and [titleModifier] on the title, so a caller can mark them (for example with
 * `sharedMorph`) without this component knowing about it.
 */
@Composable
fun JobCard(
    title: String,
    companyLine: String,
    tags: List<String>,
    highlightedTag: String?,
    salary: String,
    postedAge: String,
    saved: Boolean,
    onToggleSave: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    logo: Painter? = null,
    logoUrl: String? = null,
    logoInitials: String,
    featuredLabel: String? = null,
    verified: Boolean = false,
    logoModifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val shapes = Android254Theme.shapes
    val colorScheme = MaterialTheme.colorScheme
    val mono = Android254Theme.monoTypography
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val overlay = colorScheme.onSurface.copy(alpha = Android254StateLayer.PRESSED_OPACITY)

    Android254Card(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .stateLayer(overlay, active = pressed, shapes.tile)
                    .focusRing(focused, shapes.tile)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    ),
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                if (featuredLabel != null) {
                    Row(
                        Modifier
                            // Keeps the label clear of the bookmark in the top corner.
                            .padding(end = Android254Sizes.touchMin),
                        horizontalArrangement = Arrangement.spacedBy(spacing.space4),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(Android254Icons.Star),
                            contentDescription = null,
                            modifier = Modifier.size(Android254Sizes.iconSm),
                            tint = colorScheme.primary,
                        )
                        Text(
                            text = featuredLabel,
                            style = mono.overline,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.space12)) {
                    JobLogoTile(logo = logo, logoUrl = logoUrl, initials = logoInitials, modifier = logoModifier)
                    Column(
                        Modifier
                            .weight(1f)
                            // Keeps the title clear of the bookmark in the top corner.
                            .padding(end = Android254Sizes.touchMin),
                        verticalArrangement = Arrangement.spacedBy(spacing.space2),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                            modifier = titleModifier,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.space4),
                        ) {
                            Text(
                                text = companyLine,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (verified) {
                                Icon(
                                    painter = painterResource(Android254Icons.CheckCircle),
                                    contentDescription = stringResource(Android254Strings.JobVerified),
                                    modifier = Modifier.size(Android254Sizes.iconSm),
                                    tint = colorScheme.primary,
                                )
                            }
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                    verticalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    tags.forEach { tag ->
                        StatusBadge(label = tag, tone = jobTagTone(tag, highlightedTag))
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    Text(
                        text = salary,
                        style = mono.meta,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = postedAge,
                        style = mono.meta,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            IconButton(
                icon =
                    if (saved) {
                        Android254Icons.BookmarkFilled
                    } else {
                        Android254Icons.Bookmark
                    },
                contentDescription = stringResource(Android254Strings.JobSave),
                onClick = onToggleSave,
                modifier = Modifier.align(Alignment.TopEnd),
                style = IconButtonStyle.Standard,
                selected = saved,
            )
        }
    }
}

/** The 48dp company logo tile: the [logo] cropped to fill it, or the [initials] on tertiaryContainer. */
@Composable
private fun JobLogoTile(
    logo: Painter?,
    logoUrl: String?,
    initials: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier
            .size(Android254Sizes.logoTile)
            .clip(MaterialTheme.shapes.medium)
            .background(colorScheme.tertiaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val initialsText = @Composable {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onTertiaryContainer,
                maxLines = 1,
            )
        }
        when {
            logo != null -> {
                Image(
                    painter = logo,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }

            logoUrl != null -> {
                SubcomposeAsyncImage(
                    model = logoUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    loading = { Box(Modifier.fillMaxSize(), Alignment.Center) { initialsText() } },
                    error = { Box(Modifier.fillMaxSize(), Alignment.Center) { initialsText() } },
                )
            }

            else -> {
                initialsText()
            }
        }
    }
}

/** One JobCard sample: saved or not. Each sample has a flat logo colour and a company tile of initials. */
data class JobCardSample(
    val saved: Boolean,
)

class JobCardPreviewProvider : PreviewParameterProvider<JobCardSample> {
    override val values: Sequence<JobCardSample> =
        sequenceOf(
            JobCardSample(saved = false),
            JobCardSample(saved = true),
        )
}

@Android254ComponentPreviews
@Composable
private fun JobCardPreview(
    @PreviewParameter(JobCardPreviewProvider::class) sample: JobCardSample,
) {
    ComponentPreviewWrapper {
        JobCard(
            title = "Senior Android Engineer (KMP)",
            companyLine = "Safaricom · Nairobi",
            tags = listOf(REMOTE_OK_TAG, "Full-time", "Kotlin"),
            highlightedTag = REMOTE_OK_TAG,
            salary = "KES 450K – 600K / MO",
            postedAge = "2D AGO",
            saved = sample.saved,
            onToggleSave = {},
            onClick = {},
            logoInitials = "SF",
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun JobCardWithLogoPreview() {
    ComponentPreviewWrapper {
        JobCard(
            title = "Android Developer",
            companyLine = "Kasha Health · Remote",
            tags = listOf("Contract"),
            highlightedTag = null,
            salary = "Competitive",
            postedAge = "5H AGO",
            saved = false,
            onToggleSave = {},
            onClick = {},
            logo = ColorPainter(MaterialTheme.colorScheme.primary),
            logoInitials = "KH",
        )
    }
}

/** A featured job from a verified company: the star label above the header and the check after the company line. */
@Android254ComponentPreviews
@Composable
private fun JobCardFeaturedVerifiedPreview() {
    ComponentPreviewWrapper {
        JobCard(
            title = "Senior Android Engineer, KMP",
            companyLine = "Kasha Health · Nairobi, hybrid",
            tags = listOf("Hybrid", "Contract", "KMP"),
            highlightedTag = null,
            salary = "KES 350K – 450K / MO",
            postedAge = "3D AGO",
            saved = false,
            onToggleSave = {},
            onClick = {},
            logoInitials = "KH",
            featuredLabel = "FEATURED · COMMUNITY SPONSOR",
            verified = true,
        )
    }
}

/** A JobCard whose bookmark toggles its own saved state. The bookmark is the only control that changes. */
@Composable
private fun JobCardBookmarkDemo() {
    var saved by remember { mutableStateOf(false) }
    JobCard(
        title = "Senior Android Engineer (KMP)",
        companyLine = "Safaricom · Nairobi",
        tags = listOf(REMOTE_OK_TAG, "Full-time", "Kotlin"),
        highlightedTag = REMOTE_OK_TAG,
        salary = "KES 450K – 600K / MO",
        postedAge = "2D AGO",
        saved = saved,
        onToggleSave = { saved = !saved },
        onClick = {},
        logoInitials = "SF",
    )
}

/** Tap the bookmark to save the job. Its icon swaps with a bounce, and the colours fade. */
@Android254ComponentPreviews
@Composable
private fun JobCardBookmarkInteractivePreview() {
    ComponentPreviewWrapper {
        JobCardBookmarkDemo()
    }
}

/** The same bookmark toggle under reduce motion. The icon and colours snap. */
@Android254ComponentPreviews
@Composable
private fun JobCardBookmarkReduceMotionPreview() {
    ComponentPreviewWrapper {
        CompositionLocalProvider(LocalReduceMotion provides true) {
            JobCardBookmarkDemo()
        }
    }
}
