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
