package ke.kotlinke.android254.core.local.community

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A job the signed-in member has saved.
 *
 * There is no foreign key to `jobs`, because a saved job can be saved before its job is cached.
 *
 * @property jobId the saved job.
 */
@Entity(tableName = "saved_jobs")
data class SavedJobEntity(
    @PrimaryKey val jobId: String,
)
