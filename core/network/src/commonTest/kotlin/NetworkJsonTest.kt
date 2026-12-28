package ke.kotlinke.android254.core.network

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class NetworkJsonTest {
    @Test
    fun `an unknown extra field is ignored`() {
        val decoded =
            NetworkJson.decodeFromString<Sample>(
                """{"name":"Nairobi","startsAt":"2027-01-22T18:00:00Z","date":"2027-01-23","extra":42}""",
            )

        assertEquals("Nairobi", decoded.name)
    }

    @Test
    fun `a sealed type picks its subclass from the type discriminator`() {
        val decoded = NetworkJson.decodeFromString<Waitlist>("""{"type":"WAITLISTED","position":3}""")

        assertEquals(Waitlist.Waitlisted(position = 3), decoded)
    }

    @Test
    fun `an ISO-8601 UTC string decodes to the instant`() {
        val decoded =
            NetworkJson.decodeFromString<Sample>(
                """{"name":"x","startsAt":"2027-01-22T18:00:00Z","date":"2027-01-23"}""",
            )

        assertEquals(Instant.parse("2027-01-22T18:00:00Z"), decoded.startsAt)
    }

    @Test
    fun `a YYYY-MM-DD string decodes to the local date`() {
        val decoded =
            NetworkJson.decodeFromString<Sample>(
                """{"name":"x","startsAt":"2027-01-22T18:00:00Z","date":"2027-01-23"}""",
            )

        assertEquals(LocalDate(2027, 1, 23), decoded.date)
    }

    @Test
    fun `a missing nullable field decodes to null`() {
        val decoded =
            NetworkJson.decodeFromString<Sample>(
                """{"name":"x","startsAt":"2027-01-22T18:00:00Z","date":"2027-01-23"}""",
            )

        assertNull(decoded.note)
    }
}

@Serializable
private data class Sample(
    val name: String,
    val startsAt: Instant,
    val date: LocalDate,
    val note: String?,
)

@Serializable
private sealed interface Waitlist {
    @Serializable
    @SerialName("WAITLISTED")
    data class Waitlisted(
        val position: Int,
    ) : Waitlist

    @Serializable
    @SerialName("CONFIRMED")
    data object Confirmed : Waitlist
}
