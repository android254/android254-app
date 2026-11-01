package ke.kotlinke.android254.core.local.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import ke.kotlinke.android254.core.local.attendance.MyAttendanceDao
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.SessionDao
import ke.kotlinke.android254.core.local.events.VenueDao
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import org.koin.core.module.Module
import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Qualifies the preferences DataStore, so [AppPreferences] gets this one and not the secure DataStore. */
internal val preferencesDataStoreQualifier: Qualifier = named("preferences")

/** Qualifies the DataStore that holds the encrypted secure values on Android. */
internal val secureDataStoreQualifier: Qualifier = named("secure")

/**
 * Koin bindings for the local storage layer: the [Android254Database], each DAO, [AppPreferences] and [SecureStorage].
 *
 * The platform pieces (the database builder, DataStore file paths and the secure storage implementation) come from
 * [localPlatformModule]. The app must load both modules, and the Android side needs a `Context` binding.
 */
val localModule: Module =
    module {
        includes(localPlatformModule)

        // Accessor calls, not constructors: Room hands out each DAO from the database instance.
        single<VenueDao> { get<Android254Database>().venueDao() }
        single<EventDao> { get<Android254Database>().eventDao() }
        single<SessionDao> { get<Android254Database>().sessionDao() }
        single<MyAttendanceDao> { get<Android254Database>().myAttendanceDao() }

        // Lambda, not singleOf: the DataStore parameter needs the preferences qualifier, which a constructor reference can't express.
        single { AppPreferences(get<DataStore<Preferences>>(preferencesDataStoreQualifier)) }
    }
