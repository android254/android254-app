package ke.kotlinke.android254.feature.jobs.impl

import ke.kotlinke.android254.core.domain.ids.JobId

/** The shared-element key of job [id]'s logo tile. The board card and the detail header use the same one. */
internal fun jobLogoKey(id: JobId): String = "job-logo-${id.value}"

/** The shared-element key of job [id]'s title. The board card and the detail header use the same one. */
internal fun jobTitleKey(id: JobId): String = "job-title-${id.value}"

/** Names job [id]'s card in the "For your topics" section, as the lazy-list key and as the opened-card marker. */
internal fun forYouCardKey(id: JobId): String = "for-you-${id.value}"

/** Names job [id]'s card in the full list as the opened-card marker, so the same job in the other section doesn't share its keys. */
internal fun listCardKey(id: JobId): String = "list-${id.value}"
