package ke.kotlinke.android254.core.local.preferences

import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

/**
 * Returns the path of the preferences file [name] in the documents directory.
 *
 * Unverified: written without an Xcode build, since Xcode is uninstalled on this machine.
 *
 * @param name the preferences file name, such as `android254.preferences_pb`.
 * @return the absolute path to the preferences file.
 */
fun preferencesPath(name: String): Path {
    val documentsPath =
        NSSearchPathForDirectoriesInDomains(
            NSDocumentDirectory,
            NSUserDomainMask,
            true,
        ).first() as String
    return "$documentsPath/$name".toPath()
}
