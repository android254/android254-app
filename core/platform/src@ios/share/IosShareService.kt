package ke.kotlinke.android254.core.platform.share

import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.popoverPresentationController

/**
 * Presents a `UIActivityViewController` from the key window's root view controller. Unverified: iOS builds are deferred.
 * On iPad the controller is a popover, so it is anchored to the root view's centre.
 */
@OptIn(ExperimentalForeignApi::class)
class IosShareService : ShareService {
    override fun shareText(text: String) {
        val root = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return
        val controller = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        root.view?.let { anchor ->
            controller.popoverPresentationController?.apply {
                sourceView = anchor
                sourceRect = anchor.bounds
            }
        }
        root.presentViewController(controller, animated = true, completion = null)
    }
}
