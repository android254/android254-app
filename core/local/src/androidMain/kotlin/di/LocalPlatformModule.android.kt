package ke.kotlinke.android254.core.local.di

import android.content.Context
import ke.kotlinke.android254.core.local.database.android254DatabaseBuilder
import ke.kotlinke.android254.core.local.database.buildAndroid254Database
import ke.kotlinke.android254.core.local.preferences.AppPreferencesDataStore
import ke.kotlinke.android254.core.local.preferences.createPreferencesDataStore
import ke.kotlinke.android254.core.local.preferences.preferencesPath
import ke.kotlinke.android254.core.local.secure.AesGcmCipher
import ke.kotlinke.android254.core.local.secure.EncryptedSecureStorage
import ke.kotlinke.android254.core.local.secure.SecureDataStore
import ke.kotlinke.android254.core.local.secure.SecureStorage
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Builds the app preferences wrapper over its own file under the app's files directory. */
private fun appPreferencesDataStore(context: Context): AppPreferencesDataStore = AppPreferencesDataStore(createPreferencesDataStore(preferencesPath(context, "android254.preferences_pb")))

/** Builds the secure wrapper over a separate file, so ciphertext never shares a file with app preferences. */
private fun secureDataStore(context: Context): SecureDataStore = SecureDataStore(createPreferencesDataStore(preferencesPath(context, "android254.secure.preferences_pb")))

/**
 * Android bindings for [localModule]: the database, the preferences and secure DataStore wrappers, the AES/GCM cipher and
 * [SecureStorage]. The app must bind a `Context`, which the database builder and the file paths resolve from.
 */
actual val localPlatformModule: Module =
    module {
        factoryOf(::android254DatabaseBuilder)
        singleOf(::buildAndroid254Database)
        singleOf(::appPreferencesDataStore)
        singleOf(::secureDataStore)

        // Lambda: the key alias is a string, and AesGcmCipher has two constructors, so a function reference is ambiguous.
        single { AesGcmCipher("android254.secure") }
        singleOf(::EncryptedSecureStorage) { bind<SecureStorage>() }
    }
