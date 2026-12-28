package ke.kotlinke.android254.core.data.sync

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.TestSynchronizer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SnapshotSyncTest {
    private val synchronizer = TestSynchronizer(DirectTransactionRunner)

    @Test
    fun newAndChangedItemsAreStored() =
        runTest {
            val store = LocalItems(Item("a", "old name"))

            val ok = store.sync(listOf(Item("a", "new name"), Item("b", "added")))

            assertTrue(ok)
            assertEquals(mapOf("a" to "new name", "b" to "added"), store.contents())
        }

    @Test
    fun aLocalIdMissingFromTheSnapshotIsDeleted() =
        runTest {
            val store = LocalItems(Item("a", "kept"), Item("b", "gone"))

            val ok = store.sync(listOf(Item("a", "kept")))

            assertTrue(ok)
            assertEquals(mapOf("a" to "kept"), store.contents())
        }

    @Test
    fun aFailedFetchReturnsFalseAndWritesNothing() =
        runTest {
            val store = LocalItems(Item("a", "kept"), Item("b", "untouched"))

            val ok = store.sync(fetch = { throw IllegalStateException("network down") })

            assertFalse(ok)
            assertEquals(mapOf("a" to "kept", "b" to "untouched"), store.contents())
        }

    @Test
    fun anUpdaterThatThrowsReturnsFalse() =
        runTest {
            val store = LocalItems(Item("a", "kept"))

            val ok =
                synchronizer.snapshotSync(
                    snapshotFetcher = { listOf(Item("b", "new")) },
                    localIdReader = { store.ids() },
                    idSelector = { it.id },
                    modelUpdater = { throw IllegalStateException("disk full") },
                    modelDeleter = { store.delete(it) },
                )

            assertFalse(ok)
        }

    @Test
    fun anEmptySnapshotChangesNothingAndSucceeds() =
        runTest {
            val store = LocalItems(Item("a", "kept"), Item("b", "kept too"))

            val ok = store.sync(listOf())

            assertTrue(ok)
            assertEquals(mapOf("a" to "kept", "b" to "kept too"), store.contents())
        }

    private suspend fun LocalItems.sync(
        remote: List<Item> = emptyList(),
        fetch: suspend () -> List<Item> = { remote },
    ): Boolean =
        synchronizer.snapshotSync(
            snapshotFetcher = fetch,
            localIdReader = { ids() },
            idSelector = { it.id },
            modelUpdater = { upsert(it) },
            modelDeleter = { delete(it) },
        )

    private data class Item(
        val id: String,
        val name: String,
    )

    /** A local table held in memory, keyed by ID. */
    private class LocalItems(
        vararg items: Item,
    ) {
        private val rows = linkedMapOf<String, String>().apply { items.forEach { put(it.id, it.name) } }

        fun ids(): List<String> = rows.keys.toList()

        fun upsert(items: List<Item>) {
            items.forEach { rows[it.id] = it.name }
        }

        fun delete(ids: List<String>) {
            ids.forEach { rows.remove(it) }
        }

        fun contents(): Map<String, String> = rows.toMap()
    }
}
