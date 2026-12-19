package ke.kotlinke.android254.config

import android.content.Context
import java.io.IOException

internal fun Context.readAsset(name: String): String? =
    try {
        assets.open(name).bufferedReader().use { it.readText() }
    } catch (error: IOException) {
        null
    }
