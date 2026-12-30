package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.platform.vibration.VibrationPattern
import ke.kotlinke.android254.core.platform.vibration.VibrationService

class FakeVibrationService : VibrationService {
    private val patterns = mutableListOf<VibrationPattern>()

    val played: List<VibrationPattern>
        get() = patterns.toList()

    var failWith: DomainError? = null

    override fun vibrate(pattern: VibrationPattern): DomainResult<Boolean> {
        failWith?.let { return DomainResult.Failure(it) }
        patterns += pattern
        return DomainResult.Success(true)
    }
}
