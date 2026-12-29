package ke.kotlinke.android254.core.platform.photo

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun rememberPhotoPicker(
    shape: PhotoShape,
    onPicked: (DomainResult<ByteArray>) -> Unit,
): PhotoPicker {
    val currentOnPicked by rememberUpdatedState(onPicked)
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    currentOnPicked(withContext(Dispatchers.IO) { croppedPhoto(resolver, uri, shape) })
                }
            }
        }
    return remember(launcher) {
        PhotoPicker { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    }
}
