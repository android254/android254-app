package ke.kotlinke.android254.di

/**
 * Facts about the running build that the graph can branch on, such as whether debug-only screens are shown.
 *
 * [isDebug] is false unless a platform says otherwise. Android binds it from the app's debuggable flag,
 * and iOS from the running binary.
 *
 * @param isDebug true when this is a debug build.
 */
data class BuildFlags(
    val isDebug: Boolean,
)
