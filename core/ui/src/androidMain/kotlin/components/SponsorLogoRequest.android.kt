package ke.kotlinke.android254.core.ui.components

import coil3.request.ImageRequest
import coil3.request.allowHardware

/** Software bitmaps only, so the wide logo can be drawn into an ImageBitmap and read back for its luminance. */
internal actual fun ImageRequest.Builder.measurableLogoOptions(): ImageRequest.Builder = allowHardware(false)
