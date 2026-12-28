package ke.kotlinke.android254.core.platform.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult

class AndroidClipboardService(
    private val context: Context,
) : ClipboardService {
    override fun copyText(
        label: String,
        text: String,
        sensitive: Boolean,
    ): DomainResult<Boolean> =
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText(label, text)
            if (sensitive) {
                clip.description.extras =
                    PersistableBundle().apply { putBoolean(SENSITIVE_EXTRA, true) }
            }
            clipboard.setPrimaryClip(clip)
            DomainResult.Success(true)
        } catch (exception: Exception) {
            DomainResult.Failure(DomainError.Unknown(exception.message))
        }

    private companion object {
        const val SENSITIVE_EXTRA = "android.content.extra.IS_SENSITIVE"
    }
}
