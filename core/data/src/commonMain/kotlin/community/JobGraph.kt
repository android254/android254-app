package ke.kotlinke.android254.core.data.community

import ke.kotlinke.android254.core.local.community.JobEntity
import ke.kotlinke.android254.core.local.community.JobTopicCrossRef
import ke.kotlinke.android254.core.local.events.SponsorEntity

/**
 * The rows `JobDao.upsertJobs` and `EventDao.upsertSponsors` take for one job payload.
 *
 * @property job the job's row.
 * @property topicRefs the job's topic links, positioned by their list index.
 * @property sponsor the sponsor row of a featured job, or null for a standard listing.
 */
internal data class JobGraph(
    val job: JobEntity,
    val topicRefs: List<JobTopicCrossRef>,
    val sponsor: SponsorEntity?,
)
