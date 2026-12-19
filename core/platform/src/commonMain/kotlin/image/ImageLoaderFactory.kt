package ke.kotlinke.android254.core.platform.image

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory

/** The disk cache size for downloaded images: 50 MB. */
const val IMAGE_DISK_CACHE_BYTES: Long = 50L * 1024 * 1024

/** The folder name of the image disk cache, under the platform cache directory. */
internal const val IMAGE_CACHE_DIRECTORY = "image_cache"

/**
 * The app-wide Coil loader. It has a memory cache, a disk cache of [IMAGE_DISK_CACHE_BYTES] in `image_cache` under the
 * platform cache directory, and Ktor 3 for network fetches. `App()` installs it as Coil's singleton, so every
 * `AsyncImage`, `SubcomposeAsyncImage` and `rememberAsyncImagePainter` in the app uses it.
 */
fun newImageLoader(context: PlatformContext): ImageLoader =
    ImageLoader
        .Builder(context)
        .memoryCache { MemoryCache.Builder().maxSizePercent(context).build() }
        .diskCache {
            DiskCache
                .Builder()
                .directory(imageCacheDirectory(context))
                .maxSizeBytes(IMAGE_DISK_CACHE_BYTES)
                .build()
        }.components { add(KtorNetworkFetcherFactory()) }
        .build()
