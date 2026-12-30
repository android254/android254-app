package ke.kotlinke.android254.core.platform.vibration

import ke.kotlinke.android254.core.domain.result.DomainResult
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType

class IosVibrationService : VibrationService {
    override fun vibrate(pattern: VibrationPattern): DomainResult<Boolean> {
        UINotificationFeedbackGenerator().notificationOccurred(pattern.toFeedbackType())
        return DomainResult.Success(true)
    }

    private fun VibrationPattern.toFeedbackType(): UINotificationFeedbackType =
        when (this) {
            VibrationPattern.Accepted -> UINotificationFeedbackType.UINotificationFeedbackTypeSuccess
            VibrationPattern.NeedsAttention -> UINotificationFeedbackType.UINotificationFeedbackTypeError
        }
}
