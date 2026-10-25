package ke.kotlinke.android254.core.domain.money

import kotlin.math.abs

/**
 * An amount of Kenyan shillings, stored as whole cents so that sums never drift. Negative amounts are allowed, for
 * refunds and balances. Use [toDisplayString] to show it; it doesn't depend on the device's locale, so the text is the
 * same on Android and iOS.
 *
 * @property cents the amount in cents of a shilling. 150000 is KES 1,500.00.
 */
data class Money(
    val cents: Long,
) : Comparable<Money> {
    /** Adds [other] to this amount. */
    operator fun plus(other: Money): Money = Money(cents + other.cents)

    /** Orders amounts by their value. */
    override fun compareTo(other: Money): Int = cents.compareTo(other.cents)

    /**
     * Formats the amount as `KES 1,500` for whole shillings or `KES 1,500.50` otherwise, with comma thousands
     * separators. Zero is `KES 0` and negatives get a leading minus, as in `-KES 1,500`.
     */
    fun toDisplayString(): String {
        // Work on the magnitude so the sign is printed once, in front of "KES".
        val whole = abs(cents / CENTS_PER_SHILLING)
        val fraction = abs(cents % CENTS_PER_SHILLING)
        val sign = "-".takeIf { cents < 0 }.orEmpty()
        val shillings = groupThousands(whole)
        val decimals =
            fraction
                .takeIf { it != 0L }
                ?.let { ".${it.toString().padStart(2, '0')}" }
                .orEmpty()
        return "${sign}KES $shillings$decimals"
    }

    companion object {
        private const val CENTS_PER_SHILLING = 100L

        /** Creates an amount from whole shillings, so `ofShillings(1_500)` is KES 1,500.00. */
        fun ofShillings(shillings: Long): Money = Money(shillings * CENTS_PER_SHILLING)

        private fun groupThousands(value: Long): String {
            val digits = value.toString()
            val builder = StringBuilder()
            digits.forEachIndexed { index, char ->
                if (index > 0 && (digits.length - index) % 3 == 0) {
                    builder.append(',')
                }
                builder.append(char)
            }
            return builder.toString()
        }
    }
}
