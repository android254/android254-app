package ke.kotlinke.android254.core.local.di

import ke.kotlinke.android254.core.local.database.android254DatabaseBuilder
import ke.kotlinke.android254.core.local.database.buildAndroid254Database
import ke.kotlinke.android254.core.local.preferences.AppPreferencesDataStore
import ke.kotlinke.android254.core.local.preferences.createPreferencesDataStore
import ke.kotlinke.android254.core.local.preferences.preferencesPath
import ke.kotlinke.android254.core.local.secure.KeychainSecureStorage
import ke.kotlinke.android254.core.local.secure.SecureStorage
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Builds the app preferences wrapper over its file in the documents directory. */
private fun appPreferencesDataStore(): AppPreferencesDataStore = AppPreferencesDataStore(createPreferencesDataStore(preferencesPath("android254.preferences_pb")))

/**
 * iOS bindings for [localModule]: the database, the preferences DataStore wrapper and [SecureStorage] backed by the
 * Keychain. There is no secure DataStore or AES/GCM cipher on iOS, since the Keychain holds the secrets.
 *
 * Unverified: not built or run on iOS, since Xcode is uninstalled on this machine.
 */
actual val localPlatformModule: Module =
    module {
        factoryOf(::android254DatabaseBuilder)
        singleOf(::buildAndroid254Database)
        singleOf(::appPreferencesDataStore)
        singleOf(::KeychainSecureStorage) { bind<SecureStorage>() }
    }
