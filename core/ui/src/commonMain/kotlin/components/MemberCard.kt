package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

/**
 * A member in the People you should meet row, on Android254Card at a fixed width (Figma: MemberCard).
 *
 * It shows the [avatarUrl] photo, or the initials of [name] while there's no photo, then the [overline] (the member's
 * first tag, in the primary mono overline style; omitted when null), the [name] over up to two lines, and the
 * [sharedTopics] line. The Connect button is a full-width Tonal button. When [connected] it reads "Connected", shows a
 * check and is disabled. When [requested] it reads "Requested", shows a clock and is disabled. [onConnect] runs when
 * Connect is tapped.
 *
 * The name, overline and shared-topics text merge into one TalkBack item, separate from the button. The row is a
 * fixed width. By default the card wraps its content. To keep cards level, a caller puts them in a non-lazy `Row` with
 * `Modifier.height(IntrinsicSize.Max)` and sets [fillHeight], which stretches the card and pins the button to the
 * bottom. Only set [fillHeight] when the parent's height is fixed or intrinsic: in a parent that's merely bounded, the
 * card expands to fill it. Don't use a lazy row for this: lazy layouts can't be asked for intrinsic sizes and crash.
 */
@Composable
fun MemberCard(
    name: String,
    overline: String?,
    sharedTopics: String,
    connected: Boolean,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier,
    avatarUrl: String? = null,
    fillHeight: Boolean = false,
    requested: Boolean = false,
) {
    MemberCardLayout(
        name = name,
        overline = overline,
        sharedTopics = sharedTopics,
        connected = connected,
        requested = requested,
        onConnect = onConnect,
        modifier = modifier,
        fillHeight = fillHeight,
        avatar = { Avatar(name = name, model = avatarUrl, size = AvatarSize.MD) },
    )
}

/**
 * [MemberCard] with the avatar supplied by the caller. The public card passes Coil's Avatar. Previews pass a flat Painter
 * instead, since they never reach Coil.
 */
@Composable
internal fun MemberCardLayout(
    name: String,
    overline: String?,
    sharedTopics: String,
    connected: Boolean,
    requested: Boolean,
    onConnect: () -> Unit,
    modifier: Modifier,
    fillHeight: Boolean = false,
    avatar: @Composable () -> Unit,
) {
    val spacing = Android254Theme.spacing
    val colorScheme = MaterialTheme.colorScheme
    val mono = Android254Theme.monoTypography

    val heightModifier =
        if (fillHeight) {
            Modifier.fillMaxHeight()
        } else {
            Modifier
        }
    Android254Card(modifier.width(Android254Theme.sizes.memberCardWidth).then(heightModifier)) {
        Column(
            heightModifier,
            verticalArrangement =
                if (fillHeight) {
                    Arrangement.SpaceBetween
                } else {
                    Arrangement.spacedBy(spacing.space12)
                },
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(spacing.space8),
            ) {
                avatar()
                if (overline != null) {
                    Text(
                        text = overline,
                        style = mono.overline,
                        color = colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = sharedTopics,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val label =
                when {
                    connected -> Android254Strings.MemberConnected
                    requested -> Android254Strings.MemberRequested
                    else -> Android254Strings.MemberConnect
                }
            Button(
                text = stringResource(label),
                onClick = onConnect,
                modifier = Modifier.fillMaxWidth(),
                style = ButtonStyle.Tonal,
                enabled = !connected && !requested,
                leadingIcon =
                    when {
                        connected -> Android254Icons.Check
                        requested -> Android254Icons.Schedule
                        else -> null
                    },
            )
        }
    }
}

/**
 * One MemberCard sample: a member's [name], [overline], [sharedTopics] line and [connected] state. [hasPhoto] draws a
 * flat Painter in place of the initials, since previews never reach Coil.
 */
data class MemberCardSample(
    val name: String,
    val overline: String?,
    val sharedTopics: String,
    val connected: Boolean,
    val requested: Boolean,
    val hasPhoto: Boolean,
)

class MemberCardPreviewProvider : PreviewParameterProvider<MemberCardSample> {
    override val values: Sequence<MemberCardSample> =
        sequenceOf(
            MemberCardSample(
                name = "Achieng Odhiambo",
                overline = "MENTOR",
                sharedTopics = "4 shared topics · Compose, KMP",
                connected = false,
                requested = false,
                hasPhoto = true,
            ),
            MemberCardSample(
                name = "Kevin Mutua",
                overline = "SPEAKER",
                sharedTopics = "3 shared topics · KMP, Ktor",
                connected = false,
                requested = false,
                hasPhoto = false,
            ),
            MemberCardSample(
                name = "Wanjiku Njeri",
                overline = "KMP SPECIALIST",
                sharedTopics = "4 shared topics · Compose, KMP",
                connected = true,
                requested = false,
                hasPhoto = false,
            ),
            MemberCardSample(
                name = "Achieng Otieno",
                overline = "MENTOR",
                sharedTopics = "2 shared topics · Ktor",
                connected = false,
                requested = true,
                hasPhoto = false,
            ),
            MemberCardSample(
                name = "Nyambura Wanjiku Kamau-Mbugua Njoroge",
                overline = "GDE · MENTOR",
                sharedTopics = "12 shared topics · Compose, KMP, Ktor, Testing",
                connected = false,
                requested = false,
                hasPhoto = false,
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun MemberCardFixedHeightPreview() {
    ComponentPreviewWrapper {
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MemberCard("Kevin Mutua", "SPEAKER", "3 shared topics", false, onConnect = {}, fillHeight = true)
            MemberCard("Nyambura Wanjiku Kamau-Mbugua Njoroge", "GDE · MENTOR", "12 shared topics · Compose, KMP, Ktor", false, onConnect = {}, fillHeight = true)
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun MemberCardPreview(
    @PreviewParameter(MemberCardPreviewProvider::class) sample: MemberCardSample,
) {
    ComponentPreviewWrapper {
        if (sample.hasPhoto) {
            MemberCardLayout(
                name = sample.name,
                overline = sample.overline,
                sharedTopics = sample.sharedTopics,
                connected = sample.connected,
                requested = sample.requested,
                onConnect = {},
                modifier = Modifier,
                avatar = {
                    // Previews draw a flat theme colour through the Painter overload, so they never reach Coil.
                    Avatar(
                        name = sample.name,
                        image = ColorPainter(MaterialTheme.colorScheme.outlineVariant),
                        size = AvatarSize.MD,
                    )
                },
            )
        } else {
            MemberCard(
                name = sample.name,
                overline = sample.overline,
                sharedTopics = sample.sharedTopics,
                connected = sample.connected,
                requested = sample.requested,
                onConnect = {},
            )
        }
    }
}
