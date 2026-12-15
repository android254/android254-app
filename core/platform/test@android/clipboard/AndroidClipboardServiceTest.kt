package ke.kotlinke.android254.core.platform.clipboard

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.domain.result.DomainResult
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidClipboardServiceTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    private val service = AndroidClipboardService(context)

    @Test
    fun aSensitiveCopyHoldsTheTextAndTheSensitiveExtra() {
        val result = service.copyText(LABEL, PASSWORD, sensitive = true)

        val clip = clipboard.primaryClip
        assertEquals(DomainResult.Success(true), result)
        assertEquals(PASSWORD, clip?.getItemAt(0)?.text.toString())
        assertTrue(clip?.description?.extras?.getBoolean(SENSITIVE_EXTRA) == true)
    }

    @Test
    fun aPlainCopyHoldsTheTextWithoutTheSensitiveExtra() {
        val result = service.copyText(LABEL, PASSWORD)

        val clip = clipboard.primaryClip
        assertEquals(DomainResult.Success(true), result)
        assertEquals(PASSWORD, clip?.getItemAt(0)?.text.toString())
        assertFalse(clip?.description?.extras?.getBoolean(SENSITIVE_EXTRA) == true)
    }

    private companion object {
        const val LABEL = "Wi-Fi password"
        const val PASSWORD = "welcome-254"
        const val SENSITIVE_EXTRA = "android.content.extra.IS_SENSITIVE"
    }
}
