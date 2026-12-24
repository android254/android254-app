package ke.kotlinke.android254.core.platform.calendar

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSError
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringByAppendingPathComponent
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class)
class IosCalendarService(
    private val icsCalendarFileBuilder: IcsCalendarFileBuilder,
) : CalendarService {
    override suspend fun addEvent(event: Event): DomainResult<Boolean> {
        val path = (NSTemporaryDirectory() as NSString).stringByAppendingPathComponent("${event.id.value}.ics")
        val failure =
            memScoped {
                val error = alloc<ObjCObjectVar<NSError?>>()
                val written =
                    (icsCalendarFileBuilder.build(event) as NSString)
                        .writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = error.ptr)
                if (written) {
                    null
                } else {
                    DomainError.Unknown(error.value?.localizedDescription)
                }
            }
        if (failure != null) {
            return DomainResult.Failure(failure)
        }
        val root =
            UIApplication.sharedApplication.keyWindow?.rootViewController
                ?: return DomainResult.Failure(DomainError.NotFound)
        val controller =
            UIActivityViewController(activityItems = listOf(NSURL.fileURLWithPath(path)), applicationActivities = null)
        root.view?.let { anchor ->
            controller.popoverPresentationController?.apply {
                sourceView = anchor
                sourceRect = anchor.bounds
            }
        }
        root.presentViewController(controller, animated = true, completion = null)
        return DomainResult.Success(true)
    }
}
