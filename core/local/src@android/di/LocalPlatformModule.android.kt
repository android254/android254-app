package ke.kotlinke.android254.core.local.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.database.android254DatabaseBuilder
import ke.kotlinke.android254.core.local.database.buildAndroid254Database
import ke.kotlinke.android254.core.local.preferences.createPreferencesDataStore
import ke.kotlinke.android254.core.local.preferences.preferencesPath
import ke.kotlinke.android254.core.local.secure.AesGcmCipher
import ke.kotlinke.android254.core.local.secure.EncryptedSecureStorage
import ke.kotlinke.android254.core.local.secure.SecureStorage
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Android bindings for [localModule]: the database, the preferences and secure DataStores, the AES/GCM cipher and
 * [SecureStorage]. The app must bind a `Context`, which the file paths and the database builder resolve from.
 */
actual val localPlatformModule: Module =
    module {
        // Lambda, not a constructor reference: the builder and the file paths are functions, and each needs the Context.
        single<Android254Database> { buildAndroid254Database(android254DatabaseBuilder(get<Context>())) }

        // Lambda: the file name is a string the path helper needs, which a constructor reference can't supply.
        single<DataStore<Preferences>>(preferencesDataStoreQualifier) {
            createPreferencesDataStore(preferencesPath(get<Context>(), "android254.preferences_pb"))
        }

        // Lambda: the DataStore file name is a string, and the DataStore parameter needs the secure qualifier.
        single<DataStore<Preferences>>(secureDataStoreQualifier) {
            createPreferencesDataStore(preferencesPath(get<Context>(), "android254.secure.preferences_pb"))
        }

        // Lambda: the key alias is a string the constructor can't take as a reference, since AesGcmCipher has two constructors.
        single { AesGcmCipher("android254.secure") }

        // Lambda: the DataStore parameter needs the secure qualifier, which a constructor reference can't express.
        single<SecureStorage> { EncryptedSecureStorage(get<DataStore<Preferences>>(secureDataStoreQualifier), get()) }
    }
