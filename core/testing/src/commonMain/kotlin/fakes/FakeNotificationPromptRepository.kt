package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.notifications.NotificationPromptRepository
import ke.kotlinke.android254.core.domain.result.DomainResult

class FakeNotificationPromptRepository(
    private var shown: Boolean = false,
) : NotificationPromptRepository {
    override suspend fun wasShown(): DomainResult<Boolean> = DomainResult.Success(shown)

    override suspend fun markShown(): DomainResult<Boolean> {
        shown = true
        return DomainResult.Success(true)
    }
}
