package ke.kotlinke.android254.core.domain.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class EatTest {
    @Test
    fun `20 59 59 UTC is still the same EAT date`() {
        val instant = Instant.parse("2027-01-22T20:59:59Z")

        assertEquals(LocalDate(2027, 1, 22), instant.toEatDate())
    }

    @Test
    fun `21 00 00 UTC is the next EAT date`() {
        val instant = Instant.parse("2027-01-22T21:00:00Z")

        assertEquals(LocalDate(2027, 1, 23), instant.toEatDate())
    }

    @Test
    fun `06 00 UTC is 09 00 in EAT`() {
        val instant = Instant.parse("2027-01-22T06:00:00Z")

        assertEquals(LocalDateTime(2027, 1, 22, 9, 0, 0), instant.toEatDateTime())
    }
}
