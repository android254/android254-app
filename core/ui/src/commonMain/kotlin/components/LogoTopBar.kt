package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

@Composable
fun LogoTopBar(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val spacing = Android254Theme.spacing
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Android254Theme.sizes.topBarHeight)
            .padding(horizontal = spacing.screenMargin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
    ) {
        AppLogo()
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(spacing.space4),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            if (LocalStagingBuild.current) {
                StatusBadge(
                    label = stringResource(Android254Strings.TopBarStaging),
                    tone = StatusBadgeTone.Warning,
                )
            }
        }
        actions()
    }
}

@Android254ComponentPreviews
@Composable
private fun LogoTopBarPreview() {
    ComponentPreviewWrapper {
        LogoTopBar(title = "Android254")
    }
}

@Android254ComponentPreviews
@Composable
private fun LogoTopBarActionPreview() {
    ComponentPreviewWrapper {
        LogoTopBar(title = "Profile") {
            IconButton(icon = Android254Icons.Notifications, contentDescription = "Notifications", onClick = {})
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun LogoTopBarStagingPreview() {
    ComponentPreviewWrapper {
        CompositionLocalProvider(LocalStagingBuild provides true) {
            LogoTopBar(title = "Android254") {
                IconButton(icon = Android254Icons.Notifications, contentDescription = "Notifications", onClick = {})
            }
        }
    }
}
