package ke.kotlinke.android254.core.platform.di

import org.koin.dsl.module

/**
 * Koin bindings for `core/platform`. Empty for now. The app-wide Coil `ImageLoader` factory is installed directly by `App()`
 * (via `newImageLoader`), not bound here. Later tasks bind the QR scanner, the camera permission hook and the push token
 * source here, using constructor references (`singleOf`, `factoryOf`).
 */
val platformModule =
    module {
    }
