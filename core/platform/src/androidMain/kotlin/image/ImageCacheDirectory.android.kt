package ke.kotlinke.android254.core.platform.image

import coil3.PlatformContext
import okio.Path
import okio.Path.Companion.toOkioPath
import java.io.File

internal actual fun imageCacheDirectory(context: PlatformContext): Path = File(context.cacheDir, IMAGE_CACHE_DIRECTORY).toOkioPath()
