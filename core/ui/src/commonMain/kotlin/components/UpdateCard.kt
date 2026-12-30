package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

@Composable
fun UpdateCard(
    text: String,
    sentAt: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Android254Card(modifier = modifier.fillMaxWidth(), elevated = false) {
        Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            Text(
                text = stringResource(Android254Strings.UpdateSentAt, sentAt),
                style = Android254Theme.monoTypography.meta,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(text = text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (actionLabel != null && onAction != null) {
                Button(text = actionLabel, onClick = onAction, style = ButtonStyle.Text)
            }
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun UpdateCardPreview() {
    ComponentPreviewWrapper {
        Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
            UpdateCard(text = "We’ve moved to Hall B, on the second floor.", sentAt = "23 Jan, 9:14 AM")
            UpdateCard(text = "Tea is ready next to reception.", sentAt = "23 Jan, 10:40 AM", actionLabel = "See all updates", onAction = {})
        }
    }
}
