package ke.kotlinke.android254.core.ui.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.theme.Android254Theme

/** Theme, then a surface with a small inset so the component isn't cramped against the preview edges. */
@Composable
fun ComponentPreviewWrapper(content: @Composable () -> Unit) {
    Android254Theme {
        Surface {
            // 16.dp becomes Android254Theme.spacing.space16 in task 5.
            Box(Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

/** Theme, then a full-size surface with no padding, matching what a screen gets at runtime. */
@Composable
fun ScreenPreviewWrapper(content: @Composable () -> Unit) {
    Android254Theme {
        Surface(Modifier.fillMaxSize()) {
            content()
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun ComponentPreviewSample() {
    ComponentPreviewWrapper {
        Text("Component preview", style = MaterialTheme.typography.bodyLarge)
    }
}

@Android254ScreenPreviews
@Composable
private fun ScreenPreviewSample() {
    ScreenPreviewWrapper {
        Text("Screen preview", style = MaterialTheme.typography.bodyLarge)
    }
}
