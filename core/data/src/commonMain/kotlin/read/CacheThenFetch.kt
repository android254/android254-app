package ke.kotlinke.android254.core.data.read

import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch

/**
 * Reads a single item cache-first. The flow emits, in order:
 *
 * 1. `Success(cached)` for each non-null value [cached] emits. Null values are skipped.
 * 2. Once the cache has made its first read, [fetch] runs once for this collection.
 * 3. On a successful fetch, [store] saves the value. The cache then emits the fresh value as `Success(fresh)`.
 * 4. On a failed fetch, a mapped `Failure` is emitted in two cases only:
 *    - the error is [DomainError.Unauthorized], which is always emitted, or
 *    - the cache has not emitted a non-null value, so there is nothing to show instead.
 *    Any other failure with a cached value emits nothing more.
 *
 * The flow stays open after the fetch, because [cached] keeps emitting while the cache changes.
 */
internal fun <T, D> cacheThenFetch(
    cached: Flow<T?>,
    fetch: suspend () -> NetworkResult<D>,
    store: suspend (D) -> Unit,
): Flow<DomainResult<T>> =
    channelFlow {
        val cacheRead = CompletableDeferred<Unit>()
        val cacheHasValue = MutableStateFlow(false)

        launch { readCache(cached, cacheRead, cacheHasValue) }
        launch {
            cacheRead.await()
            fetchOnce(fetch, store, cacheHasValue)
        }
    }

/**
 * Emits the cached list and stores fresh lists from [fetch]. It never fails: every failure is ignored, so the list
 * stays on what the cache already holds. An empty cached list is still emitted.
 */
internal fun <T, D> cacheThenFetchList(
    cached: Flow<List<T>>,
    fetch: suspend () -> NetworkResult<D>,
    store: suspend (D) -> Unit,
): Flow<List<T>> =
    cacheThenFetch<List<T>, D>(cached, fetch, store).mapNotNull { result ->
        when (result) {
            is DomainResult.Success -> result.value
            is DomainResult.Failure -> null
        }
    }

private suspend fun <T> ProducerScope<DomainResult<T>>.readCache(
    cached: Flow<T?>,
    cacheRead: CompletableDeferred<Unit>,
    cacheHasValue: MutableStateFlow<Boolean>,
) {
    cached
        .onCompletion { cacheRead.complete(Unit) }
        .collect { value ->
            if (value != null) {
                cacheHasValue.value = true
                send(DomainResult.Success(value))
            }
            cacheRead.complete(Unit)
        }
}

private suspend fun <T, D> ProducerScope<DomainResult<T>>.fetchOnce(
    fetch: suspend () -> NetworkResult<D>,
    store: suspend (D) -> Unit,
    cacheHasValue: MutableStateFlow<Boolean>,
) {
    when (val result = fetch()) {
        is NetworkResult.Success -> {
            store(result.value)
        }

        is NetworkResult.Failure -> {
            val error = result.error.toDomainError()
            if (error == DomainError.Unauthorized || !cacheHasValue.value) {
                send(DomainResult.Failure(error))
            }
        }
    }
}
