package ke.kotlinke.android254.monitoring

interface BreadcrumbRecorder {
    fun navigation(
        from: String?,
        to: String,
    )
}
