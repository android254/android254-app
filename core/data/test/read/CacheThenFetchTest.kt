package ke.kotlinke.android254.core.data.read

import ke.kotlinke.android254.core.data.support.awaitUntil
import ke.kotlinke.android254.core.data.support.quietPeriod
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class CacheThenFetchTest {
    @Test
    fun cachedThenFreshGivesCachedThenFresh() =
        runTest {
            val cache = MutableStateFlow<String?>("cached")

            val emitted =
                emissions(
                    cacheThenFetch(cache, { NetworkResult.Success("fresh") }, { cache.value = it }),
                    expectedCount = 2,
                )

            assertEquals(
                listOf(DomainResult.Success("cached"), DomainResult.Success("fresh")),
                emitted,
            )
        }

    @Test
    fun noCacheThenFreshGivesFreshOnly() =
        runTest {
            val cache = MutableStateFlow<String?>(null)

            val emitted =
                emissions(
                    cacheThenFetch(cache, { NetworkResult.Success("fresh") }, { cache.value = it }),
                    expectedCount = 1,
                )

            assertEquals(listOf(DomainResult.Success("fresh")), emitted)
        }

    @Test
    fun cachedThenUnreachableGivesCachedOnly() =
        runTest {
            val cache = MutableStateFlow<String?>("cached")

            val emitted =
                emissions(
                    cacheThenFetch<String, String>(
                        cache,
                        { NetworkResult.Failure(NetworkError.Unreachable) },
                        { cache.value = it },
                    ),
                    expectedCount = 1,
                )

            assertEquals(listOf(DomainResult.Success("cached")), emitted)
        }

    @Test
    fun noCacheThenNotFoundGivesNotFound() =
        runTest {
            val cache = MutableStateFlow<String?>(null)

            val emitted =
                emissions(
                    cacheThenFetch<String, String>(
                        cache,
                        { NetworkResult.Failure(NetworkError.NotFound) },
                        { cache.value = it },
                    ),
                    expectedCount = 1,
                )

            assertEquals(listOf(DomainResult.Failure(DomainError.NotFound)), emitted)
        }

    @Test
    fun cachedThenUnauthorizedEndsWithUnauthorized() =
        runTest {
            val cache = MutableStateFlow<String?>("cached")

            val emitted =
                emissions(
                    cacheThenFetch<String, String>(
                        cache,
                        { NetworkResult.Failure(NetworkError.Unauthorized) },
                        { cache.value = it },
                    ),
                    expectedCount = 2,
                )

            assertEquals(
                listOf(DomainResult.Success("cached"), DomainResult.Failure(DomainError.Unauthorized)),
                emitted,
            )
        }

    @Test
    fun listVariantWithFailureGivesOnlyTheCachedList() =
        runTest {
            val cache = MutableStateFlow(listOf("a", "b"))

            val emitted =
                emissions(
                    cacheThenFetchList<String, List<String>>(
                        cache,
                        { NetworkResult.Failure(NetworkError.Unreachable) },
                        { cache.value = it },
                    ),
                    expectedCount = 1,
                )

            assertEquals(listOf(listOf("a", "b")), emitted)
        }

    /**
     * Collects [flow] on `Dispatchers.Default` in the background, since the flow's work runs off the test scheduler. Waits
     * until [expectedCount] items arrive, then a quiet period so any extra emission would show up. Returns the items.
     */
    private suspend fun <T> TestScope.emissions(
        flow: Flow<T>,
        expectedCount: Int,
    ): List<T> {
        val items = MutableStateFlow<List<T>>(emptyList())
        backgroundScope.launch(Dispatchers.Default) {
            flow.collect { value -> items.update { it + value } }
        }
        awaitUntil { items.value.size >= expectedCount }
        quietPeriod()
        return items.value
    }
}
