package ke.kotlinke.android254.core.local.di

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.database.RoomTransactionRunner
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * Koin bindings for the local storage layer: the [Android254Database], each DAO, and [AppPreferences].
 *
 * The platform pieces (the database builder, the DataStore wrappers and the [SecureStorage] implementation) come from
 * [localPlatformModule]. The app must load both modules, and the Android side needs a `Context` binding.
 */
val localModule: Module =
    module {
        includes(localPlatformModule)

        // DAOs are accessors on the database, so each is bound from a function reference on Android254Database.
        singleOf(Android254Database::venueDao)
        singleOf(Android254Database::eventDao)
        singleOf(Android254Database::sessionDao)
        singleOf(Android254Database::myAttendanceDao)
        singleOf(Android254Database::remoteKeyDao)
        singleOf(Android254Database::chapterTopicDao)
        singleOf(Android254Database::memberDao)
        singleOf(Android254Database::jobDao)
        singleOf(Android254Database::connectionDao)
        singleOf(Android254Database::pendingConnectionRequestDao)
        singleOf(Android254Database::notificationDao)
        singleOf(Android254Database::talkSubmissionDao)
        singleOf(Android254Database::memberActivityDao)
        singleOf(::AppPreferences)
        singleOf(::RoomTransactionRunner) { bind<DatabaseTransactionRunner>() }
    }
