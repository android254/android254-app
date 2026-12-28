package ke.kotlinke.android254.core.domain.common

/**
 * A related list shown on a model, with only the first few items loaded and the full count kept.
 *
 * `core/data` picks the cap for each read, so [items] can be a preview of a longer list. [totalCount] is always read
 * from Room: a count of the stored link rows, or a count column saved from the parent payload when only a preview is
 * stored. It is never computed from [items].
 *
 * @property items the loaded items, up to the cap that the read chose.
 * @property totalCount how many items the full list has.
 */
data class CappedList<out T>(
    val items: List<T>,
    val totalCount: Int,
) {
    init {
        require(totalCount >= items.size) { "The total count cannot be smaller than the loaded items" }
    }

    /** How many items are in the full list but not in [items]. Never below 0. */
    val remaining: Int = totalCount - items.size
}
