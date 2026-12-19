package ke.kotlinke.android254.core.ui.components

import coil3.request.ImageRequest

/**
 * The Coil request options for a wide logo that is measured for its backdrop. The measurement draws the loaded image
 * into a software bitmap, which can't take a hardware bitmap, so the platform turns hardware bitmaps off here. Icons
 * and other images keep Coil's defaults. Android sets allowHardware(false); iOS needs no change.
 */
internal expect fun ImageRequest.Builder.measurableLogoOptions(): ImageRequest.Builder
