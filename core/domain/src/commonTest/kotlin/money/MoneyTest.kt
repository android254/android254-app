package ke.kotlinke.android254.core.domain.money

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MoneyTest {
    @Test
    fun `zero shows as KES 0`() {
        assertEquals("KES 0", Money.ofShillings(0).toDisplayString())
    }

    @Test
    fun `999 shillings has no separator`() {
        assertEquals("KES 999", Money.ofShillings(999).toDisplayString())
    }

    @Test
    fun `1000 shillings gets a comma`() {
        assertEquals("KES 1,000", Money.ofShillings(1_000).toDisplayString())
    }

    @Test
    fun `1500 shillings groups thousands`() {
        assertEquals("KES 1,500", Money.ofShillings(1_500).toDisplayString())
    }

    @Test
    fun `one million shillings groups every three digits`() {
        assertEquals("KES 1,000,000", Money.ofShillings(1_000_000).toDisplayString())
    }

    @Test
    fun `1500 shillings and 50 cents shows two decimal places`() {
        assertEquals("KES 1,500.50", Money(150_050).toDisplayString())
    }

    @Test
    fun `5 cents pads the fraction to two digits`() {
        assertEquals("KES 0.05", Money(5).toDisplayString())
    }

    @Test
    fun `a negative amount gets a leading minus`() {
        assertEquals("-KES 1,500", Money.ofShillings(-1_500).toDisplayString())
    }

    @Test
    fun `a negative amount with cents keeps the minus in front`() {
        assertEquals("-KES 1,500.50", Money(-150_050).toDisplayString())
    }

    @Test
    fun `plus adds the cents of both amounts`() {
        val total = Money.ofShillings(1_000) + Money(50)

        assertEquals(Money(100_050), total)
    }

    @Test
    fun `ordering follows the amount`() {
        assertTrue(Money.ofShillings(999) < Money.ofShillings(1_000))
        assertTrue(Money.ofShillings(-1) < Money(0))
    }
}
