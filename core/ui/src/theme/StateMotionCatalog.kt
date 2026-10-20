package ke.kotlinke.android254.core.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.Switch
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper

/**
 * The shared state layers and colour fades, live. A Button, a Chip, a Card and a ListItem sit under an Enabled
 * switch. Press a control to watch its state layer fade in and out, Tab to a control to watch its focus ring fade,
 * and flip Enabled to watch the controls' colours fade between their enabled and disabled states. Under reduce motion
 * (the platform setting) every fade snaps.
 */
@Composable
fun StateMotionCatalog() {
    var enabled by rememberSaveable { mutableStateOf(true) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = Android254Theme.spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.stackGap),
    ) {
        item(key = "enabled") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Enabled",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }
        }
        item(key = "button") {
            Button(text = "Button", onClick = {}, enabled = enabled)
        }
        item(key = "chip") {
            Chip(label = "Chip", onClick = {}, style = ChipStyle.Filter, enabled = enabled)
        }
        item(key = "card") {
            Android254Card(
                modifier = Modifier.fillMaxWidth(),
                onClick =
                    if (enabled) {
                        ({})
                    } else {
                        null
                    },
            ) {
                Text(
                    text = "Card",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        item(key = "list-item") {
            ListItem(
                headline = "ListItem",
                supporting = "Pressable when enabled",
                onClick =
                    if (enabled) {
                        ({})
                    } else {
                        null
                    },
            )
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun StateMotionCatalogPreview() {
    ComponentPreviewWrapper {
        StateMotionCatalog()
    }
}
