package ke.kotlinke.android254.feature.people.impl.connectionrequests

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.MenuItem
import ke.kotlinke.android254.core.ui.components.OverflowMenuButton
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_NAME = "Brian Mwangi"
private const val PREVIEW_AGE = "2h"

@Composable
fun ConnectionRequestCard(
    name: String,
    avatarUrl: String?,
    age: String,
    headline: String?,
    sharedTopicsLine: String?,
    note: String?,
    onAccept: () -> Unit,
    onIgnore: () -> Unit,
    modifier: Modifier = Modifier,
    onReport: (() -> Unit)? = null,
    onBlock: (() -> Unit)? = null,
    title: String? = null,
    busy: Boolean = false,
) {
    val spacing = Android254Theme.spacing
    val colorScheme = MaterialTheme.colorScheme
    val firstName = name.substringBefore(' ')
    val menuItems =
        listOfNotNull(
            onReport?.let { MenuItem(stringResource(Android254Strings.PeopleRequestReport), it) },
            onBlock?.let {
                MenuItem(stringResource(Android254Strings.PeopleRequestBlock, firstName), it, destructive = true)
            },
        )
    Android254Card(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.space12)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(name = name, model = avatarUrl, size = AvatarSize.MD)
                Column(Modifier.weight(1f)) {
                    if (title != null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Text(
                                text = age,
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (headline != null) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (menuItems.isNotEmpty()) {
                    OverflowMenuButton(items = menuItems)
                }
            }
            if (sharedTopicsLine != null) {
                Text(
                    text = sharedTopicsLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (note != null) {
                Text(
                    text = "“$note”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(colorScheme.surfaceContainerHigh, RoundedCornerShape(spacing.space12))
                            .padding(spacing.space12),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                Button(
                    text = stringResource(Android254Strings.PeopleRequestIgnore),
                    onClick = onIgnore,
                    style = ButtonStyle.Outlined,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    text = stringResource(Android254Strings.PeopleRequestAccept),
                    onClick = onAccept,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

internal data class ConnectionRequestSample(
    val name: String,
    val note: String?,
    val titled: Boolean,
    val busy: Boolean,
)

private class ConnectionRequestPreviewProvider : PreviewParameterProvider<ConnectionRequestSample> {
    private val previewNote = "Hi Zawadi, I enjoyed your Compose talk. Would you be up for pairing on a Ktor + KMP side project?"

    override val values: Sequence<ConnectionRequestSample> =
        sequenceOf(
            ConnectionRequestSample(PREVIEW_NAME, previewNote, titled = false, busy = false),
            ConnectionRequestSample("Wanjiru Kamau", null, titled = false, busy = false),
            ConnectionRequestSample(
                "Wanjiru Muthoni-Wambugu Kamau-Njoroge",
                previewNote,
                titled = false,
                busy = false,
            ),
            ConnectionRequestSample(PREVIEW_NAME, previewNote, titled = true, busy = false),
            ConnectionRequestSample(PREVIEW_NAME, previewNote, titled = false, busy = true),
        )
}

@Android254ComponentPreviews
@Composable
private fun ConnectionRequestCardPreview(
    @PreviewParameter(ConnectionRequestPreviewProvider::class) sample: ConnectionRequestSample,
) {
    ComponentPreviewWrapper {
        ConnectionRequestCard(
            name = sample.name,
            avatarUrl = null,
            age = PREVIEW_AGE,
            headline = "Backend developer, Nairobi",
            sharedTopicsLine = "3 topics in common · Ktor, KMP, Testing",
            note = sample.note,
            onAccept = {},
            onIgnore = {},
            onReport = {},
            onBlock = {},
            title =
                if (sample.titled) {
                    stringResource(Android254Strings.PeopleRequestWantsToConnect, "Brian", PREVIEW_AGE)
                } else {
                    null
                },
            busy = sample.busy,
        )
    }
}
