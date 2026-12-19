package ke.kotlinke.android254.core.local.events

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VenueDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.venueDao()

    private val venue =
        VenueEntity(
            id = "kasha-hub",
            name = "Kasha Hub",
            address = "Kilimani, Nairobi",
            directions = "Second floor, past the stairs",
            wifiNetwork = "KashaGuest",
            wifiPassword = "welcome-2026",
            mapUrl = "https://maps.example.com/kasha-hub",
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertedVenueReadsBackEqual() =
        runTest {
            dao.upsert(venue)

            assertEquals(venue, dao.observe(venue.id).first())
        }

    @Test
    fun unknownIdEmitsNull() =
        runTest {
            assertNull(dao.observe("missing").first())
        }

    @Test
    fun secondUpsertWithSameIdReplacesFields() =
        runTest {
            dao.upsert(venue)
            val updated =
                venue.copy(
                    name = "Kasha Hub Annex",
                    directions = null,
                    wifiNetwork = null,
                    wifiPassword = null,
                )

            dao.upsert(updated)

            assertEquals(updated, dao.observe(venue.id).first())
        }
}
