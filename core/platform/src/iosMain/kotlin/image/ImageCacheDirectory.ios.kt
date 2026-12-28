package ke.kotlinke.android254.core.platform.image

import coil3.PlatformContext
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSHomeDirectory

/** iOS keeps caches in `Library/Caches` under the app's home directory. Unverified: iOS builds are deferred. */
internal actual fun imageCacheDirectory(context: PlatformContext): Path = "${NSHomeDirectory()}/Library/Caches/$IMAGE_CACHE_DIRECTORY".toPath()
