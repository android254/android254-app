package ke.kotlinke.android254.core.ui.components

import coil3.request.ImageRequest

/** iOS images are already drawable into a software ImageBitmap, so the request needs no change. */
internal actual fun ImageRequest.Builder.measurableLogoOptions(): ImageRequest.Builder = this
