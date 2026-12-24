package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.testing.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * The URI of the bundled fictional portrait [name] (for example `amani`), so fixtures need no network.
 *
 * On Android, `Res.getUri` logs through `android.util.Log`, which throws in plain JVM unit tests; those tests never
 * load the image, so they get the resource path instead.
 */
@OptIn(ExperimentalResourceApi::class)
internal fun avatarUrl(name: String): String {
    val path = "files/avatars/$name.png"
    return runCatching { Res.getUri(path) }.getOrDefault(path)
}

/**
 * The URI of the bundled fictional logo for [name] (`kasha`, `twiga`, `pesa`, `tambua`, `nyati` or `pwani`), so
 * fixtures need no network. [long] picks the wide wordmark; the default is the square mark. Same fallback as
 * [avatarUrl].
 */
@OptIn(ExperimentalResourceApi::class)
internal fun logoUrl(
    name: String,
    long: Boolean = false,
): String {
    val shape =
        if (long) {
            "long"
        } else {
            "square"
        }
    val path = "files/logos/$name-$shape.png"
    return runCatching { Res.getUri(path) }.getOrDefault(path)
}
