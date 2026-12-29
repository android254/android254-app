package ke.kotlinke.android254.core.ui.components

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DateTimePickersTest {
    @Test
    fun aDateComesBackUnchangedFromThePicker() {
        listOf(LocalDate(2027, 3, 20), LocalDate(2028, 2, 29), LocalDate(1969, 12, 31)).forEach { date ->
            assertEquals(date, date.toUtcMillis().toLocalDate())
        }
    }

    @Test
    fun anyMomentOfADayIsThatDay() {
        val lastMillisecond = LocalDate(2027, 3, 21).toUtcMillis() - 1

        assertEquals(LocalDate(2027, 3, 20), lastMillisecond.toLocalDate())
    }
}
