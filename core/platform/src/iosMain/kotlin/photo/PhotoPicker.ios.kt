package ke.kotlinke.android254.core.platform.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIRectFill
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

private const val IMAGE_TYPE = "public.image"
private const val PERCENT = 100.0

@Composable
actual fun rememberPhotoPicker(
    shape: PhotoShape,
    onPicked: (DomainResult<ByteArray>) -> Unit,
): PhotoPicker {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember(shape) { IosPhotoPicker(PhotoPickerDelegate(shape) { currentOnPicked(it) }) }
}

// The controller holds its delegate weakly, so the picker keeps it.
private class IosPhotoPicker(
    private val delegate: PhotoPickerDelegate,
) : PhotoPicker {
    override fun pick() {
        val root = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return
        val configuration = PHPickerConfiguration()
        configuration.selectionLimit = 1
        configuration.filter = PHPickerFilter.imagesFilter
        val controller = PHPickerViewController(configuration = configuration)
        controller.delegate = delegate
        root.presentViewController(controller, animated = true, completion = null)
    }
}

private class PhotoPickerDelegate(
    private val shape: PhotoShape,
    private val onPicked: (DomainResult<ByteArray>) -> Unit,
) : NSObject(),
    PHPickerViewControllerDelegateProtocol {
    override fun picker(
        picker: PHPickerViewController,
        didFinishPicking: List<*>,
    ) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val provider = (didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider ?: return
        provider.loadDataRepresentationForTypeIdentifier(IMAGE_TYPE) { data, _ ->
            val photo =
                data
                    ?.let { UIImage.imageWithData(it) }
                    ?.toJpeg(shape)
                    ?.let { DomainResult.Success(it) } ?: unreadablePhoto()
            dispatch_async(dispatch_get_main_queue()) { onPicked(photo) }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun UIImage.toJpeg(shape: PhotoShape): ByteArray {
    val (width, height) = size.useContents { width to height }
    val scale = maxOf(shape.width / width, shape.height / height)
    val left = (shape.width - width * scale) / 2
    val top = (shape.height - height * scale) / shape.spaceAboveDivisor
    val format = UIGraphicsImageRendererFormat.defaultFormat()
    format.scale = 1.0
    format.opaque = true
    val renderer = UIGraphicsImageRenderer(size = CGSizeMake(shape.width.toDouble(), shape.height.toDouble()), format = format)
    return renderer
        .JPEGDataWithCompressionQuality(PHOTO_QUALITY_PERCENT / PERCENT) {
            UIColor.whiteColor.setFill()
            UIRectFill(CGRectMake(0.0, 0.0, shape.width.toDouble(), shape.height.toDouble()))
            drawInRect(CGRectMake(left, top, width * scale, height * scale))
        }.toByteArray()
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val copy = ByteArray(length.toInt())
    if (copy.isNotEmpty()) {
        copy.usePinned { memcpy(it.addressOf(0), bytes, length) }
    }
    return copy
}
