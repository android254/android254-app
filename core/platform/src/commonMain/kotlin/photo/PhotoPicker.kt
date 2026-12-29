package ke.kotlinke.android254.core.platform.photo

import androidx.compose.runtime.Composable
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult

internal const val PHOTO_PIXELS = 512
internal const val PHOTO_QUALITY_PERCENT = 90

fun interface PhotoPicker {
    fun pick()
}

@Composable
expect fun rememberPhotoPicker(onPicked: (DomainResult<ByteArray>) -> Unit): PhotoPicker

internal fun unreadablePhoto(): DomainResult<ByteArray> = DomainResult.Failure(DomainError.Validation(field = "photo", reason = "The picture can't be opened."))
