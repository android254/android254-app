package ke.kotlinke.android254.core.local.di

import org.koin.core.module.Module

/**
 * The platform bindings that [localModule] includes: the database, the preferences DataStore and the [SecureStorage]
 * implementation. Android and iOS each provide the actual.
 */
expect val localPlatformModule: Module
