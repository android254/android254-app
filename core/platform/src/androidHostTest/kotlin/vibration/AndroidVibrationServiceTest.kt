package ke.kotlinke.android254.core.platform.vibration

import android.app.Application
import android.content.Context
import android.os.VibrationAttributes
import android.os.VibratorManager
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidVibrationServiceTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val vibrator =
        shadowOf((context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator)
    private val service = AndroidVibrationService(context)

    @Test
    fun acceptedIsOneLongBuzz() {
        val result = service.vibrate(VibrationPattern.Accepted)

        assertEquals(DomainResult.Success(true), result)
        assertEquals(400, vibrator.milliseconds)
        assertEquals(VibrationAttributes.USAGE_ALARM, lastUsage())
    }

    @Test
    fun needsAttentionIsTwoShortBuzzes() {
        val result = service.vibrate(VibrationPattern.NeedsAttention)

        assertEquals(DomainResult.Success(true), result)
        assertContentEquals(longArrayOf(0, 150, 120, 150), vibrator.pattern)
        assertEquals(VibrationAttributes.USAGE_ALARM, lastUsage())
    }

    @Test
    fun aPhoneThatCantVibrateIsAFailure() {
        vibrator.setHasVibrator(false)

        assertEquals(DomainResult.Failure(DomainError.NotFound), service.vibrate(VibrationPattern.Accepted))
    }

    private fun lastUsage(): Int = (vibrator.vibrationAttributesFromLastVibration as VibrationAttributes).usage
}
