package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.events.SavedSessionRepository
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.events.ChangeSavedSession
import ke.kotlinke.android254.core.network.events.GetSavedSessions
import ke.kotlinke.android254.core.network.events.GetSessionSaveCount
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.IOException

internal class SavedSessionRepositoryImpl(
    private val appPreferences: AppPreferences,
    private val getSavedSessions: GetSavedSessions,
    private val changeSavedSession: ChangeSavedSession,
    private val getSessionSaveCount: GetSessionSaveCount,
    private val tokenStore: TokenStore,
) : SavedSessionRepository {
    private val calls = Mutex()

    override val savedSessionIds: Flow<Set<SessionId>> =
        channelFlow {
            launch { refresh() }
            appPreferences.savedSessionIds.collect { ids -> send(ids.mapTo(mutableSetOf(), ::SessionId)) }
        }

    override suspend fun setSaved(
        id: SessionId,
        saved: Boolean,
    ): DomainResult<Boolean> =
        try {
            appPreferences.setSessionSaved(id.value, saved)
            calls.withLock { sendUnsent() }
            DomainResult.Success(true)
        } catch (e: IOException) {
            DomainResult.Failure(DomainError.Unknown(e.message))
        }

    override suspend fun saveCount(id: SessionId): DomainResult<Int> = getSessionSaveCount(id.value).toDomainResult { it.count }

    private suspend fun refresh() {
        try {
            calls.withLock {
                val memberId = signedInMemberId()
                if (memberId != null && sendUnsent()) {
                    val result = getSavedSessions()
                    if (result is NetworkResult.Success && signedInMemberId() == memberId) {
                        appPreferences.replaceSentSessions(result.value.toSet())
                    }
                }
            }
        } catch (_: IOException) {
            return
        }
    }

    private suspend fun sendUnsent(): Boolean {
        if (signedInMemberId() == null) {
            return false
        }
        return appPreferences.unsentSessionIds.first().all { sendChange(it) }
    }

    private suspend fun sendChange(id: String): Boolean {
        val saved = id in appPreferences.savedSessionIds.first()
        val result = changeSavedSession(id, saved)
        when {
            result is NetworkResult.Success -> appPreferences.setSessionSent(id, saved)
            result is NetworkResult.Failure && result.error == NetworkError.NotFound -> appPreferences.removeSession(id)
            else -> return false
        }
        return true
    }

    private suspend fun signedInMemberId(): String? {
        tokenStore.awaitLoaded()
        return tokenStore.tokens.value
            ?.takeUnless { it.isAnonymous }
            ?.memberId
    }
}
