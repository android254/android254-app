package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.calendar.AndroidCalendarService
import ke.kotlinke.android254.core.platform.calendar.CalendarService
import ke.kotlinke.android254.core.platform.calendar.IcsCalendarFileBuilder
import ke.kotlinke.android254.core.platform.calendar.IcsCalendarFileBuilderImpl
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal actual fun calendarModule(): Module =
    module {
        singleOf(::IcsCalendarFileBuilderImpl) { bind<IcsCalendarFileBuilder>() }
        singleOf(::AndroidCalendarService) { bind<CalendarService>() }
    }
