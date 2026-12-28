package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.platform.push.FirebaseConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FirebasePropertiesTest {
    private val lines =
        listOf(
            "firebase.applicationId=1:123:android:abc",
            "firebase.apiKey=key",
            "firebase.projectId=my-project",
            "firebase.senderId=123",
        )

    @Test
    fun `all four values give a config`() {
        assertEquals(
            FirebaseConfig(applicationId = "1:123:android:abc", apiKey = "key", projectId = "my-project", senderId = "123"),
            FirebaseProperties.parse(lines.joinToString("\n")),
        )
    }

    @Test
    fun `a missing file or value gives null`() {
        assertNull(FirebaseProperties.parse(null))
        lines.forEach { line ->
            assertNull(FirebaseProperties.parse((lines - line).joinToString("\n")))
            assertNull(FirebaseProperties.parse((lines - line + line.substringBefore('=').plus("=")).joinToString("\n")))
        }
    }
}
