package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

data class MenuItem(
    val label: String,
    val onClick: () -> Unit,
    val destructive: Boolean = false,
)

@Composable
fun OverflowMenuButton(
    items: List<MenuItem>,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(modifier) {
        IconButton(
            icon = Android254Icons.MoreVert,
            contentDescription = stringResource(Android254Strings.MoreOptions),
            onClick = { expanded = true },
        )
        Menu(
            expanded = expanded,
            onDismiss = { expanded = false },
            items = items,
        )
    }
}

@Composable
fun Menu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    items: List<MenuItem>,
    modifier: Modifier = Modifier,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        MenuContent(
            items = items,
            onItemClick = { item ->
                onDismiss()
                item.onClick()
            },
        )
    }
}

@Composable
fun MenuContent(
    items: List<MenuItem>,
    onItemClick: (MenuItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier
            .widthIn(min = sizes.menuMinWidth, max = sizes.menuMaxWidth)
            .padding(vertical = spacing.space8),
    ) {
        items.forEach { item ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = sizes.touchMin)
                    .clickable(role = Role.Button, onClick = { onItemClick(item) })
                    .padding(horizontal = spacing.space16),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color =
                        if (item.destructive) {
                            colorScheme.error
                        } else {
                            colorScheme.onSurface
                        },
                )
            }
        }
    }
}

private val menuSamples: List<List<MenuItem>> =
    listOf(
        listOf(
            MenuItem(label = "Report", onClick = {}),
            MenuItem(label = "Block Brian", onClick = {}, destructive = true),
        ),
        listOf(
            MenuItem(label = "Share profile", onClick = {}),
            MenuItem(label = "Report", onClick = {}),
            MenuItem(label = "Block Wanjiku", onClick = {}, destructive = true),
        ),
    )

class MenuPreviewProvider : PreviewParameterProvider<List<MenuItem>> {
    override val values: Sequence<List<MenuItem>> = menuSamples.asSequence()
}

@Android254ComponentPreviews
@Composable
private fun MenuContentPreview(
    @PreviewParameter(MenuPreviewProvider::class) items: List<MenuItem>,
) {
    ComponentPreviewWrapper {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
        ) {
            MenuContent(items = items, onItemClick = {})
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun OverflowMenuButtonPreview() {
    ComponentPreviewWrapper {
        OverflowMenuButton(
            items = menuSamples.first(),
        )
    }
}
