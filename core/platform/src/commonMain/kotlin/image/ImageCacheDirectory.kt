package ke.kotlinke.android254.core.platform.image

import coil3.PlatformContext
import okio.Path

/** The folder the image disk cache writes to: [IMAGE_CACHE_DIRECTORY] inside the platform's cache directory. */
internal expect fun imageCacheDirectory(context: PlatformContext): Path
