package ke.kotlinke.android254.core.platform.calendar

import ke.kotlinke.android254.core.domain.events.Event

interface IcsCalendarFileBuilder {
    fun build(event: Event): String
}
