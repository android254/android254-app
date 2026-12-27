package ke.kotlinke.android254.core.data.attendance

import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.network.attendance.CheckInResultDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.attendance.EntryType as EntryTypeDto

class CheckInMappersTest {
    private val at = Instant.parse("2027-01-22T14:30:00Z")

    @Test
    fun `a checked in reply carries the attendee avatar`() {
        val dto = CheckInResultDto.CheckedIn("Zawadi Otieno", EntryTypeDto.GENERAL, at, attendeeAvatarUrl = "https://avatars.example/zawadi.png")

        assertEquals(
            CheckInResult.CheckedIn("Zawadi Otieno", EntryType.General, at, attendeeAvatarUrl = "https://avatars.example/zawadi.png"),
            dto.toDomain(),
        )
    }

    @Test
    fun `a checked in reply without an avatar maps to a null avatar`() {
        val dto = CheckInResultDto.CheckedIn("Zawadi Otieno", EntryTypeDto.GENERAL, at)

        assertEquals(CheckInResult.CheckedIn("Zawadi Otieno", EntryType.General, at, attendeeAvatarUrl = null), dto.toDomain())
    }

    @Test
    fun `an already checked in reply carries the attendee avatar`() {
        val dto = CheckInResultDto.AlreadyCheckedIn("Zawadi Otieno", at, attendeeAvatarUrl = "https://avatars.example/zawadi.png")

        assertEquals(
            CheckInResult.AlreadyCheckedIn("Zawadi Otieno", at, attendeeAvatarUrl = "https://avatars.example/zawadi.png"),
            dto.toDomain(),
        )
    }

    @Test
    fun `an already checked in reply without an avatar maps to a null avatar`() {
        val dto = CheckInResultDto.AlreadyCheckedIn("Zawadi Otieno", at)

        assertEquals(CheckInResult.AlreadyCheckedIn("Zawadi Otieno", at, attendeeAvatarUrl = null), dto.toDomain())
    }
}
