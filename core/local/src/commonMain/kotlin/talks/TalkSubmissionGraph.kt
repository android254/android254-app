package ke.kotlinke.android254.core.local.talks

/**
 * Everything written for one talk submission in a single [TalkSubmissionDao] call.
 *
 * @property submission the submission row.
 * @property topicIds the topic IDs in display order. They are stored at positions `0..n-1`.
 * @property panelists the panelist rows, each with its own `position`.
 */
data class TalkSubmissionGraph(
    val submission: TalkSubmissionEntity,
    val topicIds: List<String>,
    val panelists: List<PanelistEntity>,
)
