package ke.kotlinke.android254.core.local.preferences

import android.content.Context
import okio.Path
import okio.Path.Companion.toPath

/**
 * Returns the path of the preferences file [name] under the app's files directory.
 *
 * @param context the application context used to resolve the files directory.
 * @param name the preferences file name, such as `android254.preferences_pb`.
 * @return the absolute path to the preferences file.
 */
fun preferencesPath(
    context: Context,
    name: String,
): Path = "${context.filesDir.absolutePath}/$name".toPath()
