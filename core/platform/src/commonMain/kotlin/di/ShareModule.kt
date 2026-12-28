package ke.kotlinke.android254.core.platform.di

import org.koin.core.module.Module

/** The `ShareService` binding for this platform. Android and iOS each bind their own implementation. */
internal expect fun shareModule(): Module
