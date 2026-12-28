package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.savedStateConfigurationOf
import ke.kotlinke.android254.feature.talks.api.MyTalksKey
import ke.kotlinke.android254.feature.talks.api.PanelInviteKey
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
import ke.kotlinke.android254.feature.talks.api.TalkDetailsKey
import ke.kotlinke.android254.feature.talks.api.talksKeyRegistration
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class TalksKeysTest {
    private val json = Json { serializersModule = savedStateConfigurationOf(listOf(talksKeyRegistration)).serializersModule }
    private val serializer = PolymorphicSerializer(NavKey::class)

    @Test
    fun `talks keys round trip through json as nav keys`() {
        listOf<NavKey>(SubmitTalkKey(), SubmitTalkKey(submissionId = "submission-42"), MyTalksKey, PanelInviteKey(submissionId = "submission-42"), TalkDetailsKey(submissionId = "submission-42")).forEach { key ->
            val encoded = json.encodeToString(serializer, key)
            assertEquals(key, json.decodeFromString(serializer, encoded))
        }
    }

    @Test
    fun `panel invite key keeps its submission id through json`() {
        val encoded = json.encodeToString(serializer, PanelInviteKey(submissionId = "submission-42"))

        assertEquals(PanelInviteKey(submissionId = "submission-42"), json.decodeFromString(serializer, encoded))
    }

    @Test
    fun `submit talk key is named SubmitTalk`() {
        assertEquals("SubmitTalk", screenName(SubmitTalkKey()))
        assertEquals("SubmitTalk", screenName(SubmitTalkKey(submissionId = "submission-42")))
    }

    @Test
    fun `my talks key is named MyTalks`() {
        assertEquals("MyTalks", screenName(MyTalksKey))
    }

    @Test
    fun `panel invite key is named PanelInvite`() {
        assertEquals("PanelInvite", screenName(PanelInviteKey(submissionId = "submission-42")))
    }

    @Test
    fun `talk details key keeps its submission id through json`() {
        val encoded = json.encodeToString(serializer, TalkDetailsKey(submissionId = "submission-42"))

        assertEquals(TalkDetailsKey(submissionId = "submission-42"), json.decodeFromString(serializer, encoded))
    }

    @Test
    fun `talk details key is named TalkDetails`() {
        assertEquals("TalkDetails", screenName(TalkDetailsKey(submissionId = "submission-42")))
    }
}
