package ke.kotlinke.android254.core.domain.events.models

data class SessionTakeawayDomain(
    val title: String,
    val description: String?,
)

enum class SessionResourceKindDomain {
    Slides,
    DemoRepo,
    Recording,
}

data class SessionResourceDomain(
    val kind: SessionResourceKindDomain,
    val url: String?,
    val detail: String?,
)
