package ke.kotlinke.android254.core.platform.share

import android.content.Context
import android.content.Intent

/**
 * Starts an `ACTION_SEND` chooser with `text/plain`. The context is the application context, so the chooser needs
 * `FLAG_ACTIVITY_NEW_TASK`.
 */
class AndroidShareService(
    private val context: Context,
) : ShareService {
    override fun shareText(text: String) {
        val send =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
        val chooser =
            Intent.createChooser(send, null).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(chooser)
    }
}
