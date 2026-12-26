package ke.kotlinke.android254.monitoring

import io.sentry.kotlin.multiplatform.Sentry
import io.sentry.kotlin.multiplatform.SentryLevel
import io.sentry.kotlin.multiplatform.protocol.Breadcrumb

internal class SentryBreadcrumbRecorder : BreadcrumbRecorder {
    override fun navigation(
        from: String?,
        to: String,
    ) {
        val data = mutableMapOf<String, Any>("to" to to)
        from?.let { data["from"] = it }
        Sentry.addBreadcrumb(
            Breadcrumb(
                level = SentryLevel.INFO,
                type = "navigation",
                message = null,
                category = "navigation",
                data = data,
            ),
        )
    }
}
