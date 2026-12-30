package ke.kotlinke.android254.core.platform.vibration

import ke.kotlinke.android254.core.domain.result.DomainResult

interface VibrationService {
    fun vibrate(pattern: VibrationPattern): DomainResult<Boolean>
}

enum class VibrationPattern {
    Accepted,
    NeedsAttention,
}
