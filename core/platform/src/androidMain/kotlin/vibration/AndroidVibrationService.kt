package ke.kotlinke.android254.core.platform.vibration

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult

class AndroidVibrationService(
    private val context: Context,
) : VibrationService {
    override fun vibrate(pattern: VibrationPattern): DomainResult<Boolean> =
        try {
            val vibrator = vibrator()
            if (vibrator.hasVibrator()) {
                vibrator.play(pattern.toEffect())
                DomainResult.Success(true)
            } else {
                DomainResult.Failure(DomainError.NotFound)
            }
        } catch (exception: Exception) {
            DomainResult.Failure(DomainError.Unknown(exception.message))
        }

    private fun vibrator(): Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

    private fun Vibrator.play(effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        }
    }

    private fun VibrationPattern.toEffect(): VibrationEffect =
        when (this) {
            VibrationPattern.Accepted -> VibrationEffect.createOneShot(LONG_BUZZ_MILLIS, VibrationEffect.DEFAULT_AMPLITUDE)
            VibrationPattern.NeedsAttention -> VibrationEffect.createWaveform(TWO_SHORT_BUZZES_MILLIS, NO_REPEAT)
        }

    private companion object {
        const val LONG_BUZZ_MILLIS = 400L
        val TWO_SHORT_BUZZES_MILLIS = longArrayOf(0, 150, 120, 150)
        const val NO_REPEAT = -1
    }
}
