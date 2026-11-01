package ke.kotlinke.android254.core.local.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.database.android254DatabaseBuilder
import ke.kotlinke.android254.core.local.database.buildAndroid254Database
import ke.kotlinke.android254.core.local.preferences.createPreferencesDataStore
import ke.kotlinke.android254.core.local.preferences.preferencesPath
import ke.kotlinke.android254.core.local.secure.KeychainSecureStorage
import ke.kotlinke.android254.core.local.secure.SecureStorage
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * iOS bindings for [localModule]: the database, the preferences DataStore and [SecureStorage] backed by the Keychain.
 * There is no secure DataStore or AES/GCM cipher on iOS, since the Keychain holds the secrets.
 *
 * Unverified: not built or run on iOS, since Xcode is uninstalled on this machine.
 */
actual val localPlatformModule: Module =
    module {
        // Lambda, not a constructor reference: the builder is a function, not a constructor.
        single<Android254Database> { buildAndroid254Database(android254DatabaseBuilder()) }

        // Lambda: the file name is a string the path helper needs, which a constructor reference can't supply.
        single<DataStore<Preferences>>(preferencesDataStoreQualifier) {
            createPreferencesDataStore(preferencesPath("android254.preferences_pb"))
        }

        // Lambda, not a constructor reference: Koin would try to resolve the defaulted `service` parameter from the graph.
        single<SecureStorage> { KeychainSecureStorage() }
    }
