package ke.kotlinke.android254.core.local.database

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class InstantConverterTest {
    private val converter = InstantConverter()

    @Test
    fun instantRoundTripsAtMillisecondPrecision() {
        val instant = Instant.fromEpochMilliseconds(1_767_225_600_123L)

        val restored = converter.toInstant(converter.fromInstant(instant))

        assertEquals(instant, restored)
    }

    @Test
    fun instantBeforeEpochRoundTrips() {
        val instant = Instant.fromEpochMilliseconds(-86_400_000L)

        val restored = converter.toInstant(converter.fromInstant(instant))

        assertEquals(instant, restored)
    }

    @Test
    fun nullRoundTripsToNull() {
        val restored = converter.toInstant(converter.fromInstant(null))

        assertNull(restored)
    }
}
