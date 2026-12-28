package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.domain.events.SavedSessionRepository
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okio.IOException

internal class SavedSessionRepositoryImpl(
    private val appPreferences: AppPreferences,
) : SavedSessionRepository {
    override val savedSessionIds: Flow<Set<SessionId>> =
        appPreferences.savedSessionIds.map { ids -> ids.mapTo(mutableSetOf(), ::SessionId) }

    override suspend fun setSaved(
        id: SessionId,
        saved: Boolean,
    ): DomainResult<Boolean> =
        try {
            appPreferences.setSessionSaved(id.value, saved)
            DomainResult.Success(true)
        } catch (e: IOException) {
            DomainResult.Failure(DomainError.Unknown(e.message))
        }
}
