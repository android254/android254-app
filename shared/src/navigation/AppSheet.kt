package ke.kotlinke.android254.navigation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.resources.Res
import ke.kotlinke.android254.resources.sheet_close
import org.jetbrains.compose.resources.stringResource

/**
 * The sheet container for `BottomSheetSceneStrategy`: an [Android254BottomSheet] around [content]. It has no header,
 * because the content brings its own heading. The close button, a swipe down and a scrim tap all call [onDismissRequest].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    Android254BottomSheet(
        onDismissRequest = onDismissRequest,
        title = null,
        closeContentDescription = stringResource(Res.string.sheet_close),
    ) {
        content()
    }
}
