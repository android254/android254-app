package ke.kotlinke.android254.config

import android.content.Context
import ke.kotlinke.android254.core.platform.push.FirebaseConfig
import ke.kotlinke.android254.core.platform.push.FirebaseConfigSource

internal class AssetFirebaseConfigSource(
    private val context: Context,
) : FirebaseConfigSource {
    override fun load(): FirebaseConfig? = FirebaseProperties.parse(context.readAsset(FirebaseProperties.FILE_NAME))
}
